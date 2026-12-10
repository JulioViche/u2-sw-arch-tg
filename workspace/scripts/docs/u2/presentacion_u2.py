"""Actualiza la presentación de un taller con la Unidad 2, conservando plantilla, barra de agenda y estilo.

Uso: python presentacion_u2.py <TG.2.x> [salida.pptx]
1. Sustituye las capturas de interfaz antiguas de las secciones de consola, escritorio y web por las capturas
   actuales (mismo recuadro, proporción conservada). Los diagramas no se tocan.
2. Inserta antes de "Conclusiones" las diapositivas de Mashup, base de datos en la nube, servicios externos,
   recorridos web y móvil y scripts DDL/DML, clonadas de la diapositiva 3 (texto) para heredar su formato.
Los datos salen de fuentes_u2.py, igual que el manual.
"""
import copy
import re
import sys
from pathlib import Path

from PIL import Image
from pptx import Presentation
from pptx.enum.text import MSO_ANCHOR
from pptx.util import Emu, Inches

sys.path.insert(0, str(Path(__file__).parent))
from fuentes_u2 import CAPTURAS, CASOS, MOVIL_SI, RAIZ, TALLERES, TEXTO, TIPO_SCRIPT, AJUSTES, CLIENTE  # noqa: E402

SECCIONES = [("con", r"CLIENTE DE CONSOLA"), ("esc", r"CLIENTE DE ESCRITORIO"), ("web", r"CLIENTE WEB"),
             ("mov", r"CLIENTE M[ÓO]VIL")]
CLAVES = [("Rechace|rechaz|inválid", "TransferenciaRechazada"), ("Transfer", "TransferenciaFormulario"),
          ("Movimiento", "Movimientos"), ("Dep[óo]sito", "DepositoFormulario"), ("sesi[óo]n|Acceso|login", "InicioSesion")]
AREA = (Inches(0.64), Inches(3.05), Inches(9.3), Inches(4.15))  # x, y, ancho, alto bajo el texto


def blancura(blob):
    """Fracción de píxeles casi blancos: los diagramas superan 0,82; las capturas de interfaz no llegan a 0,80."""
    from io import BytesIO
    im = Image.open(BytesIO(blob)).convert("RGB").resize((150, 100))
    return sum(1 for p in im.get_flattened_data() if min(p) > 232) / 15000


def proporcion(blob):
    from io import BytesIO
    w, h = Image.open(BytesIO(blob)).size
    return h / w


def encajar(ruta, x, y, w, h):
    with Image.open(ruta) as im:
        iw, ih = im.size
    escala = min(w / iw, h / ih)
    ancho, alto = int(iw * escala), int(ih * escala)
    return x + (w - ancho) // 2, y + (h - alto) // 2, ancho, alto


def reemplazar_capturas(prs, t, cfg):
    raiz = RAIZ / "workspace" / "capturas" / cfg["capturas"]
    seccion, usadas, cambios = None, {}, 0
    for n, s in enumerate(prs.slides, 1):
        texto = " ".join(sh.text_frame.text for sh in s.shapes if sh.has_text_frame and not sh.name.startswith("Rect"))
        for clave, patron in SECCIONES:
            if re.search(patron, texto):
                seccion = clave
        if "Conclusiones" in texto or "MÓDULOS MASHUP" in texto:  # las diapositivas nuevas ya traen capturas actuales
            break
        if seccion is None:
            continue
        lista = CAPTURAS[t][seccion]
        for sh in list(s.shapes):
            if sh.shape_type != 13 or sh.name == "Captura actual":
                continue
            r = proporcion(sh.image.blob)
            # Tiras estrechas (barras, mensajes) y diagramas conservan su imagen.
            if not 0.45 <= r <= (2.4 if seccion == "mov" else 1.5) or blancura(sh.image.blob) >= 0.8:
                continue
            nombre = next((c for patron, c in CLAVES if re.search(patron, texto)), None)
            candidatas = [a for a in lista if nombre and a.endswith(nombre)] or \
                [a for a in lista if a not in usadas.get(seccion, set())] or lista
            archivo = candidatas[0]
            usadas.setdefault(seccion, set()).add(archivo)
            ruta = raiz / f"{archivo}.png"
            x, y, w, h = encajar(ruta, sh.left, sh.top, sh.width, sh.height)
            nueva = s.shapes.add_picture(str(ruta), x, y, w, h)
            nueva.name = "Captura actual"
            sh._element.addprevious(nueva._element)  # misma posición en el orden de dibujo
            sh._element.getparent().remove(sh._element)
            cambios += 1
            print(f"  diapositiva {n}: {archivo}")
    return cambios


def clonar(prs, modelo):
    nueva = prs.slides.add_slide(modelo.slide_layout)
    for sh in list(nueva.shapes):
        sh._element.getparent().remove(sh._element)
    mapa = {}
    for rid, rel in modelo.part.rels.items():
        if "slideLayout" in rel.reltype or "notesSlide" in rel.reltype:
            continue
        mapa[rid] = (nueva.part.rels.get_or_add_ext_rel(rel.reltype, rel.target_ref) if rel.is_external
                     else nueva.part.rels.get_or_add(rel.reltype, rel.target_part))
    for el in modelo.shapes._spTree.iterchildren():
        if el.tag.endswith(("}nvGrpSpPr", "}grpSpPr")):
            continue
        copia = copy.deepcopy(el)
        for nodo in copia.iter():
            for atr, valor in list(nodo.attrib.items()):
                if atr.startswith("{http://schemas.openxmlformats.org/officeDocument/2006/relationships}") and valor in mapa:
                    nodo.set(atr, mapa[valor])
        nueva.shapes._spTree.append(copia)
    return nueva


def escribir(cuerpo, lineas):
    tf = cuerpo.text_frame
    modelo = tf.paragraphs[0]
    tam = next((r.font.size for p in tf.paragraphs for r in p.runs if r.font.size), None)
    for p in tf.paragraphs[1:]:
        p._p.getparent().remove(p._p)
    for r in modelo.runs[1:]:
        r._r.getparent().remove(r._r)
    for i, linea in enumerate(lineas):
        p = modelo if i == 0 else tf.add_paragraph()
        if i:
            p._p.insert(0, copy.deepcopy(modelo._p.pPr)) if modelo._p.pPr is not None else None
        r = p.runs[0] if p.runs else p.add_run()
        r.text = linea
        if tam:
            r.font.size = tam if i == 0 else Emu(int(tam * 0.85))


def quitar_resaltado(s):
    """La diapositiva modelo resalta OBJETIVO en la agenda lateral; las nuevas solo resaltan DESARROLLO."""
    for sh in s.shapes:
        if not sh.has_text_frame or "MARCO TE" not in sh.text_frame.text:
            continue
        ps = sh.text_frame.paragraphs
        for i, par in enumerate(ps[:-1]):
            if par.text.strip() == "OBJETIVO" and ps[i + 1].runs:
                normal = ps[i + 1].runs[0]._r.rPr
                for r in par.runs:
                    if r._r.rPr is not None:
                        r._r.remove(r._r.rPr)
                    r._r.insert(0, copy.deepcopy(normal))


def diapositiva(prs, modelo, lineas, imagenes=(), alto_texto=None):
    s = clonar(prs, modelo)
    quitar_resaltado(s)
    cuerpo = next(sh for sh in s.shapes if sh.is_placeholder and sh.placeholder_format.idx == 1)
    escribir(cuerpo, lineas)
    cuerpo.text_frame.vertical_anchor = MSO_ANCHOR.TOP
    cuerpo.top = Inches(2.04)
    if imagenes:
        x0, y0, w0, h0 = AREA
        cuerpo.height = alto_texto or Inches(0.95)
        hueco = Inches(0.15)
        ancho = (w0 - hueco * (len(imagenes) - 1)) // len(imagenes)
        for i, ruta in enumerate(imagenes):
            x, y, w, h = encajar(ruta, x0 + i * (ancho + hueco), y0, ancho, h0)
            s.shapes.add_picture(str(ruta), x, y, w, h)
    return s


def leyenda(t, archivo):
    clave = "movm" if archivo.startswith("movil") else "webm"
    return AJUSTES.get((t, archivo)) or TEXTO[archivo.split("/")[1].split("-", 1)[1]].format(c=CLIENTE[clave])


def nuevas_diapositivas(prs, t, cfg):
    modelo = prs.slides[2]
    tg = RAIZ / "talleres" / cfg["carpeta"]
    uml = tg / "01. UML" / "03. DIAGRAMAS UML"
    cap = RAIZ / "workspace" / "capturas" / cfg["capturas"]
    movil = [c[1] for c in CASOS if c[1] in MOVIL_SI[t]]
    nuevas = [
        diapositiva(prs, modelo, ["2.9 MÓDULOS MASHUP · UNIDAD 2",
                                  f"Web: CU-11 a CU-17. Móvil: {movil[0]} a {movil[-1]}. Escritorio y consola mantienen "
                                  "las operaciones bancarias de la Unidad 1."],
                    [uml / "01_CASOS_DE_USO" / "GR09_CasosUso_CU_Mashup.png"]),
        diapositiva(prs, modelo, ["2.9 MÓDULOS MASHUP · CASOS DE USO INCORPORADOS"] + [f"{c[1]} {c[3]} · {c[4]}" for c in CASOS]),
        diapositiva(prs, modelo, ["2.10 BASE DE DATOS EN LA NUBE",
                                  f"{cfg['motor']} en AWS ({cfg['nube']}); acceso por túnel de Session Manager y "
                                  "credenciales en variables de entorno. Tablas: Agencia, Establecimiento, CodigoQR, PagoQR"
                                  + ("" if cfg["java"] else ", SolicitudPagoQR") + " y rol en Credenciales."],
                    [tg / "02. MER" / "03. FISICO" / cfg["fisico"]]),
        diapositiva(prs, modelo, ["2.11 SERVICIOS EXTERNOS",
                                  f"Frankfurter API (tasas, desde el servidor) · Leaflet y OpenStreetMap (mapa) · OSRM "
                                  f"(tiempos y rutas) · {cfg['qr']} y qrcode.js (códigos QR). Secuencia de un pago QR:"],
                    [uml / "03_SECUENCIA" / "GR09_Secuencia_DS_PagoQr.png"]),
    ]
    web = CAPTURAS[t]["webm"]
    for i in range(0, len(web), 2):
        par = web[i:i + 2]
        nuevas.append(diapositiva(prs, modelo, ["2.12 RECORRIDO MASHUP · CLIENTE WEB",
                                                " · ".join(leyenda(t, a) for a in par) + "."],
                                  [cap / f"{a}.png" for a in par]))
    mov = CAPTURAS[t]["movm"]
    for i in range(0, len(mov), 4):
        grupo = mov[i:i + 4]
        nuevas.append(diapositiva(prs, modelo, ["2.13 RECORRIDO MASHUP · CLIENTE MÓVIL",
                                                " · ".join(leyenda(t, a).replace(" en el cliente móvil", "") for a in grupo) + "."],
                                  [cap / f"{a}.png" for a in grupo]))
    bdd = tg / "03. BDD"
    scripts = sorted((orden, f.name, prop) for f in bdd.glob("*.sql") for patron, orden, prop in TIPO_SCRIPT
                     if re.match(patron, f.name))
    nuevas.append(diapositiva(prs, modelo, ["2.14 SCRIPTS DE BASE DE DATOS (DDL Y DML)"] +
                              [f"{i}. {nombre}: {prop}" for i, (_, nombre, prop) in enumerate(scripts, 1)] +
                              ["El manual técnico (sección 15) reproduce cada script como código editable, "
                               "con contraseñas y hashes omitidos."]))
    # Las diapositivas nuevas quedan antes de "Conclusiones".
    lista = prs.slides._sldIdLst
    ids = list(lista)[-len(nuevas):]
    destino = next(i for i, s in enumerate(prs.slides) if any(sh.has_text_frame and sh.text_frame.text.strip() == "Conclusiones"
                                                             for sh in s.shapes))
    for k, el in enumerate(ids):
        lista.remove(el)
        lista.insert(destino + k, el)
    return len(nuevas)


def main(t, salida=None):
    cfg = TALLERES[t]
    carpeta = RAIZ / "talleres" / cfg["carpeta"] / "05. DOCUMENTACION" / "02. PRESENTACION"
    ruta = next(p for p in carpeta.glob("PRESENTACION_*.pptx") if ".updated." not in p.name)
    prs = Presentation(ruta)
    hecho = any("MÓDULOS MASHUP" in sh.text_frame.text for s in prs.slides for sh in s.shapes if sh.has_text_frame)
    print(t, "capturas sustituidas:", reemplazar_capturas(prs, t, cfg))
    if not hecho:  # se puede volver a ejecutar: no duplica las diapositivas de la Unidad 2
        print(t, "diapositivas nuevas:", nuevas_diapositivas(prs, t, cfg))
    prs.save(salida or ruta)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else None)
