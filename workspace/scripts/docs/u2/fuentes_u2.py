"""Genera las fuentes Markdown de la Unidad 2 (Mashup y BDD en la nube) de cada taller.

Uso: python fuentes_u2.py [TG.2.1 ...]   (sin argumentos: los cuatro talleres)
Escribe en workspace/fuentes-docs/<taller>/ tres archivos <base>_UNIDAD2.md (manual, ECUD y ERS).
aplicar_u2.py los inserta en los Word. Los datos salen del código y de las capturas verificadas en
workspace/capturas; si se cambia una captura o un caso de uso, se edita aquí y se regeneran ambos pasos.
"""
import re
import sys
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[4]
FECHA = "10/12/2026"

COMUN = dict(qr_web="qrcode.js (navegador)", mapa="Leaflet 1.9.4 con teselas de OpenStreetMap")
TALLERES = {
    "TG.2.1": dict(carpeta="TG.2.1. PAO202651_SOAP_JAVA_BDDNUBE_NRC36884_GR09", capturas="TG2.1_SOAP_Java",
                   variante="SOAP en Java", proto="SOAP", svc="servicio SOAP", java=True,
                   motor="MySQL", nube="MySQL en una instancia Amazon EC2", qr="ZXing (com.google.zxing)",
                   fisico="GR09_EurekaBank_Physical_Java_MySQL_08_Mashup.png",
                   web="JSP y servlets", escritorio="Java Swing", movil="Android nativo en Java",
                   base_manual="MANUAL_TECNICO_EUREKABANK_SOAP_JAVA_GR09",
                   base_ecud="ECUD_EUREKABANK_SOAP_JAVA_CONBDD_GR09", base_ers="ERS_EUREKABANK_SOAP_JAVA_GR09"),
    "TG.2.2": dict(carpeta="TG.2.2. PAO202651_SOAP_DOTNET_BDDNUBE_NRC36884_GR09", capturas="TG2.2_SOAP_DotNet",
                   variante="SOAP en .NET", proto="SOAP", svc="servicio SOAP", java=False,
                   motor="SQL Server", nube="SQL Server en una instancia Amazon EC2", qr="QRCoder",
                   fisico="GR09_EurekaBank_Physical_DotNet_SQLServer_08_Mashup.png",
                   web="ASP.NET Core MVC (Razor)", escritorio="WPF", movil=".NET MAUI para Android",
                   base_manual="MANUAL_TECNICO_EUREKABANK_SOAP_DOTNET_GR09",
                   base_ecud="ECUD_EUREKABANK_SOAP_DOTNET_BDDNUBE_GR09", base_ers="ERS_EUREKABANK_SOAP_DOTNET_BDDNUBE_GR09"),
    "TG.2.3": dict(carpeta="TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09", capturas="TG2.3_REST_Java",
                   variante="RESTful en Java", proto="REST", svc="API REST", java=True,
                   motor="MySQL", nube="MySQL en una instancia Amazon EC2", qr="ZXing (com.google.zxing)",
                   fisico="GR09_EurekaBank_Physical_Java_MySQL_08_Mashup.png",
                   web="JSP y servlets", escritorio="Java Swing", movil="Android nativo en Java",
                   base_manual="MANUAL_TECNICO_EUREKABANK_RESTFUL_JAVA_GR09",
                   base_ecud="ECUD_EUREKABANK_RESTFUL_JAVA_CONBDD_GR09", base_ers="ERS_EUREKABANK_RESTFUL_JAVA_CONBDD_GR09"),
    "TG.2.4": dict(carpeta="TG.2.4. PAO202651_RESTFUL_DOTNET_BDDNUBE_NRC36884_GR09", capturas="TG2.4_REST_DotNet",
                   variante="RESTful en .NET", proto="REST", svc="API REST", java=False,
                   motor="SQL Server", nube="SQL Server en una instancia Amazon EC2", qr="QRCoder",
                   fisico="GR09_EurekaBank_Physical_DotNet_SQLServer_08_Mashup.png",
                   web="ASP.NET Core MVC (Razor)", escritorio="WPF", movil=".NET MAUI para Android",
                   base_manual="MANUAL_TECNICO_EUREKABANK_RESTFUL_DOTNET_GR09",
                   base_ecud="ECUD_EUREKABANK_RESTFUL_DOTNET_BDDNUBE_GR09", base_ers="ERS_EUREKABANK_RESTFUL_DOTNET_BDDNUBE_GR09"),
}

# Capturas por taller y destino (carpeta/archivo sin extensión). Solo pantallas verificadas en ejecución.
J = dict(esc=["escritorio-mashup/" + s for s in ("01-InicioSesion", "02-MisCuentas", "03-DepositoFormulario",
                                                 "04-TransferenciaFormulario", "05-TransferenciaRechazada",
                                                 "06-Movimientos", "07-CerrarSesion")],
         con=["consola-mashup/" + s for s in ("01-InicioSesion", "02-SeleccionCuenta", "03-MenuOperaciones",
                                              "04-Movimientos", "05-TransferenciaRechazada")],
         web=["web-mashup/" + s for s in ("01-InicioSesion", "02-MisCuentas", "03-Movimientos", "13-CerrarSesion")],
         webm=["web-mashup/" + s for s in ("06-ConversionMonetaria", "07-AgenciasYRutas", "08-PagosQr",
                                           "09-PagoQrFormulario", "10-PagoQrComprobante", "11-HistorialPagosQr",
                                           "12-MiPerfil", "14-AdminComerciosYQr", "15-AdminClientes")])
CAPTURAS = {
    "TG.2.1": dict(J, mov=["movil-mashup/" + s for s in ("01-InicioSesion", "02-MisCuentas", "03-Operaciones",
                                                         "04-Movimientos", "10-CerrarSesion")],
                   movm=["movil-mashup/" + s for s in ("05-ConversionMonetaria", "06-PagoQrFormulario",
                                                       "07-PagoQrComprobante", "08-HistorialPagosQr",
                                                       "09-AgenciasYRutas")]),
    "TG.2.2": dict(J, esc=["escritorio-mashup/" + s for s in ("01-InicioSesion", "02-MisCuentas", "03-OperacionesCuenta",
                                                               "04-DepositoFormulario", "05-TransferenciaFormulario",
                                                               "06-TransferenciaRechazada", "07-Movimientos",
                                                               "09-CerrarSesion")],
                   mov=["movil-mashup/" + s for s in ("01-InicioSesion", "02-MisCuentas", "03-Operaciones",
                                                      "04-Movimientos", "09-CerrarSesion")],
                   movm=["movil-mashup/" + s for s in ("05-ConversionMonetaria", "06-PagoQrFormulario",
                                                       "07-PagoQrComprobante", "08-AgenciasYRutas")]),
    "TG.2.3": dict(J, mov=["movil-mashup/" + s for s in ("01-InicioSesion", "02-MenuMashupYCuentas",
                                                         "03-CuentaYMovimientos", "04-Movimientos", "12-CerrarSesion")],
                   movm=["movil-mashup/" + s for s in ("05-ConversionMonetaria", "06-PagoQrFormulario",
                                                       "07-PagoQrConfirmacion", "08-PagoQrComprobante",
                                                       "09-HistorialPagosQr", "10-AgenciasYRutas", "11-MiPerfil")]),
    "TG.2.4": dict(esc=["escritorio/" + s for s in ("01-InicioSesion", "02-MisCuentas", "03-DepositoFormulario",
                                                    "04-DepositoResultado", "06-RetiroResultado",
                                                    "08-TransferenciaRechazada", "09-TransferenciaExitosa",
                                                    "10-Movimientos", "11-CerrarSesion")],
                   con=["consola/" + s for s in ("02-InicioSesion", "03-SeleccionCuenta", "04-MenuCuenta",
                                                 "05-Movimientos", "07-DepositoResultado", "08-Retiro",
                                                 "10-TransferenciaRechazada", "11-TransferenciaExitosa",
                                                 "13-CerrarSesion")],
                   web=["web/" + s for s in ("01-InicioSesion", "02-MisCuentas", "04-DepositoResultado",
                                             "06-RetiroResultado", "08-TransferenciaRechazada",
                                             "09-TransferenciaExitosa", "10-Movimientos", "20-CerrarSesion")],
                   webm=["web/" + s for s in ("11-ConversionMonetaria", "12-AgenciasYRutas", "14-PagosQr",
                                              "15-PagoQrFormulario", "16-PagoQrComprobante", "17-HistorialPagosQr",
                                              "13-MiPerfil", "18-AdminComercios", "19-AdminCodigosQrEmitidos",
                                              "21-AdminClientes")],
                   mov=["movil/" + s for s in ("01-InicioSesion", "02-MisCuentas", "03-Operaciones", "04-Movimientos",
                                               "06-DepositoResultado", "08-RetiroResultado",
                                               "10-TransferenciaRechazada", "11-TransferenciaExitosa",
                                               "20-CerrarSesion")],
                   movm=["movil/" + s for s in ("13-ConversionMonetaria", "14-PagosQr", "15-PagoQrFormulario",
                                                "16-PagoQrComprobante", "17-AgenciasYRutas", "18-MapaAgencias",
                                                "19-MiPerfil")]),
}

TEXTO = {
    "Inicio": "Pantalla inicial del cliente {c}", "InicioSesion": "Inicio de sesión del cliente {c}",
    "MisCuentas": "Cuentas del titular en el cliente {c}", "SeleccionCuenta": "Selección de cuenta en el cliente {c}",
    "MenuOperaciones": "Menú de operaciones de la cuenta en el cliente {c}",
    "MenuCuenta": "Menú de operaciones de la cuenta en el cliente {c}",
    "Operaciones": "Operaciones de la cuenta seleccionada en el cliente {c}",
    "OperacionesCuenta": "Operaciones de la cuenta seleccionada en el cliente {c}",
    "MenuMashupYCuentas": "Servicios Mashup y cuentas del titular en el cliente {c}",
    "CuentaYMovimientos": "Cuenta seleccionada y movimientos en el cliente {c}",
    "DepositoFormulario": "Formulario de depósito preparado, sin enviar, en el cliente {c}",
    "DepositoResultado": "Depósito registrado en el cliente {c}", "Retiro": "Retiro registrado en el cliente {c}",
    "RetiroResultado": "Retiro registrado en el cliente {c}",
    "TransferenciaFormulario": "Formulario de transferencia con origen y destino iguales en el cliente {c}",
    "TransferenciaRechazada": "Transferencia rechazada en el cliente {c}",
    "TransferenciaExitosa": "Transferencia registrada en el cliente {c}",
    "Movimientos": "Consulta de movimientos en el cliente {c}",
    "CerrarSesion": "Retorno al acceso después de cerrar sesión en el cliente {c}",
    "ConversionMonetaria": "Conversión monetaria con la tasa de Frankfurter en el cliente {c}",
    "AgenciasYRutas": "Agencias y rutas en el cliente {c}", "MapaAgencias": "Mapa de agencias en el cliente {c}",
    "PagosQr": "Pagos con código QR en el cliente {c}",
    "PagoQrFormulario": "Formulario de pago con código QR en el cliente {c}",
    "PagoQrConfirmacion": "Confirmación del pago QR en el cliente {c}",
    "PagoQrComprobante": "Comprobante del pago QR en el cliente {c}",
    "HistorialPagosQr": "Historial de pagos QR en el cliente {c}", "MiPerfil": "Perfil del titular en el cliente {c}",
    "AdminComerciosYQr": "Administración de comercios y códigos QR en el cliente {c}",
    "AdminComercios": "Administración de comercios en el cliente {c}",
    "AdminCodigosQrEmitidos": "Códigos QR emitidos en la administración del cliente {c}",
    "AdminClientes": "Administración de clientes en el cliente {c}",
}
# Pantallas cuyo nombre de archivo no describe exactamente lo que se ve.
AJUSTES = {
    ("TG.2.1", "movil-mashup/07-PagoQrComprobante"): "Pago QR registrado y visible en el historial del cliente móvil",
    ("TG.2.2", "movil-mashup/07-PagoQrComprobante"): "Pago QR confirmado con su referencia en el cliente móvil",
    ("TG.2.2", "movil-mashup/08-AgenciasYRutas"): "Agencias y rutas en el cliente móvil",
}
ANCHO = dict(esc=6.0, con=6.0, web=6.0, webm=6.0, mov=2.3, movm=2.3)
CLIENTE = dict(esc="de escritorio", con="de consola", web="web", webm="web", mov="móvil", movm="móvil")

# (clave, código, ECUD, nombre, actor, descripción, meta, precondiciones, poscondiciones,
#  flujo [(actor, sistema)], alternativos, incluidos, extendidos)
CASOS = [
    ("Conversion", "CU-11", "ECUD6", "Convertir moneda", "Usuario bancario",
     "Permite consultar la equivalencia de un monto entre dos monedas con la tasa de referencia publicada por "
     "Frankfurter API. No mueve dinero ni registra movimientos.",
     "Mostrar el monto convertido, la tasa aplicada y su fecha de referencia.",
     "Existe una sesión activa del usuario bancario y el servidor tiene salida a Internet hacia api.frankfurter.dev.",
     "El cliente presenta el resultado de la conversión. La base de datos no cambia.",
     [("Abre Conversión e ingresa moneda de origen, moneda de destino y monto.",
       "Valida que las monedas estén indicadas y que el monto sea positivo."),
      ("Solicita la conversión.", "Envía origen, destino y monto al {svc}."),
      ("Espera el resultado.", "El servidor consulta GET https://api.frankfurter.dev/v2/rate/{origen}/{destino} "
                               "y calcula el monto convertido."),
      ("Revisa el resultado.", "Presenta el monto convertido, la tasa y la fecha de referencia.")],
     ["A1. Monto vacío, no numérico o no positivo: el cliente muestra el error y no envía la solicitud.",
      "A2. Moneda no soportada o Frankfurter API no disponible: el servicio devuelve un error y el cliente lo "
      "muestra sin un resultado parcial."],
     "Iniciar sesión (ECUD1).", "Ninguno."),
    ("PagoQr", "CU-12", "ECUD7", "Pagar con código QR", "Usuario bancario",
     "Permite pagar a un comercio afiliado a partir de su código QR. El importe se debita de una cuenta del "
     "titular y se acredita en la cuenta receptora del comercio.",
     "Registrar el pago una sola vez y entregar su comprobante.",
     "Existe una sesión activa. La cuenta de origen pertenece al titular, está activa y tiene saldo. El comercio "
     "y su código QR están activos.",
     "Con éxito, en una transacción se debita la cuenta de origen, se acredita la cuenta del comercio y se "
     "registra el pago en PagoQR con una referencia única. Ante un error no cambia ningún saldo.",
     [("Abre Pagos QR y escanea, elige una imagen o selecciona el comercio afiliado.",
       "Obtiene el token del código QR y muestra los datos del comercio."),
      ("Selecciona la cuenta de origen e ingresa el importe.", "Valida que la cuenta esté elegida y que el importe sea positivo."),
      ("Confirma el pago.", "Envía al {svc} el token de sesión, la cuenta, el token QR, el importe y una clave de idempotencia."),
      ("Espera la validación.", "El servicio comprueba el código QR, la titularidad, el estado, la moneda y el saldo."),
      ("Recibe el comprobante.", "En una transacción debita el origen, acredita al comercio y registra el pago con su referencia.")],
     ["A1. Código QR inexistente, inactivo o expirado: el servicio rechaza el pago sin movimientos.",
      "A2. Saldo insuficiente o moneda distinta a la del comercio: el servicio rechaza el pago sin movimientos.",
      "A3. Reenvío con la misma clave de idempotencia: la restricción única de PagoQR impide registrar un segundo pago."],
     "Iniciar sesión (ECUD1).", "Consultar comprobante e historial QR (ECUD8)."),
    ("Comprobante", "CU-13", "ECUD8", "Consultar comprobante e historial QR", "Usuario bancario",
     "Permite revisar los pagos QR del titular y abrir el comprobante de uno de ellos.",
     "Mostrar referencia, fecha, comercio, RUC, cuenta de origen, importe y estado del pago.",
     "Existe una sesión activa. Para el comprobante, la referencia pertenece a un pago del titular.",
     "El cliente presenta el historial o el comprobante. La base de datos no cambia.",
     [("Abre el historial de pagos QR.", "Solicita al {svc} los pagos del titular con el token de sesión."),
      ("Revisa la lista.", "Presenta los pagos con referencia, comercio, importe y estado."),
      ("Selecciona una referencia.", "Solicita el comprobante de esa referencia."),
      ("Revisa el comprobante.", "Presenta comercio, RUC, cuenta de origen, importe, fecha y estado.")],
     ["A1. El titular no tiene pagos: el cliente muestra la lista vacía.",
      "A2. Referencia inexistente o de otro titular: el servicio rechaza la consulta."],
     "Iniciar sesión (ECUD1).", "Ninguno. Este caso extiende a Pagar con código QR (ECUD7)."),
    ("Agencias", "CU-14", "ECUD9", "Localizar agencias y calcular ruta", "Usuario bancario",
     "Muestra las agencias activas sobre un mapa de OpenStreetMap y calcula tiempos y rutas desde la ubicación "
     "del usuario con OSRM.",
     "Recomendar la agencia más cercana por tiempo de viaje y mostrar la ruta.",
     "Existe una sesión activa, hay acceso a Internet para las teselas y OSRM, y el usuario concede la ubicación "
     "o ingresa coordenadas.",
     "El cliente presenta el mapa, las agencias y la ruta. La base de datos no cambia.",
     [("Abre Agencias.", "Solicita al {svc} las agencias activas con sus coordenadas."),
      ("Permite la ubicación o la ingresa manualmente.", "Dibuja la ubicación y las agencias en el mapa (Leaflet)."),
      ("Solicita la ruta.", "Consulta OSRM Table para los tiempos y OSRM Route para la geometría de la ruta."),
      ("Revisa el resultado.", "Presenta la agencia recomendada, la distancia, la duración y la ruta.")],
     ["A1. Ubicación denegada: se usan coordenadas manuales o solo la lista de agencias.",
      "A2. OSRM no responde: se muestran las agencias sin ruta calculada.",
      "A3. En los clientes móviles sin mapa embebido, la agencia seleccionada abre la ruta en el mapa externo."],
     "Iniciar sesión (ECUD1).", "Ninguno."),
    ("Perfil", "CU-15", "ECUD10", "Consultar perfil", "Usuario bancario",
     "Muestra los datos personales del titular, su rol y el número de cuentas activas.",
     "Permitir que el titular verifique los datos registrados por el banco.",
     "Existe una sesión activa.", "El cliente presenta el perfil. La base de datos no cambia.",
     [("Abre Mi perfil.", "Solicita el perfil al {svc} con el token de sesión."),
      ("Espera la respuesta.", "El servicio lee el cliente, su rol (Credenciales.vch_rol) y sus cuentas activas."),
      ("Revisa sus datos.", "Presenta identificación, nombre, contacto, dirección, rol y cuentas activas.")],
     ["A1. Token caducado o revocado: el cliente solicita iniciar sesión nuevamente."],
     "Iniciar sesión (ECUD1).", "Ninguno."),
    ("AdminQr", "CU-16", "ECUD11", "Administrar comercios y códigos QR", "Administrador",
     "Permite al administrador registrar comercios afiliados con su cuenta receptora y emitir códigos QR para ellos.",
     "Mantener comercios y códigos QR válidos para los pagos.",
     "Existe una sesión con rol ADMIN. La cuenta receptora existe y no está asociada a otro comercio.",
     "Se registra el comercio en Establecimiento o el código en CodigoQR con un token único.",
     [("Abre la administración de comercios.", "Verifica el rol ADMIN y lista comercios y códigos emitidos."),
      ("Ingresa nombre, RUC, dirección, contacto y cuenta receptora.", "Valida los campos obligatorios y la unicidad de RUC y cuenta."),
      ("Confirma el registro.", "Guarda el comercio y actualiza la lista."),
      ("Elige Emitir código QR para un comercio.", "Genera un token único, registra el código QR y muestra su imagen.")],
     ["A1. Usuario sin rol ADMIN: el servicio deniega la operación.",
      "A2. RUC o cuenta receptora ya registrados: el servicio rechaza el comercio."],
     "Iniciar sesión (ECUD1).", "Ninguno."),
    ("Clientes", "CU-17", "ECUD12", "Administrar clientes", "Administrador",
     "Permite al administrador consultar clientes y registrar uno nuevo con su primera cuenta y su credencial de acceso.",
     "Dar de alta clientes con datos completos y una credencial protegida.",
     "Existe una sesión con rol ADMIN.",
     "Se registran el cliente, su primera cuenta y su credencial con la contraseña derivada mediante PBKDF2.",
     [("Abre la gestión de clientes.", "Verifica el rol ADMIN y lista los clientes."),
      ("Busca un cliente o ingresa los datos de uno nuevo.", "Valida los campos y la unicidad de DNI y usuario."),
      ("Confirma el registro.", "Registra el cliente, su primera cuenta y la credencial con hash PBKDF2."),
      ("Revisa el resultado.", "Muestra el cliente registrado y su detalle.")],
     ["A1. DNI o usuario ya existentes: el servicio rechaza el registro.",
      "A2. Usuario sin rol ADMIN: el servicio deniega la operación."],
     "Iniciar sesión (ECUD1).", "Ninguno."),
]
MOVIL_CU = {"TG.2.1": "CU-11 a CU-14", "TG.2.2": "CU-11 a CU-14", "TG.2.3": "CU-11 a CU-15", "TG.2.4": "CU-11 a CU-15"}
MOVIL_SI = {"TG.2.1": {"CU-11", "CU-12", "CU-13", "CU-14"}, "TG.2.2": {"CU-11", "CU-12", "CU-13", "CU-14"},
            "TG.2.3": {"CU-11", "CU-12", "CU-13", "CU-14", "CU-15"}, "TG.2.4": {"CU-11", "CU-12", "CU-13", "CU-14", "CU-15"}}

TIPO_SCRIPT = [  # (patrón, orden, propósito)
    (r"^Crea(r)?_BD", 1, "Crea el esquema base de EurekaBank: tablas, claves, restricciones y transferencias."),
    (r"^Carga(r)?_Datos", 2, "Carga catálogos, clientes, cuentas, movimientos y credenciales de demostración."),
    (r"^Migrar_Mashup", 3, "Crea Agencia, Establecimiento, CodigoQR y PagoQR y carga sus datos iniciales."),
    (r"^Migrar_Perfil_Admin", 4, "Agrega el rol CLIENTE/ADMIN a Credenciales en una base existente."),
    (r"^Migrar_Usuarios_Prueba", 5, "Registra o actualiza los usuarios de prueba del Mashup."),
    (r"^Migrar_Credencial_Monster", 6, "Actualiza la credencial del usuario MONSTER."),
    (r"^Migrar_Transferencias", 7, "Solo para esquemas legados: agrega el soporte de transferencias."),
]


def mascarar(linea):
    """Oculta contraseñas y hashes de credenciales: el manual muestra el script, no secretos."""
    linea = re.sub(r"'pbkdf2-sha256\$[^']*'", "'<hash PBKDF2 omitido>'", linea)
    linea = re.sub(r"((?:HASHBYTES\('SHA1',\s*|SHA\())'[^']*'", r"\1'<omitida>'", linea)
    return re.sub(r"\b[A-Z][a-z]+\d+!", "<contraseña omitida>", linea)


def figura(t, clave, archivo, cfg):
    texto = AJUSTES.get((t, archivo)) or TEXTO[archivo.split("/")[1].split("-", 1)[1]].format(c=CLIENTE[clave])
    ruta = f"workspace/capturas/{cfg['capturas']}/{archivo}.png"
    assert (RAIZ / ruta).exists(), ruta
    return f"![{texto}.]({ruta}){{ancho={ANCHO[clave]}}}"


def figuras(t, clave, cfg):
    return "\n\n".join(figura(t, clave, a, cfg) for a in CAPTURAS[t][clave])


def tabla(titulo, cab, filas):
    out = [f"Tabla: {titulo}", "| " + " | ".join(cab) + " |", "|" + "---|" * len(cab)]
    out += ["| " + " | ".join(f) + " |" for f in filas]
    return "\n".join(out)


def uml(cfg, carpeta, archivo):
    ruta = f"talleres/{cfg['carpeta']}/01. UML/03. DIAGRAMAS UML/{carpeta}/{archivo}"
    assert (RAIZ / ruta).exists(), ruta
    return ruta


def manual(t, cfg):
    bdd = RAIZ / "talleres" / cfg["carpeta"] / "03. BDD"
    scripts = []
    for f in sorted(bdd.glob("*.sql")):
        for patron, orden, proposito in TIPO_SCRIPT:
            if re.match(patron, f.name):
                scripts.append((orden, f, proposito))
    scripts.sort()
    excluidos = [f.name for f in sorted(bdd.glob("*.sql")) if f.name not in {s[1].name for s in scripts}]
    nota_mov = {"TG.2.1": "El cliente Android muestra el historial dentro de Pagos con QR y abre la ruta de la agencia "
                          "elegida en la aplicación de mapas.",
                "TG.2.2": "El cliente MAUI muestra el historial dentro de Pagos con QR; cada agencia abre su ruta en "
                          "OpenStreetMap.",
                "TG.2.3": "El cliente Android incluye mapa embebido, historial, comprobante y perfil.",
                "TG.2.4": "El cliente MAUI incluye pagos, comprobante, mapa de agencias y perfil."}[t]
    s = cfg["svc"]
    out = [f"<!-- Fuente de la Unidad 2 del manual técnico {t}. Generado por workspace/scripts/docs/u2/fuentes_u2.py. -->"]

    def seccion(nombre, texto, clave):
        out.extend([f"<!-- destino: {nombre} -->", texto, figuras(t, clave, cfg)])

    if t == "TG.2.4":
        seccion("8.4", "Las capturas se obtuvieron del cliente WPF en ejecución contra la API conectada a la base en la "
                       "nube. Incluyen operaciones de laboratorio registradas con la cuenta de demostración: un depósito, "
                       "un retiro y una transferencia exitosa, además de una transferencia rechazada por validación.", "esc")
        seccion("9.4", "Recorrido del cliente de consola .NET con la cuenta de demostración. Las operaciones de depósito, "
                       "retiro y transferencia se registraron en la base de laboratorio; el rechazo corresponde a una "
                       "cuenta de destino no válida.", "con")
        seccion("10.4", "Recorrido del cliente web en ejecución. Las operaciones mostradas se registraron en la base de "
                        "laboratorio; los servicios Mashup del mismo cliente se describen en la sección 14.6.", "web")
        seccion("11.4", "Capturas del emulador Android con la APK de esta variante. Las operaciones mostradas se "
                        "registraron en la base de laboratorio; los servicios Mashup se describen en la sección 14.7.", "mov")
    else:
        seccion("8.4", f"Capturas del cliente {cfg['escritorio']} en ejecución contra el {s} conectado a la base en la "
                       "nube. El depósito se muestra preparado y sin enviar; la transferencia con origen y destino iguales "
                       "la rechaza el cliente antes de llamar al servicio, por lo que no registra movimientos.", "esc")
        seccion("9.4", "Recorrido real del cliente de consola en Windows Terminal con la cuenta de demostración. La "
                       "transferencia hacia la misma cuenta se rechaza en el cliente y no registra movimientos.", "con")
        seccion("10.4", "Recorrido del cliente web en ejecución. Los servicios Mashup del mismo cliente se describen en "
                        "la sección 14.6.", "web")
        seccion("11.4", f"Capturas del emulador Android con la APK de esta variante ({cfg['movil']}). Los servicios "
                        "Mashup se describen en la sección 14.7.", "mov")

    filas_cu = [(c[1], c[3], c[4], "Sí", "Sí" if c[1] in MOVIL_SI[t] else "No") for c in CASOS]
    tablas_bdd = [("Agencia", "Agencias con dirección, ciudad, coordenadas, horario, servicios y estado."),
                  ("Establecimiento", "Comercios afiliados con RUC, contacto y cuenta receptora única."),
                  ("CodigoQR", "Códigos emitidos por comercio con token único, estado y expiración."),
                  ("PagoQR", "Pagos con referencia única, cuenta de origen, importe, moneda, estado y clave de "
                             "idempotencia única.")]
    if not cfg["java"]:
        tablas_bdd.append(("SolicitudPagoQR", "Solicitudes de cobro con token, importe, moneda y expiración; "
                                              "PagoQR.int_solid enlaza el pago con su solicitud."))
    tablas_bdd.append(("Credenciales.vch_rol", "Rol CLIENTE o ADMIN que autoriza las operaciones de administración."))
    out += [
        "<!-- destino: capitulos -->",
        "## 14 Módulos Mashup y base de datos en la nube",
        f"La Unidad 2 amplía EurekaBank {cfg['variante']} con servicios Mashup que combinan datos del banco con "
        "servicios externos, y traslada la base de datos a la nube. Esta sección describe lo implementado y verificado "
        "en este taller; el detalle de cada caso de uso está en el documento ECUD (ECUD6 a ECUD12).",
        "### 14.1 Alcance funcional",
        f"El cliente web cubre los siete casos de uso. El cliente móvil ({cfg['movil']}) cubre {MOVIL_CU[t]}. "
        "Los clientes de escritorio y de consola conservan las operaciones bancarias de la Unidad 1.",
        tabla("14.1 Casos de uso de la Unidad 2 por cliente.", ["Código", "Caso de uso", "Actor", "Web", "Móvil"], filas_cu),
        f"![Diagrama de casos de uso de los módulos Mashup en PowerDesigner.]"
        f"({uml(cfg, '01_CASOS_DE_USO', 'GR09_CasosUso_CU_Mashup.png')}){{ancho=6.0}}",
        "### 14.2 Base de datos en la nube",
        f"El servidor usa {cfg['motor']} alojado en AWS ({cfg['nube']}). El acceso desde el equipo de desarrollo "
        "se realiza mediante un túnel de AWS Systems Manager Session Manager, sin abrir el puerto de la base a "
        "Internet. La cadena de conexión y las credenciales se leen de variables de entorno del proceso servidor "
        "(sección 3.2); no se guardan en el código ni en este manual.",
        "Los scripts de la sección 15 se ejecutan sobre esa base en el orden indicado. Las migraciones Mashup y de "
        "perfil son idempotentes y pueden repetirse sobre una base existente.",
        "### 14.3 Extensión del modelo de datos",
        tabla("14.3 Tablas y columnas incorporadas por la Unidad 2.", ["Tabla o columna", "Contenido"], tablas_bdd),
        f"![Modelo físico de las tablas Mashup en PowerDesigner.](talleres/{cfg['carpeta']}/02. MER/03. FISICO/"
        f"{cfg['fisico']}){{ancho=6.0}}",
        "### 14.4 Servicios externos",
        tabla("14.4 Servicios y bibliotecas externos de los módulos Mashup.", ["Servicio", "Uso", "Dónde se invoca"], [
            ("Frankfurter API", "Tasa de cambio de referencia (GET /v2/rate/{origen}/{destino}).", "Servidor"),
            ("OpenStreetMap y Leaflet 1.9.4", "Mapa y marcadores de agencias.", "Clientes web y móvil"),
            ("OSRM", "Tiempos (Table) y geometría de la ruta (Route) hacia las agencias.", "Clientes web y móvil"),
            (cfg["qr"], "Generación y lectura de imágenes de códigos QR.", "Servidor y clientes"),
            ("qrcode.js", "Dibujo del código QR en el navegador.", "Cliente web")]),
        "### 14.5 Diagrama de secuencia de un pago QR",
        f"La secuencia muestra el recorrido de un pago desde la vista hasta la persistencia en el {s}. Los diagramas "
        "de actividad y de secuencia de los siete casos se encuentran en el documento ECUD.",
        f"![Secuencia del pago con código QR.]({uml(cfg, '03_SECUENCIA', 'GR09_Secuencia_DS_PagoQr.png')}){{ancho=6.0}}",
        "### 14.6 Recorrido Mashup en el cliente web",
        "Con el usuario de demostración se consultó una conversión, se ubicaron agencias, se pagó un código QR y se "
        "revisaron su comprobante y el historial. Con el usuario administrador se abrieron la administración de "
        "comercios y la de clientes. El pago QR de prueba quedó registrado en la base de laboratorio.",
        figuras(t, "webm", cfg),
        "### 14.7 Recorrido Mashup en el cliente móvil",
        f"Capturas del emulador Android. {nota_mov} El pago QR de prueba quedó registrado en la base de laboratorio.",
        figuras(t, "movm", cfg),
        "### 14.8 Clientes de escritorio y de consola",
        f"Los clientes {cfg['escritorio']} y de consola no incorporan los servicios Mashup: mantienen inicio de sesión, "
        "consulta de cuentas y movimientos, depósito, retiro, transferencia y cierre de sesión (secciones 8 y 9).",
        "## 15 Scripts de base de datos (DDL y DML)",
        f"Esta sección reproduce los scripts de 03. BDD como código editable. Los valores de contraseñas y hashes de "
        "credenciales se sustituyen por un marcador; el archivo del repositorio conserva el script ejecutable.",
        "### 15.1 Orden de ejecución",
        tabla("15.1 Orden de ejecución de los scripts.", ["Orden", "Script", "Tipo", "Propósito"],
              [(str(i), f.name, tipo_sql(f), p) for i, (_, f, p) in enumerate(scripts, 1)]),
    ]
    if excluidos:
        out.append(f"No se incluyen {', '.join(excluidos)}: pertenecen a la base BanQuitoCore de otro proyecto y no "
                   "modifican el esquema de EurekaBank.")
    for i, (_, f, p) in enumerate(scripts, 2):
        lenguaje = "sql"
        codigo = [mascarar(l.rstrip()) for l in f.read_text(encoding="utf-8-sig").splitlines()]
        out += [f"### 15.{i} {f.name}", f"Script: 03. BDD/{f.name}. {tipo_sql(f)}. {p}", f"```{lenguaje}",
                *codigo, "```"]
    return unir(out + seccion_referencias(cfg))


def referencias(cfg):
    """Referencias IEEE: artículos científicos, normas y documentación oficial de las tecnologías usadas."""
    soap, java = cfg["proto"] == "SOAP", cfg["java"]
    r = [
        'J. Yu, B. Benatallah, F. Casati y F. Daniel, "Understanding mashup development," IEEE Internet Computing, '
        'vol. 12, n.º 5, pp. 44–52, 2008, doi: 10.1109/MIC.2008.114.',
        'M. P. Papazoglou, P. Traverso, S. Dustdar y F. Leymann, "Service-oriented computing: State of the art and '
        'research challenges," Computer, vol. 40, n.º 11, pp. 38–45, 2007, doi: 10.1109/MC.2007.400.',
        'C. Pautasso, O. Zimmermann y F. Leymann, "RESTful web services vs. \'big\' web services: Making the right '
        'architectural decision," en Proc. 17th Int. Conf. World Wide Web (WWW \'08), 2008, pp. 805–814, '
        'doi: 10.1145/1367497.1367606.',
        'P. Mell y T. Grance, "The NIST definition of cloud computing," NIST, Gaithersburg, MD, EE. UU., '
        'SP 800-145, 2011, doi: 10.6028/NIST.SP.800-145.',
        'D. Luxen y C. Vetter, "Real-time routing with OpenStreetMap data," en Proc. 19th ACM SIGSPATIAL Int. Conf. '
        'Advances in Geographic Information Systems, 2011, pp. 513–516, doi: 10.1145/2093973.2094062.',
    ]
    if soap:
        r += ['W3C, "SOAP Version 1.2 Part 1: Messaging Framework (Second Edition)," W3C Recommendation, 2007. '
              '[En línea]. Disponible: https://www.w3.org/TR/soap12-part1/',
              'W3C, "Web Services Description Language (WSDL) 1.1," W3C Note, 2001. [En línea]. Disponible: '
              'https://www.w3.org/TR/wsdl']
    else:
        r += ['R. T. Fielding, "Architectural styles and the design of network-based software architectures," '
              'tesis doctoral, University of California, Irvine, 2000.',
              'T. Bray, Ed., "The JavaScript Object Notation (JSON) data interchange format," IETF, RFC 8259, 2017, '
              'doi: 10.17487/RFC8259.']
    r += [
        'R. Fielding, M. Nottingham y J. Reschke, Eds., "HTTP semantics," IETF, RFC 9110, 2022, '
        'doi: 10.17487/RFC9110.',
        'K. Moriarty, B. Kaliski y A. Rusch, "PKCS #5: Password-based cryptography specification version 2.1," '
        'IETF, RFC 8018, 2017, doi: 10.17487/RFC8018.',
        'ISO/IEC/IEEE 29148:2018, Systems and software engineering — Life cycle processes — Requirements '
        'engineering, ISO, Ginebra, 2018.',
        'ISO/IEC 18004:2015, Information technology — Automatic identification and data capture techniques — '
        'QR Code bar code symbology specification, ISO, Ginebra, 2015.',
        'Object Management Group, "OMG Unified Modeling Language (OMG UML), Version 2.5.1," formal/17-12-05, 2017. '
        '[En línea]. Disponible: https://www.omg.org/spec/UML/2.5.1',
        'Amazon Web Services, "Amazon EC2 User Guide." [En línea]. Disponible: '
        'https://docs.aws.amazon.com/AWSEC2/latest/UserGuide/',
        'Amazon Web Services, "AWS Systems Manager Session Manager," AWS Systems Manager User Guide. [En línea]. '
        'Disponible: https://docs.aws.amazon.com/systems-manager/latest/userguide/session-manager.html',
        'Amazon Web Services, "What is AWS Secrets Manager?" [En línea]. Disponible: '
        'https://docs.aws.amazon.com/secretsmanager/latest/userguide/intro.html',
    ]
    if java:
        r += ['Eclipse Foundation, "Jakarta EE Platform 11." [En línea]. Disponible: '
              'https://jakarta.ee/specifications/platform/11/',
              ('Eclipse Foundation, "Jakarta XML Web Services 4.0." [En línea]. Disponible: '
               'https://jakarta.ee/specifications/xml-web-services/4.0/') if soap else
              ('Eclipse Foundation, "Jakarta RESTful Web Services 4.0." [En línea]. Disponible: '
               'https://jakarta.ee/specifications/restful-ws/4.0/'),
              'Payara Services, "Payara Server Community Documentation." [En línea]. Disponible: '
              'https://docs.payara.fish/community/',
              'Oracle, "MySQL 8.4 Reference Manual." [En línea]. Disponible: https://dev.mysql.com/doc/refman/8.4/en/',
              'Google, "Android Developers: Guía para desarrolladores." [En línea]. Disponible: '
              'https://developer.android.com/guide',
              'ZXing Project, "ZXing (\'Zebra Crossing\') barcode scanning library." [En línea]. Disponible: '
              'https://github.com/zxing/zxing']
    else:
        r += ['Microsoft, "Documentación de .NET." [En línea]. Disponible: https://learn.microsoft.com/dotnet/',
              ('.NET Foundation, "CoreWCF." [En línea]. Disponible: https://github.com/CoreWCF/CoreWCF') if soap else
              ('Microsoft, "Documentación de ASP.NET Core." [En línea]. Disponible: '
               'https://learn.microsoft.com/aspnet/core/'),
              'Microsoft, "Documentación técnica de SQL Server." [En línea]. Disponible: '
              'https://learn.microsoft.com/sql/sql-server/',
              'Microsoft, "Documentación de .NET MAUI." [En línea]. Disponible: https://learn.microsoft.com/dotnet/maui/',
              'QRCoder Project, "QRCoder." [En línea]. Disponible: https://github.com/Shane32/QRCoder']
    r += [
        'Frankfurter, "Frankfurter API documentation." [En línea]. Disponible: https://frankfurter.dev/',
        'European Central Bank, "Euro foreign exchange reference rates." [En línea]. Disponible: '
        'https://www.ecb.europa.eu/stats/policy_and_exchange_rates/euro_reference_exchange_rates/html/index.en.html',
        'Leaflet, "Leaflet API reference, v1.9.4." [En línea]. Disponible: https://leafletjs.com/reference.html',
        'OpenStreetMap Foundation, "Copyright and License." [En línea]. Disponible: '
        'https://www.openstreetmap.org/copyright',
    ]
    return [f"[{i}] {x}" for i, x in enumerate(r, 1)]


def seccion_referencias(cfg):
    return ["## Referencias", *referencias(cfg)]


def unir(bloques):
    # Los bloques de código se escriben con sus líneas tal cual; el resto se separa con una línea en blanco.
    out, en_codigo = [], False
    for b in bloques:
        if b.startswith("```"):
            en_codigo = not en_codigo if b == "```" else True
            out.append(b)
            if b == "```":
                out.append("")
            continue
        out.append(b if en_codigo else b + "\n")
    return "\n".join(out).rstrip() + "\n"


def tipo_sql(f):
    t = f.read_text(encoding="utf-8-sig").upper()
    ddl = bool(re.search(r"\b(CREATE|ALTER)\s+(TABLE|DATABASE|INDEX|PROCEDURE|VIEW|SCHEMA)", t))
    dml = bool(re.search(r"\b(INSERT\s+INTO|UPDATE\s+\S+\s+SET|MERGE\s)", t))
    return "DDL y DML" if ddl and dml else "DDL" if ddl else "DML"


def ecud(t, cfg, autores):
    out = [f"<!-- Fuente de ECUD6 a ECUD12 ({t}). Generado por workspace/scripts/docs/u2/fuentes_u2.py. -->",
           "<!-- destino: casos -->"]
    for clave, codigo, ident, nombre, actor, desc, meta, pre, post, flujo, alt, inc, ext in CASOS:
        out += [f"# {ident} — {nombre.upper()}",
                f"A continuación, se presenta {ident} ({codigo}) para EurekaBank mediante {cfg['variante']}. "
                f"Actor principal: {actor}.",
                tabla(f"ECUD {nombre}.", ["Campo", "Valor"], [
                    ("Nombre Caso de Uso", nombre), ("Identificador", ident), ("Descripción", desc), ("Meta", meta),
                    ("Estado", "Aprobado"), ("Versión", "1.0"), ("Autores", autores),
                    ("Fecha creación", FECHA), ("Fecha modificación", FECHA),
                    ("Precondiciones", pre), ("Post condiciones", post)]),
                f"![Caso de uso {nombre}]({uml(cfg, '01_CASOS_DE_USO', f'GR09_CasosUso_CU_{clave}.png')})",
                f"![Actividad {nombre}]({uml(cfg, '02_ACTIVIDAD', f'GR09_Actividad_DA_{clave}.png')})",
                f"![Secuencia {nombre}]({uml(cfg, '03_SECUENCIA', f'GR09_Secuencia_DS_{clave}.png')})",
                tabla("Flujo básico", ["Actor", "Sistema"],
                      [(f"{2 * i + 1}. {a}", f"{2 * i + 2}. {b.replace('{svc}', cfg['svc'])}") for i, (a, b) in enumerate(flujo)]),
                "Flujo alternativo:\n" + "\n".join(f"- {a}" for a in alt),
                f"Casos de uso incluidos: {inc}",
                f"Casos de uso extendidos: {ext}"]
    return unir(out + seccion_referencias(cfg))


def ers(t, cfg):
    s = cfg["svc"]
    rf = [("RF-11", "Convertir un monto entre monedas con la tasa de Frankfurter API sin mover dinero.", "CU-11"),
          ("RF-12", "Pagar a un comercio afiliado con su código QR, debitando y acreditando en una transacción "
                    "idempotente.", "CU-12"),
          ("RF-13", "Listar los pagos QR del titular y mostrar el comprobante de una referencia propia.", "CU-13"),
          ("RF-14", "Listar agencias activas, ubicarlas en un mapa y calcular la ruta más rápida con OSRM.", "CU-14"),
          ("RF-15", "Mostrar el perfil del titular con su rol y sus cuentas activas.", "CU-15"),
          ("RF-16", "Permitir al rol ADMIN registrar comercios y emitir códigos QR.", "CU-16"),
          ("RF-17", "Permitir al rol ADMIN registrar clientes con su primera cuenta y una credencial PBKDF2.", "CU-17")]
    rnf = [("RNF-U2-01", "Base de datos en la nube", f"{cfg['motor']} en AWS ({cfg['nube']}), accesible desde el "
                                                     "equipo de desarrollo solo mediante túnel de Session Manager."),
           ("RNF-U2-02", "Configuración protegida", "Cadena de conexión y credenciales en variables de entorno; "
                                                    "ninguna en el código fuente ni en los documentos."),
           ("RNF-U2-03", "Tolerancia a servicios externos", "Si Frankfurter u OSRM fallan, el cliente muestra un "
                                                            "error claro y no altera datos bancarios."),
           ("RNF-U2-04", "Pagos sin duplicados", "Cada pago QR lleva una clave de idempotencia única en PagoQR."),
           ("RNF-U2-05", "Autorización por rol", f"El {s} exige el rol ADMIN para las operaciones de administración.")]
    out = [f"<!-- Fuente del anexo Unidad 2 del ERS ({t}). Generado por workspace/scripts/docs/u2/fuentes_u2.py. -->",
           "<!-- destino: anexo -->",
           "# Anexo Unidad 2: Módulos Mashup y base de datos en la nube",
           f"Este anexo amplía la especificación de EurekaBank {cfg['variante']} con los requisitos de la Unidad 2: "
           "servicios Mashup (conversión monetaria, pagos con código QR, agencias y rutas, perfil y administración) y "
           "la base de datos alojada en la nube. Los casos de uso se detallan en el documento ECUD (ECUD6 a ECUD12).",
           "## Casos de uso incorporados",
           f"![Diagrama de casos de uso de los módulos Mashup.]({uml(cfg, '01_CASOS_DE_USO', 'GR09_CasosUso_CU_Mashup.png')}){{ancho=6.0}}",
           "## Requisitos funcionales",
           tabla("Requisitos funcionales de la Unidad 2.", ["Código", "Requisito", "Caso de uso", "ECUD"],
                 [(a, b, c, next(x[2] for x in CASOS if x[1] == c)) for a, b, c in rf]),
           "## Requisitos no funcionales",
           tabla("Requisitos no funcionales de la Unidad 2.", ["Código", "Atributo", "Criterio"], rnf),
           "## Interfaces externas",
           tabla("Interfaces externas de la Unidad 2.", ["Interfaz", "Uso"], [
               ("Frankfurter API", "Tasa de cambio de referencia consultada por el servidor."),
               ("OpenStreetMap, Leaflet y OSRM", "Mapa de agencias, tiempos y rutas en los clientes web y móvil."),
               (cfg["qr"] + " y qrcode.js", "Generación y lectura de códigos QR.")]),
           "## Extensión del modelo de datos",
           "Las migraciones Mashup agregan Agencia, Establecimiento, CodigoQR y PagoQR"
           + ("" if cfg["java"] else ", además de SolicitudPagoQR") + ", y el rol de Credenciales (vch_rol).",
           f"![Modelo físico de las tablas Mashup.](talleres/{cfg['carpeta']}/02. MER/03. FISICO/{cfg['fisico']}){{ancho=6.0}}",
           "## Trazabilidad",
           tabla("Trazabilidad de los requisitos de la Unidad 2.", ["Requisito", "Caso de uso", "Clientes"],
                 [(a, c, "Web y móvil" if c in MOVIL_SI[t] else "Web") for a, _, c in rf])]
    return unir(out + seccion_referencias(cfg))


def main(lista):
    import docx  # solo para leer los autores del ECUD existente
    for t in lista:
        cfg = TALLERES[t]
        base = RAIZ / "workspace" / "fuentes-docs" / t
        tg = RAIZ / "talleres" / cfg["carpeta"]
        ecud_docx = next((tg / "01. UML" / "02. ECUD").glob("ECUD_*.docx"))
        autores = docx.Document(ecud_docx).tables[0].rows[5].cells[2].text.strip()
        destinos = {
            base / "05. DOCUMENTACION" / "01. MANUAL TECNICO" / f"{cfg['base_manual']}_UNIDAD2.md": manual(t, cfg),
            base / "01. UML" / "02. ECUD" / f"{cfg['base_ecud']}_UNIDAD2.md": ecud(t, cfg, autores),
            base / "01. UML" / "01. ERS" / f"{cfg['base_ers']}_UNIDAD2.md": ers(t, cfg),
        }
        for ruta, texto in destinos.items():
            ruta.parent.mkdir(parents=True, exist_ok=True)
            ruta.write_text(texto, encoding="utf-8")
            print(ruta.relative_to(RAIZ))


if __name__ == "__main__":
    assert mascarar("SET contrasena = 'pbkdf2-sha256$600$a$b' -- x -> Clave123!") == \
        "SET contrasena = '<hash PBKDF2 omitido>' -- x -> <contraseña omitida>"
    assert mascarar("HASHBYTES('SHA1', 'chicho'), SHA('flaca')") == "HASHBYTES('SHA1', '<omitida>'), SHA('<omitida>')"
    for _c in TALLERES.values():
        _r = referencias(_c)
        assert len(_r) == len(set(_r)) >= 24 and all("doi:" in x or "http" in x or "ISO" in x or "tesis" in x for x in _r)
    main(sys.argv[1:] or list(TALLERES))
