"""
Actualiza los 12 documentos Word (.docx) de TG.2.1 a TG.2.4 en talleres/
agregando de forma idempotente el Anexo Unidad 2 (Módulos Mashup y Base de Datos en la Nube)
preservando portadas, encabezados, pies de página, diagramas y estilos existentes.
"""

from pathlib import Path
import docx
from docx.shared import Pt, RGBColor

ROOT = Path(__file__).resolve().parents[3]
MARKER_TEXT = "Anexo Unidad 2: Módulos Mashup y Base de Datos en la Nube"

VARIANTS = [
    {
        "code": "TG.2.1",
        "dir": "TG.2.1. PAO202651_SOAP_JAVA_BDDNUBE_NRC36884_GR09",
        "stack": "SOAP Java (JAX-WS / Payara / MySQL)",
        "db": "MySQL (eurekabank_gr09 local / Amazon RDS for MySQL)",
        "sql_script": "03. BDD/Migrar_Mashup_MySQL.sql",
        "qr_lib": "ZXing 3.5.3 (com.google.zxing:core y javase)",
        "server_entry": "WSEureka.java (operaciones @WebMethod SOAP)",
        "ops": [
            ("RF-11", "Conversión monetaria", "convertirMoneda", "Consume Frankfurter API (FrankfurterClient) con HttpClient y jakarta.json."),
            ("RF-12", "Pagos con códigos QR", "listarEstablecimientos, consultarQr, generarQrBase64, pagarConQr, listarPagosQr, anularPagoQr", "Genera PNG Base64 con ZXing, ejecuta pagos ACID (FOR UPDATE + idempotencia) y anulación con reverso."),
            ("RF-13", "Localizador de agencias y rutas", "listarAgencias", "Consulta tabla Agencia y en CLIWEB integra Leaflet + OpenStreetMap + Geolocation API + OSRM."),
        ],
        "clients": [
            ("Web (04. CLIWEB)", "Servlets /conversion, /pagos-qr, /qr-imagen, /agencias y vistas JSP con eureka.css, html5-qrcode y Leaflet+OSRM."),
            ("Escritorio (04. CLIESC)", "Diálogos Swing en VistaEureka.java para Conversión, Pagos QR (imagen Base64) y Agencias (OpenStreetMap)."),
            ("Móvil (04. CLIMOV)", "Actividades Android ConversionActivity, PagosQrActivity y AgenciasActivity desde MenuActivity."),
            ("Consola (04. CLICON)", "Opciones 6 (Conversión), 7 (Pagos QR) y 8 (Agencias) en MenuPrincipal.java."),
        ],
        "ers": "01. UML/01. ERS/ERS_EUREKABANK_SOAP_JAVA_GR09.docx",
        "ecud": "01. UML/02. ECUD/ECUD_EUREKABANK_SOAP_JAVA_CONBDD_GR09.docx",
        "manual": "05. DOCUMENTACION/01. MANUAL TECNICO/MANUAL_TECNICO_EUREKABANK_SOAP_JAVA_GR09.docx",
    },
    {
        "code": "TG.2.2",
        "dir": "TG.2.2. PAO202651_SOAP_DOTNET_BDDNUBE_NRC36884_GR09",
        "stack": "SOAP .NET 10 (CoreWCF / SqlClient / SQL Server)",
        "db": "SQL Server (EurekaBankGR09 local / Amazon RDS for SQL Server)",
        "sql_script": "03. BDD/Migrar_Mashup_SQLServer.sql",
        "qr_lib": "QRCoder 1.6.0 (PngByteQRCode)",
        "server_entry": "IContratoEureka.cs / ControladorEurekaSoap.cs",
        "ops": [
            ("RF-11", "Conversión monetaria", "convertirMoneda", "Consume Frankfurter API (FrankfurterClient) con HttpClient y System.Text.Json."),
            ("RF-12", "Pagos con códigos QR", "listarEstablecimientos, generarQrBase64, pagarConQr, listarPagosQr, anularPagoQr", "Genera PNG Base64 con QRCoder, ejecuta pagos ACID (UPDLOCK, HOLDLOCK + idempotencia) y anulación."),
            ("RF-13", "Localizador de agencias y rutas", "listarAgencias", "Consulta dbo.Agencia y en CLIWEB integra Leaflet + OpenStreetMap + Geolocation API + OSRM."),
        ],
        "clients": [
            ("Compartido (04. COMPARTIDO)", "MashupModelos.cs, IEurekaSoapClient, EurekaSoapClient y EurekaBankController."),
            ("Web (04. CLIWEB)", "HomeController + vistas Razor Conversion.cshtml, PagosQr.cshtml (html5-qrcode) y Agencias.cshtml (Leaflet+OSRM)."),
            ("Escritorio (04. CLIESC)", "Diálogos WPF en MainWindow.xaml.cs para Conversión, Pagos QR y Agencias (OpenStreetMap)."),
            ("Móvil (04. CLIMOV)", "Paneles .NET MAUI PanelConversion, PanelPagosQr y PanelAgencias en MainPage.xaml."),
            ("Consola (04. CLICON)", "Opciones 6 (Conversión), 7 (Pagos QR) y 8 (Agencias) en Program.cs."),
        ],
        "ers": "01. UML/01. ERS/ERS_EUREKABANK_SOAP_DOTNET_BDDLOCAL_GR09.docx",
        "ecud": "01. UML/02. ECUD/ECUD_EUREKABANK_SOAP_DOTNET_BDDLOCAL_GR09.docx",
        "manual": "05. DOCUMENTACION/01. MANUAL TECNICO/MANUAL_TECNICO_EUREKABANK_SOAP_DOTNET_GR09.docx",
    },
    {
        "code": "TG.2.3",
        "dir": "TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09",
        "stack": "RESTful Java (JAX-RS / Jakarta EE / Payara / MySQL)",
        "db": "MySQL (eurekabank_gr09 local / Amazon RDS for MySQL)",
        "sql_script": "03. BDD/Migrar_Mashup_MySQL.sql",
        "qr_lib": "ZXing 3.5.3 (com.google.zxing:core y javase)",
        "server_entry": "ControladorEureka.java (/api/eureka/*)",
        "ops": [
            ("RF-11", "Conversión monetaria", "GET /api/eureka/conversion", "Consume Frankfurter API (FrankfurterClient) y retorna TasaCambioDto en JSON."),
            ("RF-12", "Pagos con códigos QR", "GET /qr/establecimientos, GET /qr/base64, POST /qr/pagar, GET /qr/pagos, POST /qr/anular", "Genera PNG Base64 con ZXing, ejecuta pagos ACID (FOR UPDATE + idempotencia) y anulación."),
            ("RF-13", "Localizador de agencias y rutas", "GET /api/eureka/agencias", "Consulta tabla Agencia y en CLIWEB integra Leaflet + OpenStreetMap + Geolocation API + OSRM."),
        ],
        "clients": [
            ("Web (04. CLIWEB)", "Servlets /conversion, /pagos-qr, /qr-imagen, /agencias y vistas JSP con eureka.css, html5-qrcode y Leaflet+OSRM."),
            ("Escritorio (04. CLIESC)", "Diálogos Swing en VistaEureka.java para Conversión, Pagos QR y Agencias (OpenStreetMap)."),
            ("Móvil (04. CLIMOV)", "Secciones Android integradas en ActividadPrincipal.java para Conversión, Pagos QR y Agencias."),
            ("Consola (04. CLICON)", "Opciones 6 (Conversión), 7 (Pagos QR) y 8 (Agencias) en ConsolaVista.java."),
        ],
        "ers": "01. UML/01. ERS/ERS_EUREKABANK_RESTFUL_JAVA_CONBDD_GR09.docx",
        "ecud": "01. UML/02. ECUD/ECUD_EUREKABANK_RESTFUL_JAVA_CONBDD_GR09.docx",
        "manual": "05. DOCUMENTACION/01. MANUAL TECNICO/MANUAL_TECNICO_EUREKABANK_RESTFUL_JAVA_GR09.docx",
    },
    {
        "code": "TG.2.4",
        "dir": "TG.2.4. PAO202651_RESTFUL_DOTNET_BDDNUBE_NRC36884_GR09",
        "stack": "RESTful .NET 10 (ASP.NET Core Web API / SqlClient / SQL Server)",
        "db": "SQL Server (EurekaBankGR09 local / Amazon RDS for SQL Server)",
        "sql_script": "03. BDD/Migrar_Mashup_SQLServer.sql",
        "qr_lib": "QRCoder 1.6.0 (PngByteQRCode)",
        "server_entry": "EurekaController.cs (api/eureka/*)",
        "ops": [
            ("RF-11", "Conversión monetaria", "GET api/eureka/conversion", "Consume Frankfurter API (FrankfurterClient) y retorna TasaCambioResponse en JSON."),
            ("RF-12", "Pagos con códigos QR", "GET qr/establecimientos, GET qr/base64, POST qr/pagar, GET qr/pagos, POST qr/anular", "Genera PNG Base64 con QRCoder, ejecuta pagos ACID (UPDLOCK, HOLDLOCK + idempotencia) y anulación."),
            ("RF-13", "Localizador de agencias y rutas", "GET api/eureka/agencias", "Consulta dbo.Agencia y en CLIWEB integra Leaflet + OpenStreetMap + Geolocation API + OSRM."),
        ],
        "clients": [
            ("Compartido (04. COMPARTIDO)", "EurekaBankDtos.cs, IEurekaBankApiClient, EurekaBankApiClient, IEurekaBankService, EurekaBankService y EurekaBankController."),
            ("Web (04. CLIWEB)", "CuentaController + vistas Razor Conversion.cshtml, PagosQr.cshtml (html5-qrcode) y Agencias.cshtml (Leaflet+OSRM)."),
            ("Escritorio (04. CLIESC)", "Diálogos WPF en MainWindow.xaml.cs para Conversión, Pagos QR y Agencias (OpenStreetMap)."),
            ("Móvil (04. CLIMOV)", "Paneles .NET MAUI PanelConversion, PanelPagosQr y PanelAgencias en MainPage.xaml."),
            ("Consola (04. CLICON)", "Opciones 6 (Conversión), 7 (Pagos QR) y 8 (Agencias) en MenuPrincipal.cs."),
        ],
        "ers": "01. UML/01. ERS/ERS_EUREKABANK_RESTFUL_DOTNET_BDDLOCAL_GR09.docx",
        "ecud": "01. UML/02. ECUD/ECUD_EUREKABANK_RESTFUL_DOTNET_BDDLOCAL_GR09.docx",
        "manual": "05. DOCUMENTACION/01. MANUAL TECNICO/MANUAL_TECNICO_EUREKABANK_RESTFUL_DOTNET_GR09.docx",
    },
]


def remove_existing_annex(doc: docx.Document) -> None:
    """Elimina cualquier anexo previo a partir de MARKER_TEXT para mantener idempotencia."""
    body = doc.element.body
    remove_from = None
    for idx, child in enumerate(list(body)):
        text = "".join(child.itertext())
        if MARKER_TEXT in text:
            remove_from = idx
            break
    if remove_from is not None:
        for child in list(body)[remove_from:]:
            body.remove(child)


def resolve_heading_style(doc: docx.Document, level: int) -> str:
    candidates = [f"Heading {level}", f"Título {level}", "Normal"]
    available = {s.name for s in doc.styles}
    for c in candidates:
        if c in available:
            return c
    return "Normal"


def add_table(doc: docx.Document, headers: list[str], rows: list[tuple[str, ...]]) -> None:
    available = {s.name for s in doc.styles}
    style = "Grid Table 4 Accent 4" if "Grid Table 4 Accent 4" in available else ("Table Grid" if "Table Grid" in available else None)
    table = doc.add_table(rows=1 + len(rows), cols=len(headers))
    if style:
        table.style = style
    for j, h in enumerate(headers):
        cell = table.rows[0].cells[j]
        cell.text = h
        for p in cell.paragraphs:
            for r in p.runs:
                r.bold = True
    for i, row in enumerate(rows, start=1):
        for j, val in enumerate(row):
            table.rows[i].cells[j].text = val


def update_ers(path: Path, v: dict) -> None:
    doc = docx.Document(path)
    remove_existing_annex(doc)
    h1 = resolve_heading_style(doc, 1)
    h2 = resolve_heading_style(doc, 2)

    doc.add_paragraph(f"{MARKER_TEXT} ({v['code']})", style=h1)
    doc.add_paragraph(
        f"Este anexo documenta la ampliación de la arquitectura {v['stack']} para la Unidad 2, "
        f"incorporando tres módulos Mashup y la extensión de base de datos sobre {v['db']}."
    )
    doc.add_paragraph("Nuevos requisitos funcionales Mashup", style=h2)
    add_table(doc, ["ID", "Módulo", "Operación / Endpoint", "Descripción técnica"], v["ops"])

    doc.add_paragraph("Extensión de base de datos", style=h2)
    doc.add_paragraph(
        f"El script {v['sql_script']} crea las tablas Agencia, Establecimiento, CodigoQR y PagoQR "
        f"con datos semilla (6 agencias y comercio Supermercado Los Andes con token QR activo)."
    )
    doc.save(path)


def update_ecud(path: Path, v: dict) -> None:
    doc = docx.Document(path)
    remove_existing_annex(doc)
    h1 = resolve_heading_style(doc, 1)
    h2 = resolve_heading_style(doc, 2)

    doc.add_paragraph(f"{MARKER_TEXT} — Casos de Uso ({v['code']})", style=h1)
    doc.add_paragraph(
        f"Se incorporan los casos de uso extendidos del segundo parcial sobre la arquitectura {v['stack']}:"
    )

    casos = [
        ("CU-06", "Convertir moneda en tiempo real", "Cliente autenticado",
         "El cliente selecciona moneda origen/destino y monto; el servidor consulta Frankfurter API y retorna tasa, fecha y monto convertido."),
        ("CU-07", "Pagar con código QR e historial/anulación", "Cliente autenticado",
         "El cliente consulta comercios afiliados (QR generado en servidor), confirma el pago atómico con idempotencia o anula un pago previo revirtiendo saldos."),
        ("CU-08", "Localizar agencias y calcular ruta", "Cliente autenticado",
         "El cliente consulta agencias activas; en cliente web visualiza marcadores en Leaflet/OpenStreetMap y traza rutas con OSRM."),
    ]
    doc.add_paragraph("Especificación resumida de nuevos casos de uso", style=h2)
    add_table(doc, ["Código", "Caso de uso", "Actor principal", "Flujo principal"], casos)
    doc.save(path)


def update_manual(path: Path, v: dict) -> None:
    doc = docx.Document(path)
    remove_existing_annex(doc)
    h1 = resolve_heading_style(doc, 1)
    h2 = resolve_heading_style(doc, 2)

    doc.add_paragraph(f"{MARKER_TEXT} — Guía Técnica ({v['code']})", style=h1)
    doc.add_paragraph(
        f"Implementación técnica de los módulos Mashup sobre {v['stack']} y {v['db']}."
    )

    doc.add_paragraph("Componentes del servidor y base de datos", style=h2)
    add_table(
        doc,
        ["Componente", "Detalle de implementación"],
        [
            ("Base de datos", f"Script {v['sql_script']}: tablas Agencia, Establecimiento, CodigoQR y PagoQR."),
            ("Conversión monetaria", "FrankfurterClient consume https://api.frankfurter.dev/v2/rate/{origen}/{destino}."),
            ("Generación de códigos QR", f"Biblioteca {v['qr_lib']} generando PNG Base64 (EUREKABANK|PAY|<token>)."),
            ("Contrato / Controlador", v["server_entry"]),
        ],
    )

    doc.add_paragraph("Integración en clientes", style=h2)
    add_table(doc, ["Cliente", "Funcionalidad integrada"], v["clients"])
    doc.save(path)


def main() -> None:
    updated = 0
    for v in VARIANTS:
        base = ROOT / "talleres" / v["dir"]
        update_ers(base / v["ers"], v)
        update_ecud(base / v["ecud"], v)
        update_manual(base / v["manual"], v)
        updated += 3
        print(f"[OK] {v['code']}: ERS, ECUD y Manual Técnico actualizados.")
    print(f"Total documentos Word actualizados: {updated}")


if __name__ == "__main__":
    main()
