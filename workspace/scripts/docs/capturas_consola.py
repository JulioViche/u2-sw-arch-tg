"""Capturas reales de un cliente de consola ya abierto: le escribe con el teclado y fotografía su ventana.

Uso (PowerShell):
  Start-Process cmd.exe -ArgumentList '/c', 'title <TITULO> & chcp 65001 >nul & <comando del cliente>'
  uv run --with pywinauto --with pillow python capturas_consola.py <TITULO> <pasos.txt> <carpeta de salida>
La consola se abre con Start-Process porque, lanzada desde Python, Windows Terminal no llega a mostrarla.
Pasos (uno por línea): type <texto> (escribe y pulsa Enter; "type" solo = Enter) | wait <ms> | shot <nombre>
Toma el teclado del escritorio mientras escribe. Al terminar cierra la ventana.
"""
import re
import sys
import time
from pathlib import Path

from PIL import ImageGrab
from pywinauto import Application

titulo, pasos, salida = sys.argv[1], Path(sys.argv[2]), Path(sys.argv[3])
salida.mkdir(parents=True, exist_ok=True)
patron = re.escape(titulo) + ".*"  # cmd añade " - <programa>" al título mientras corre
ventana = Application(backend="win32").connect(title_re=patron, timeout=30).window(title_re=patron)
ventana.wait("visible", timeout=20)

for paso in pasos.read_text(encoding="utf-8").splitlines():
    paso = paso.strip()
    if not paso or paso.startswith("#"):
        continue
    orden, _, valor = paso.partition(" ")
    if orden == "wait":
        time.sleep(int(valor) / 1000)
    elif orden == "type":
        # Se escapan los caracteres especiales de pywinauto (+^%~(){}[]).
        texto = "".join("{" + c + "}" if c in "+^%~(){}[]" else c for c in valor)
        ventana.type_keys(texto + "{ENTER}", with_spaces=True, pause=0.03, set_foreground=True)
        time.sleep(2.5)
    elif orden == "shot":
        time.sleep(0.8)
        ventana.set_focus()
        r = ventana.rectangle()
        # Windows 11 deja 7 px de borde invisible a los lados y abajo.
        ImageGrab.grab(bbox=(r.left + 7, r.top, r.right - 7, r.bottom - 7), all_screens=True).save(salida / f"{valor}.png")
        print("OK", valor)
    else:
        raise ValueError(f"Paso desconocido: {paso}")

ventana.close()
