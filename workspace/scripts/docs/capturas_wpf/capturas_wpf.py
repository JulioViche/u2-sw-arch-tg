"""Capturas del cliente de escritorio WPF (TG2.2) con UI Automation (pywinauto). Abre la ventana en el escritorio.

Uso: uv run --with pywinauto --with pillow python capturas_wpf.py <EurekaBank.Wpf.exe> <carpeta de salida>
Datos de prueba del laboratorio: jperez. No registra operaciones (la transferencia se rechaza en el cliente).
"""
import sys
import time
from pathlib import Path

from pywinauto import Application, keyboard

exe, salida = sys.argv[1], Path(sys.argv[2])
salida.mkdir(parents=True, exist_ok=True)
app = Application(backend="uia").start(exe)
ventana = app.top_window()
ventana.wait("visible ready", timeout=30)
ventana.set_focus()


def foto(nombre):
    time.sleep(1.0)
    ventana.set_focus()
    r = ventana.rectangle()
    # Windows 11 deja 7 px de borde invisible a los lados y abajo.
    from PIL import ImageGrab
    ImageGrab.grab(bbox=(r.left + 7, r.top, r.right - 7, r.bottom - 7), all_screens=True).save(salida / f"{nombre}.png")
    print("OK", nombre)


def escribir(auto_id, texto):
    campo = ventana.child_window(auto_id=auto_id).wrapper_object()
    campo.set_focus()
    keyboard.send_keys("^a{BACKSPACE}", pause=0.02)
    if texto:
        keyboard.send_keys(texto, with_spaces=True, pause=0.02)


def desplazar(porcentaje):
    # El aviso (BannerMensaje) queda arriba y la tabla abajo del ScrollViewer: se usa su ScrollPattern de UIA.
    for c in ventana.descendants():
        try:
            patron = c.iface_scroll
        except Exception:
            continue
        if patron.CurrentVerticallyScrollable:
            patron.SetScrollPercent(-1, porcentaje)
            time.sleep(0.8)
            return
    raise RuntimeError("No hay un área desplazable")


def pulsar(titulo):
    ventana.child_window(title=titulo, control_type="Button").wrapper_object().invoke()
    time.sleep(2.5)


escribir("Usuario", "jperez")
escribir("Contrasena", "Eureka123!")
foto("01-InicioSesion")
pulsar("Iniciar sesión")
time.sleep(2)
foto("02-MisCuentas")
# Las tarjetas de cuenta no son botones UIA: se hace un clic real sobre el número de cuenta.
ventana.child_window(title="00200002", control_type="Text").wrapper_object().click_input()
time.sleep(2.5)
foto("03-OperacionesCuenta")
escribir("Importe", "25.00")
foto("04-DepositoFormulario")
escribir("Importe", "")
destino = ventana.child_window(auto_id="CuentaDestino").wrapper_object()
destino.set_focus()
keyboard.send_keys("00200002", pause=0.02)
escribir("ImporteTransferencia", "1.00")
foto("05-TransferenciaFormulario")
ventana.child_window(title="Confirmar transferencia", control_type="Button").wrapper_object().click()
time.sleep(2.5)
desplazar(0)
foto("06-TransferenciaRechazada")
dialogo = app.top_window()
if dialogo.handle != ventana.handle:
    dialogo.child_window(title="OK", control_type="Button").wrapper_object().invoke()
    time.sleep(1)
boton = ventana.child_window(title="Ver movimientos", control_type="Button")
if boton.exists(timeout=2):
    boton.wrapper_object().invoke()
    time.sleep(2.5)
desplazar(100)
foto("07-Movimientos")
pulsar("Cerrar sesión")
dialogo = app.top_window()
if dialogo.handle != ventana.handle:
    foto("08-ConfirmarCierre")
    for t in ("Sí", "Yes", "OK", "Aceptar"):
        b = dialogo.child_window(title=t, control_type="Button")
        if b.exists(timeout=1):
            b.wrapper_object().invoke()
            break
    time.sleep(2)
foto("09-CerrarSesion")
app.kill()
