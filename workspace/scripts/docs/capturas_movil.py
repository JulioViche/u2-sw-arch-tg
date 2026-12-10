"""Capturas del cliente móvil en un emulador Android mediante adb (sin tocar el escritorio).

Uso: python capturas_movil.py <pasos.txt> <carpeta de salida>
Pasos (uno por línea):
  launch <paquete>        reinicia la app        | tap <texto|id|desc>   toca el primer nodo que coincide
  fill <texto|id> <valor> toca el campo y escribe | key <BACK|ENTER|...>  pulsa una tecla
  swipe up|down           desplaza la pantalla   | wait <ms> | shot <nombre> | dump (lista nodos visibles)
Requiere adb en ANDROID_HOME/platform-tools o en %LOCALAPPDATA%/Android/Sdk/platform-tools.
"""
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

sdk = os.environ.get("ANDROID_HOME") or os.path.join(os.environ["LOCALAPPDATA"], "Android", "Sdk")
ADB = os.path.join(sdk, "platform-tools", "adb.exe")


def adb(*args, binario=False):
    return subprocess.run([ADB, *args], capture_output=True, check=True, encoding=None if binario else "utf-8").stdout


def nodos():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    raiz = ET.fromstring(adb("shell", "cat", "/sdcard/ui.xml"))
    for n in raiz.iter("node"):
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
        yield n, ((x1 + x2) // 2, (y1 + y2) // 2)


def buscar(clave, solo_campos=False):
    for n, centro in nodos():
        if solo_campos and "EditText" not in n.get("class", ""):
            continue
        rid = n.get("resource-id", "").rsplit("/", 1)[-1]
        if clave in (n.get("text"), rid, n.get("content-desc"), n.get("hint")):
            return centro
    for n, centro in nodos():  # segunda pasada: coincidencia parcial de texto
        if clave.lower() in (n.get("text", "") + " " + n.get("content-desc", "")).lower():
            return centro
    raise LookupError(f"No se encontró en pantalla: {clave}")


def tocar(clave, solo_campos=False):
    for intento in range(6):  # si el control está bajo el borde, se desplaza y se reintenta
        try:
            x, y = buscar(clave, solo_campos)
            break
        except LookupError:
            if intento == 5:
                raise
            adb("shell", "input", "swipe", "540", "1700", "540", "900", "400")
            time.sleep(1.2)
    adb("shell", "input", "tap", str(x), str(y))


pasos, salida = Path(sys.argv[1]), Path(sys.argv[2])
salida.mkdir(parents=True, exist_ok=True)
for paso in pasos.read_text(encoding="utf-8").splitlines():
    paso = paso.strip()
    if not paso or paso.startswith("#"):
        continue
    orden, _, resto = paso.partition(" ")
    print(">", paso)
    if orden == "launch":
        adb("shell", "am", "force-stop", resto)
        adb("shell", "monkey", "-p", resto, "-c", "android.intent.category.LAUNCHER", "1")
        time.sleep(4)
    elif orden == "tap":
        tocar(resto)
        time.sleep(2)
    elif orden == "fill":
        clave, _, valor = resto.rpartition(" ")
        tocar(clave, solo_campos=True)
        time.sleep(0.5)
        adb("shell", "input", "keyevent", "KEYCODE_MOVE_END")
        adb("shell", "input", "keyevent", *(["KEYCODE_DEL"] * 30))
        adb("shell", "input", "text", valor.replace(" ", "%s").replace("!", "\\!"))
        time.sleep(0.5)
    elif orden == "key":
        adb("shell", "input", "keyevent", "KEYCODE_" + resto)
        time.sleep(1.5)
    elif orden == "swipe":
        a, b = ("1700", "700") if resto == "up" else ("700", "1700")
        adb("shell", "input", "swipe", "540", a, "540", b, "400")
        time.sleep(1.5)
    elif orden == "wait":
        time.sleep(int(resto) / 1000)
    elif orden == "shot":
        time.sleep(0.8)
        (salida / f"{resto}.png").write_bytes(adb("exec-out", "screencap", "-p", binario=True))
    elif orden == "dump":
        for n, centro in nodos():
            t, rid, d = n.get("text"), n.get("resource-id", "").rsplit("/", 1)[-1], n.get("content-desc")
            if t or rid or d:
                print(f"   {n.get('class', '').rsplit('.', 1)[-1]:14} text={t!r} id={rid!r} desc={d!r} {centro}")
    else:
        raise ValueError(f"Paso desconocido: {paso}")
