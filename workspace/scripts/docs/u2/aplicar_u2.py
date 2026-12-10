"""Inserta en los Word de cada taller las secciones de la Unidad 2 escritas en las fuentes *_UNIDAD2.md.

Uso: python aplicar_u2.py <manual|ecud|ers> <TG.2.x> [salida.docx]
- manual: sustituye las capturas de 8.4-11.4, agrega los capítulos 14 (Mashup) y 15 (scripts DDL/DML),
  renumera 14-15 como 16-17, reconstruye los índices de figuras y tablas y elimina el anexo antiguo.
- ecud: sustituye el anexo antiguo por ECUD6-ECUD12 con el mismo formato de tabla de ECUD5.
- ers: sustituye el anexo antiguo por el anexo de requisitos de la Unidad 2.
Conserva portada, encabezados, pies, márgenes y secciones: solo se edita el cuerpo. Los índices y la tabla de
contenido se actualizan después con finalizar_word.ps1 (Word). Parte siempre del documento de la entrega.
"""
import copy
import re
import sys
from pathlib import Path

import docx
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Inches
from docx.text.paragraph import Paragraph
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from fuentes_u2 import RAIZ, TALLERES  # noqa: E402

W = "{http://schemas.openxmlformats.org/wordprocessingml/2006/main}"
A = "{http://schemas.openxmlformats.org/drawingml/2006/main}"
R_EMBED = "{http://schemas.openxmlformats.org/officeDocument/2006/relationships}embed"
ALTO_MAX = Inches(8.0)


# ---------------------------------------------------------------- Markdown
def leer_md(ruta):
    """Devuelve {destino: [bloques]} con bloques ('h', n, t) ('p', t) ('tabla', cap, filas) ('img', cap, ruta, ancho)
    ('code', cap, líneas) ('lista', título, elementos)."""
    destinos, actual, lineas, i = {}, None, ruta.read_text(encoding="utf-8").splitlines(), 0
    celdas = lambda l: [c.strip() for c in l.strip().strip("|").split(" | ")]  # noqa: E731
    while i < len(lineas):
        l = lineas[i]
        m = re.match(r"<!-- destino: (.+?) -->", l)
        if m:
            actual = destinos.setdefault(m.group(1), [])
        elif not l.strip() or l.startswith("<!--"):
            pass
        elif l.startswith("#"):
            n = len(l) - len(l.lstrip("#"))
            actual.append(("h", n, l[n:].strip()))
        elif l.startswith("Tabla:") or l.startswith("|"):
            cap = l[6:].strip() if l.startswith("Tabla:") else None
            i += 0 if cap is None else 1
            filas = []
            while i < len(lineas) and lineas[i].startswith("|"):
                if not re.match(r"^\|(-+\|)+$", lineas[i].strip()):
                    filas.append(celdas(lineas[i]))
                i += 1
            actual.append(("tabla", cap, filas))
            continue
        elif l.startswith("!["):
            m = re.match(r"!\[(.*)\]\((.*?)\)(\{ancho=([\d.]+)\})?$", l)
            actual.append(("img", m.group(1), RAIZ / m.group(2), float(m.group(4) or 6.0)))
        elif l.startswith("Script:"):
            cap, i = l[7:].strip(), i + 2
            codigo = []
            while lineas[i] != "```":
                codigo.append(lineas[i])
                i += 1
            actual.append(("code", cap, codigo))
        elif l.endswith(":") and i + 1 < len(lineas) and lineas[i + 1].startswith("- "):
            items, i = [], i + 1
            while i < len(lineas) and lineas[i].startswith("- "):
                items.append(lineas[i][2:])
                i += 1
            actual.append(("lista", l, items))
            continue
        else:
            actual.append(("p", l.strip()))
        i += 1
    return destinos


# ---------------------------------------------------------------- utilidades XML
def texto(el):
    return "".join(t.text or "" for t in el.iter(W + "t"))


def estilo(el):
    s = el.find(f"{W}pPr/{W}pStyle")
    return s.get(qn("w:val")) if s is not None else ""


def es_indice(el):
    """Línea de un índice (tabla de contenido, de ilustraciones o de tablas), no una leyenda."""
    return el.find(f".//{W}tab") is not None or "\t" in texto(el) or estilo(el).lower().startswith(("toc", "tdc"))


def tiene_imagen(el):
    return el.find(f".//{A}blip") is not None


def poner_texto(p_el, valor, rpr=None):
    """Deja un único run con el texto, conservando el formato del primer run (o rpr)."""
    runs = p_el.findall(f"{W}r")
    base = rpr if rpr is not None else (runs[0].find(f"{W}rPr") if runs else None)
    for hijo in list(p_el):
        if hijo.tag != W + "pPr":
            p_el.remove(hijo)
    r = OxmlElement("w:r")
    if base is not None:
        r.append(copy.deepcopy(base))
    t = OxmlElement("w:t")
    t.set(qn("xml:space"), "preserve")
    t.text = valor
    r.append(t)
    p_el.append(r)
    return r


def borrar(el):
    if el.find(f".//{W}sectPr") is not None:  # un salto de sección no se elimina: se vacía
        for hijo in list(el):
            if hijo.tag != W + "pPr":
                el.remove(hijo)
        return
    el.getparent().remove(el)


class Documento:
    def __init__(self, ruta):
        self.d = docx.Document(ruta)
        self.body = self.d.element.body
        self.marcas = max([int(b.get(qn("w:id"))) for b in self.body.iter(W + "bookmarkStart")] + [0]) + 1
        hijos = list(self.body)
        parrafos = [e for e in hijos if e.tag == W + "p"]
        self.etiqueta_fig = "Ilustración" if any(texto(p).startswith("Ilustración ") for p in self.body.iter(W + "p")) else "Figura"
        self.seq = any("SEQ " in (i.text or "") for i in self.body.iter(W + "instrText"))
        self.pageref = any("PAGEREF IxFigure" in (i.text or "") for i in self.body.iter(W + "instrText"))
        # Plantillas tomadas del propio documento.
        cap_fig = next(p for p in self.body.iter(W + "p") if re.match(rf"{self.etiqueta_fig} \d+\.", texto(p))
                       and not estilo(p).lower().startswith(("toc", "tdc")) and "\t" not in texto(p))
        self.pPr_cap_fig = copy.deepcopy(cap_fig.find(W + "pPr"))
        self.rPr_cap_fig = copy.deepcopy((cap_fig.findall(f".//{W}r") or [None])[0].find(W + "rPr")) \
            if cap_fig.findall(f".//{W}r") else None
        img = cap_fig.getprevious()
        while img is not None and not tiene_imagen(img):
            img = img.getprevious()
        self.pPr_img = copy.deepcopy(img.find(W + "pPr")) if img is not None and img.find(W + "pPr") is not None else None
        caps_tabla = [e for e in hijos if e.tag == W + "p" and re.match(r"Tabla \d+\.", texto(e))
                      and e.getnext() is not None and e.getnext().tag == W + "tbl"]
        self.pPr_cap_tab = copy.deepcopy(caps_tabla[0].find(W + "pPr")) if caps_tabla else self.pPr_cap_fig
        self.rPr_cap_tab = copy.deepcopy(caps_tabla[0].find(f".//{W}r/{W}rPr")) if caps_tabla else self.rPr_cap_fig
        tablas = [c.getnext() for c in caps_tabla if len(c.getnext().findall(W + "tr")) >= 3]
        self.tabla = next((t for t in tablas if self._tiene_cabecera(t)), tablas[0] if tablas else None)
        cuerpo = next(p for p in parrafos if estilo(p) in ("", "Normal") and len(texto(p)) > 120
                      and p.find(f"{W}pPr/{W}shd") is None and not tiene_imagen(p))
        self.pPr_p = copy.deepcopy(cuerpo.find(W + "pPr"))
        self.rPr_p = copy.deepcopy(cuerpo.find(f"{W}r/{W}rPr"))
        codigo = next((p for p in parrafos if p.find(f"{W}pPr/{W}shd") is not None
                       and "Consolas" in (p.find(f".//{W}rFonts").get(qn("w:ascii")) if p.find(f".//{W}rFonts") is not None else "")), None)
        self.pPr_code = copy.deepcopy(codigo.find(W + "pPr")) if codigo is not None else None
        if self.pPr_code is not None:
            kn = self.pPr_code.find(W + "keepNext")
            if kn is not None:
                self.pPr_code.remove(kn)
        self.rPr_code = copy.deepcopy(codigo.find(f"{W}r/{W}rPr")) if codigo is not None else None
        sec = self.d.sections[-1]
        self.ancho_util = sec.page_width - sec.left_margin - sec.right_margin
        self.cursor = None
        self.nuevas = []  # (etiqueta, párrafo) de los títulos creados

    @staticmethod
    def _tiene_cabecera(t):
        filas = t.findall(W + "tr")
        sombra = lambda tr: {s.get(qn("w:fill")) for s in tr.iter(W + "shd")}  # noqa: E731
        return sombra(filas[0]) != sombra(filas[1]) and len(filas[0].findall(W + "tc")) >= 2

    # -- inserción secuencial después de self.cursor
    def _poner(self, el):
        self.cursor.addnext(el)
        self.cursor = el
        return el

    def parrafo(self, valor, pPr=None, rPr=None, estilo_nombre=None):
        p = OxmlElement("w:p")
        if pPr is not None:
            pPr = copy.deepcopy(pPr)
            for sp in pPr.findall(W + "sectPr"):  # una plantilla que cerraba sección no debe crear otra
                pPr.remove(sp)
            p.append(pPr)
        self._poner(p)
        if estilo_nombre:
            Paragraph(p, self.d._body).style = self.d.styles[estilo_nombre]
        if valor is not None:
            poner_texto(p, valor, rPr)
        return p

    def titulo(self, nivel, valor):
        return self.parrafo(valor, estilo_nombre=f"Heading {nivel}")

    def texto(self, valor):
        return self.parrafo(valor, self.pPr_p, self.rPr_p)

    def marca(self, p, nombre):
        bid = str(self.marcas)
        self.marcas += 1
        ini, fin = OxmlElement("w:bookmarkStart"), OxmlElement("w:bookmarkEnd")
        ini.set(qn("w:id"), bid), ini.set(qn("w:name"), nombre), fin.set(qn("w:id"), bid)
        primero = next((h for h in p if h.tag != W + "pPr"), None)
        (primero.addprevious(ini) if primero is not None else p.append(ini))
        p.append(fin)

    def leyenda(self, etiqueta, valor):
        tabla = etiqueta == "Tabla"
        p = self.parrafo(None, self.pPr_cap_tab if tabla else self.pPr_cap_fig)
        rpr = self.rPr_cap_tab if tabla else self.rPr_cap_fig
        if self.seq:  # el número lo calcula Word con un campo SEQ, como el resto del documento
            poner_texto(p, f"{etiqueta} ", rpr)
            campo = OxmlElement("w:fldSimple")
            campo.set(qn("w:instr"), f" SEQ {etiqueta} \\* ARABIC ")
            r = OxmlElement("w:r")
            if rpr is not None:
                r.append(copy.deepcopy(rpr))
            t = OxmlElement("w:t")
            t.text = "0"
            r.append(t)
            campo.append(r)
            p.append(campo)
            r2 = copy.deepcopy(p.find(W + "r"))
            r2.find(W + "t").text = f". {valor}"
            p.append(r2)
        else:
            poner_texto(p, f"{etiqueta} 0. {valor}", rpr)
        self.nuevas.append((etiqueta, p))
        return p

    def imagen(self, ruta, ancho_pulg, leyenda=None):
        p = self.parrafo(None, self.pPr_img)
        ancho = min(Inches(ancho_pulg), self.ancho_util)
        with Image.open(ruta) as im:
            w, h = im.size
        if ancho * h / w > ALTO_MAX:
            ancho = int(ALTO_MAX * w / h)
        Paragraph(p, self.d._body).add_run().add_picture(str(ruta), width=ancho)
        if leyenda:
            self.leyenda(self.etiqueta_fig, leyenda.rstrip("."))
        return p

    def tabla_nueva(self, cap, filas):
        if cap:
            self.leyenda("Tabla", cap.rstrip("."))
        t = copy.deepcopy(self.tabla)
        trs = t.findall(W + "tr")
        cab, cuerpo = trs[0], trs[1]
        for tr in trs:
            t.remove(tr)
        n = len(filas[0])
        grid = t.find(W + "tblGrid")
        total = sum(int(g.get(qn("w:w"))) for g in grid.findall(W + "gridCol"))
        largos = [max(4, min(60, max(len(f[c]) for f in filas))) for c in range(n)]
        anchos = [int(total * (l ** 0.5) / sum(x ** 0.5 for x in largos)) for l in largos]
        for g in grid.findall(W + "gridCol"):
            grid.remove(g)
        for a in anchos:
            g = OxmlElement("w:gridCol")
            g.set(qn("w:w"), str(a))
            grid.append(g)
        for k, fila in enumerate(filas):
            modelo = cab if k == 0 else cuerpo
            tr = copy.deepcopy(modelo)
            tcs = tr.findall(W + "tc")
            for tc in tcs:
                tr.remove(tc)
            for c, valor in enumerate(fila):
                tc = copy.deepcopy(tcs[0] if c == 0 else tcs[-1])
                tcpr = tc.find(W + "tcPr")
                if tcpr is not None:
                    for x in tcpr.findall(W + "gridSpan") + tcpr.findall(W + "vMerge"):
                        tcpr.remove(x)
                    tcw = tcpr.find(W + "tcW")
                    if tcw is not None:
                        tcw.set(qn("w:w"), str(anchos[c])), tcw.set(qn("w:type"), "dxa")
                ps = tc.findall(W + "p")
                for extra in ps[1:]:
                    tc.remove(extra)
                poner_texto(ps[0], valor)
                tr.append(tc)
            t.append(tr)
        self._poner(t)
        return t

    def codigo(self, cap, lineas):
        p = self.parrafo(f"Script SQL: {cap}", self.pPr_cap_tab, self.rPr_cap_tab)
        kn = OxmlElement("w:keepNext")
        p.find(W + "pPr").insert(1, kn)
        for l in lineas:
            self.parrafo(l.replace("\t", "    "), self.pPr_code, self.rPr_code)

    def bloques(self, lista):
        for b in lista:
            if b[0] == "h":
                self.titulo(b[1], b[2])
            elif b[0] == "p":
                self.texto(b[1])
            elif b[0] == "tabla":
                self.tabla_nueva(b[1], b[2])
            elif b[0] == "img":
                self.imagen(b[2], b[3], b[1])
            elif b[0] == "code":
                self.codigo(b[1], b[2])
            elif b[0] == "lista":
                self.texto(b[1])
                for item in b[2]:
                    self.texto(item)

    # -- operaciones de conjunto
    def borrar_anexo_antiguo(self):
        inicio = next((p for p in self.body if p.tag == W + "p" and texto(p).startswith("Anexo Unidad 2")
                       and estilo(p).lower().startswith(("heading", "ttulo"))), None)  # no la entrada del índice
        if inicio is None:
            return None
        previo = inicio.getprevious()
        el = inicio
        while el is not None and el.tag != W + "sectPr":
            sig = el.getnext()
            borrar(el)
            el = sig
        return previo

    def renumerar_tipados(self):
        """Numera las leyendas escritas como texto (sin SEQ) en orden y corrige las referencias del texto."""
        if self.seq:
            return {}
        mapas = {}
        for etiqueta in (self.etiqueta_fig, "Tabla"):
            n, mapa = 0, {}
            for p in self.body.iter(W + "p"):
                tx = texto(p)
                m = re.match(rf"{etiqueta} (\d+)\. ", tx)
                if not m or es_indice(p):
                    continue
                n += 1
                if int(m.group(1)) != 0:
                    mapa.setdefault(int(m.group(1)), n)
                t0 = next(t for t in p.iter(W + "t") if t.text and etiqueta in t.text)
                t0.text = re.sub(rf"{etiqueta} \d+\.", f"{etiqueta} {n}.", t0.text, count=1)
            mapas[etiqueta] = mapa
            for p in self.body.iter(W + "p"):
                if re.match(rf"{etiqueta} \d+\. ", texto(p)):
                    continue
                for t in p.iter(W + "t"):
                    if t.text and etiqueta in t.text:
                        t.text = re.sub(rf"\b{etiqueta} (\d+)\b",
                                        lambda m: f"{etiqueta} {mapa.get(int(m.group(1)), int(m.group(1)))}", t.text)
        return mapas

    def leyendas(self, etiqueta):
        out = []
        for p in self.body.iter(W + "p"):
            tx = texto(p)
            if re.match(rf"{etiqueta} \d+\. ", tx) and not es_indice(p):
                out.append(p)
        return out

    def indice_pageref(self, etiqueta, prefijo):
        """Índice estático de leyendas con número de página por PAGEREF (Word actualiza las páginas)."""
        lineas = [p for p in self.body if p.tag == W + "p" and re.match(rf"{etiqueta} \d+\. ", texto(p)) and es_indice(p)]
        if not lineas:
            return
        modelo, ancla = copy.deepcopy(lineas[0]), lineas[0].getprevious()
        for p in lineas:
            p.getparent().remove(p)
        self.cursor = ancla
        for k, cap in enumerate(self.leyendas(etiqueta), 1):
            nombre = next((b.get(qn("w:name")) for b in cap.iter(W + "bookmarkStart")
                           if b.get(qn("w:name")).startswith(prefijo)), None)
            if nombre is None:
                nombre = f"{prefijo}{k}"
                self.marca(cap, nombre)
            linea = copy.deepcopy(modelo)
            for h in list(linea):
                if h.tag != W + "pPr":
                    linea.remove(h)
            rpr = modelo.find(f"{W}r/{W}rPr")
            poner_texto(linea, texto(cap).strip().rstrip("."), rpr)
            for tipo, valor in (("tab", None), ("begin", None), ("instr", f" PAGEREF {nombre} \\h "),
                                ("separate", None), ("num", "1"), ("end", None)):
                r = OxmlElement("w:r")
                if rpr is not None:
                    r.append(copy.deepcopy(rpr))
                if tipo == "tab":
                    r.append(OxmlElement("w:tab"))
                elif tipo == "instr":
                    i = OxmlElement("w:instrText")
                    i.set(qn("xml:space"), "preserve")
                    i.text = valor
                    r.append(i)
                elif tipo == "num":
                    t = OxmlElement("w:t")
                    t.text = valor
                    r.append(t)
                else:
                    f = OxmlElement("w:fldChar")
                    f.set(qn("w:fldCharType"), tipo)
                    r.append(f)
                linea.append(r)
            self._poner(linea)

    def indices_nuevos_pageref(self):
        """ERS con índice PAGEREF (IxFigureN/IxTableN): agrega las entradas de las leyendas nuevas."""
        for etiqueta, prefijo in ((self.etiqueta_fig, "IxFigure"), ("Tabla", "IxTable")):
            lineas = [p for p in self.body if p.tag == W + "p" and f"PAGEREF {prefijo}" in
                      "".join(i.text or "" for i in p.iter(W + "instrText"))]
            if not lineas:
                continue
            self.cursor = lineas[-1]
            for k, (et, cap) in enumerate([x for x in self.nuevas if x[0] == etiqueta], 1):
                nombre = f"{prefijo}U2_{k}"
                self.marca(cap, nombre)
                linea = copy.deepcopy(lineas[-1])
                t = linea.find(f"{W}r/{W}t")
                t.text = texto(cap).strip()
                for i in linea.iter(W + "instrText"):
                    i.text = f" PAGEREF {nombre} \\h "
                self._poner(linea)

    def guardar(self, ruta):
        self.d.save(ruta)


# ---------------------------------------------------------------- manual
def seccion(doc, patron):
    """Devuelve (título, elementos hasta el siguiente título) de la sección cuyo título cumple el patrón."""
    hijos = list(doc.body)
    i = next(k for k, e in enumerate(hijos) if e.tag == W + "p" and estilo(e).lower().startswith(("heading", "ttulo"))
             and re.match(patron, texto(e)))
    fin = next((k for k in range(i + 1, len(hijos)) if hijos[k].tag == W + "p"
                and estilo(hijos[k]).lower().startswith(("heading", "ttulo"))), len(hijos) - 1)
    return hijos[i], hijos[i + 1:fin]


def reconstruir_indice(doc, patron, etiqueta):
    _, elems = seccion(doc, patron)
    t = next(e for e in elems if e.tag == W + "tbl")
    trs = t.findall(W + "tr")
    modelo = trs[1]
    for tr in trs[1:]:
        t.remove(tr)
    for cap in doc.leyendas(etiqueta):
        m = re.match(rf"{etiqueta} (\d+)\. (.*?)\.?$", texto(cap).strip())
        tr = copy.deepcopy(modelo)
        tcs = tr.findall(W + "tc")
        poner_texto(tcs[0].find(W + "p"), m.group(1))
        poner_texto(tcs[1].find(W + "p"), re.sub(r"^\d+(\.\d+)* ", "", m.group(2)))
        t.append(tr)


def aplicar_manual(t, cfg, salida):
    ruta = RAIZ / "talleres" / cfg["carpeta"] / "05. DOCUMENTACION" / "01. MANUAL TECNICO" / f"{cfg['base_manual']}.docx"
    md = leer_md(RAIZ / "workspace" / "fuentes-docs" / t / "05. DOCUMENTACION" / "01. MANUAL TECNICO" /
                 f"{cfg['base_manual']}_UNIDAD2.md")
    doc = Documento(ruta)
    doc.borrar_anexo_antiguo()
    # 14 y 15 pasan a 16 y 17 para dejar sitio a los capítulos de la Unidad 2.
    cambio = {"14": "16", "15": "17"}
    for p in doc.body.iter(W + "p"):
        es_titulo = estilo(p).lower().startswith(("heading", "ttulo"))
        for tt in p.iter(W + "t"):
            if not tt.text:
                continue
            if es_titulo:
                tt.text = re.sub(r"^(14|15)(?=[ .\t])", lambda m: cambio[m.group(1)], tt.text)
            tt.text = re.sub(r"(Tabla \d+\. )(14|15)(\.\d)", lambda m: m.group(1) + cambio[m.group(2)] + m.group(3), tt.text)
            tt.text = re.sub(r"\b(secci[oó]n|cap[ií]tulo) (14|15)\b", lambda m: f"{m.group(1)} {cambio[m.group(2)]}", tt.text)
    for n in ("8", "9", "10", "11"):
        cab, elems = seccion(doc, rf"^{n}\.4 ")
        pasos = [e for e in elems if e.tag == W + "p" and re.match(r"^\d+\. ", texto(e))]
        for e in elems:
            if e not in pasos:
                borrar(e)
        doc.cursor = pasos[-1] if pasos else cab
        doc.bloques(md[f"{n}.4"])
    cab, _ = seccion(doc, r"^16 ")
    doc.cursor = cab.getprevious()
    doc.bloques(md["capitulos"])
    doc.renumerar_tipados()
    reconstruir_indice(doc, r"^16\.\d+ Índice de figuras", doc.etiqueta_fig)
    reconstruir_indice(doc, r"^16\.\d+ Índice de tablas", "Tabla")
    doc.guardar(salida or ruta)


# ---------------------------------------------------------------- ECUD
def celdas_unicas(tr):
    return tr.findall(W + "tc")


def aplicar_ecud(t, cfg, salida):
    carpeta = RAIZ / "talleres" / cfg["carpeta"] / "01. UML" / "02. ECUD"
    ruta = next(carpeta.glob("ECUD_*.docx"))
    md = leer_md(RAIZ / "workspace" / "fuentes-docs" / t / "01. UML" / "02. ECUD" / f"{cfg['base_ecud']}_UNIDAD2.md")
    doc = Documento(ruta)
    ultimo = doc.borrar_anexo_antiguo()
    hijos = list(doc.body)
    i5 = next(k for k, e in enumerate(hijos) if e.tag == W + "p" and texto(e).startswith("ECUD5 ")
              and estilo(e).lower().startswith(("heading", "ttulo")))
    i_fin = next(k for k in range(i5 + 1, len(hijos)) if hijos[k].tag == W + "tbl") + 1
    while i_fin < len(hijos) and hijos[i_fin].tag == W + "p" and not texto(hijos[i_fin]).strip() \
            and hijos[i_fin].find(f".//{W}sectPr") is None:
        i_fin += 1  # párrafos vacíos y saltos de página que separan un caso del siguiente
    modelo = hijos[i5:i_fin]
    doc.cursor = ultimo
    bloques = md["casos"]
    casos = [k for k, b in enumerate(bloques) if b[0] == "h"]
    n_ilus = len(doc.leyendas("Ilustración"))
    n_tab = len(doc.leyendas("Tabla"))
    for c, k in enumerate(casos):
        b = bloques[k:casos[c + 1] if c + 1 < len(casos) else len(bloques)]
        titulo, intro, campos, imgs = b[0][2], b[1][1], dict(b[2][2][1:]), [x for x in b if x[0] == "img"]
        flujo = next(x for x in b if x[0] == "tabla" and x[1] == "Flujo básico")[2][1:]
        alternos = next(x for x in b if x[0] == "lista")[2]
        finales = [x[1] for x in b if x[0] == "p"][1:]
        nuevos = [copy.deepcopy(e) for e in modelo]
        for e in nuevos:
            doc._poner(e)
        cab = nuevos[0]
        poner_texto(cab, titulo)
        poner_texto(next(e for e in nuevos[1:] if e.tag == W + "p" and texto(e).startswith("A continuación")), intro)
        n_tab += 1
        poner_texto(next(e for e in nuevos if e.tag == W + "p" and texto(e).startswith("Tabla ")),
                    f"Tabla {n_tab}. {b[2][1]}")
        tbl = next(e for e in nuevos if e.tag == W + "tbl")
        llenar_ecud(doc, tbl, campos, imgs, flujo, alternos, finales, n_ilus)
        n_ilus += 3
    doc.indice_pageref("Ilustración", "IxEcudFig")
    doc.indice_pageref("Tabla", "IxEcudTab")
    destino = salida or carpeta / f"{cfg['base_ecud']}.docx"
    doc.guardar(destino)
    if destino != ruta and not salida:
        ruta.unlink()


def llenar_ecud(doc, tbl, campos, imgs, flujo, alternos, finales, n_ilus):
    filas = tbl.findall(W + "tr")
    etiqueta = lambda tr: texto(celdas_unicas(tr)[0]).strip().rstrip(":")  # noqa: E731
    for tr in filas:
        tcs = celdas_unicas(tr)
        clave = etiqueta(tr)
        if clave in campos and len(tcs) >= 2:
            poner_texto(tcs[1].find(W + "p"), campos[clave])
            for extra in tcs[1].findall(W + "p")[1:]:
                tcs[1].remove(extra)
        if len(tcs) == 4 and texto(tcs[2]).strip().rstrip(":") in campos:
            poner_texto(tcs[3].find(W + "p"), campos[texto(tcs[2]).strip().rstrip(":")])
        if clave == "Gráfico":
            parrafos = tcs[1].findall(W + "p")
            con_img = [p for p in parrafos if tiene_imagen(p)]
            leyendas = [p for p in parrafos if texto(p).startswith("Ilustración")]
            for k, (p_img, p_cap, (_, cap, ruta, _)) in enumerate(zip(con_img, leyendas, imgs)):
                cambiar_imagen(doc, p_img, ruta)
                poner_texto(p_cap, f"Ilustración {n_ilus + k + 1}. {cap}")
    # Nombre del caso (fila bajo "Flujo Básico"), pasos y alternativas.
    i_fb = next(k for k, tr in enumerate(filas) if etiqueta(tr) == "Flujo Básico")
    poner_texto(celdas_unicas(filas[i_fb + 1])[0].find(W + "p"), campos["Nombre Caso de Uso"])
    i_fa = next(k for k, tr in enumerate(filas) if etiqueta(tr) == "Flujo Alternativo")
    pasos = filas[i_fb + 3:i_fa]
    modelo = pasos[0]
    for tr in pasos:
        tbl.remove(tr)
    ancla = filas[i_fb + 2]
    for actor, sistema in flujo:
        tr = copy.deepcopy(modelo)
        tcs = celdas_unicas(tr)
        poner_texto(tcs[0].find(W + "p"), actor)
        poner_texto(tcs[-1].find(W + "p"), sistema)
        ancla.addnext(tr)
        ancla = tr
    tc_alt = celdas_unicas(filas[i_fa + 1])[0]
    ps = tc_alt.findall(W + "p")
    for extra in ps[1:]:
        tc_alt.remove(extra)
    poner_texto(ps[0], alternos[0])
    previo = ps[0]
    for a in alternos[1:]:
        p = copy.deepcopy(ps[0])
        poner_texto(p, a)
        previo.addnext(p)
        previo = p
    for tr, valor in zip(filas[i_fa + 2:], finales):
        poner_texto(celdas_unicas(tr)[0].find(W + "p"), valor)


def cambiar_imagen(doc, p, ruta):
    blip = p.find(f".//{A}blip")
    rid, _ = doc.d.part.get_or_add_image(str(ruta))
    blip.set(R_EMBED, rid)
    with Image.open(ruta) as im:
        w, h = im.size
    ext = p.find(".//{http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing}extent")
    cx = int(ext.get("cx"))
    cy = int(cx * h / w)
    if cy > ALTO_MAX:
        cx, cy = int(ALTO_MAX * w / h), int(ALTO_MAX)
    for e in (ext, p.find(f".//{A}ext")):
        e.set("cx", str(cx)), e.set("cy", str(cy))


# ---------------------------------------------------------------- ERS
def aplicar_ers(t, cfg, salida):
    carpeta = RAIZ / "talleres" / cfg["carpeta"] / "01. UML" / "01. ERS"
    ruta = carpeta / f"{cfg['base_ers']}.docx"
    if not ruta.exists():
        ruta = next(p for p in carpeta.glob("ERS_*.docx") if "BDDLOCAL" in p.name or p.stem == cfg["base_ers"])
    md = leer_md(RAIZ / "workspace" / "fuentes-docs" / t / "01. UML" / "01. ERS" / f"{cfg['base_ers']}_UNIDAD2.md")
    doc = Documento(ruta)
    doc.cursor = doc.borrar_anexo_antiguo()
    doc.bloques(md["anexo"])
    doc.renumerar_tipados()
    if doc.pageref:
        doc.indices_nuevos_pageref()
    destino = salida or carpeta / f"{cfg['base_ers']}.docx"
    doc.guardar(destino)
    if destino != ruta and not salida:
        ruta.unlink()


if __name__ == "__main__":
    tipo, taller = sys.argv[1], sys.argv[2]
    salida = Path(sys.argv[3]) if len(sys.argv) > 3 else None
    {"manual": aplicar_manual, "ecud": aplicar_ecud, "ers": aplicar_ers}[tipo](taller, TALLERES[taller], salida)
    print("OK", tipo, taller, salida or "")
