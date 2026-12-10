"""Pone la lista de referencias de fuentes_u2.referencias() en el ERS, el ECUD, el manual y la presentación.

Uso: python referencias_u2.py <TG.2.x> [carpeta_salida]
- ERS: sustituye el contenido de BIBLIOGRAFÍA (o "Bibliografía y fuentes técnicas").
- ECUD: agrega o actualiza la sección REFERENCIAS al final.
- Manual: agrega o actualiza el capítulo "18 Referencias" tras "17 Conclusiones y recomendaciones".
- Presentación: reparte la lista en diapositivas "Bibliografía (k/n)" clonadas de la actual.
Se puede volver a ejecutar: reemplaza la lista, no la duplica. El formato se copia del propio documento.
"""
import copy
import re
import sys
from pathlib import Path

import docx
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.text.paragraph import Paragraph
from pptx import Presentation
from pptx.enum.text import PP_ALIGN
from pptx.util import Pt

sys.path.insert(0, str(Path(__file__).parent))
from fuentes_u2 import RAIZ, TALLERES, referencias  # noqa: E402
from aplicar_u2 import W, borrar, poner_texto  # noqa: E402
from presentacion_u2 import clonar  # noqa: E402

POR_DIAPOSITIVA = 9


def nombre_estilo(doc, el):
    return Paragraph(el, doc._body).style.name if el.tag == W + "p" else ""


def es_titulo(doc, el, niveles):
    return nombre_estilo(doc, el) in {f"Heading {n}" for n in niveles}


def rellenar(doc, titulo, modelo, refs, niveles):
    """Borra lo que hay bajo `titulo` hasta el siguiente título y pone una línea por referencia con el formato de `modelo`."""
    ppr = copy.deepcopy(modelo.find(W + "pPr")) if modelo.find(W + "pPr") is not None else None
    if ppr is not None:
        for s in ppr.findall(W + "sectPr") + ppr.findall(W + "numPr"):
            ppr.remove(s)
    rpr = next(iter(modelo.iter(W + "rPr")), None)
    el = titulo.getnext()
    while el is not None and el.tag != W + "sectPr" and not es_titulo(doc, el, niveles):
        siguiente = el.getnext()
        borrar(el)
        el = siguiente
    ancla = titulo
    for ref in refs:
        p = docx.oxml.OxmlElement("w:p")
        if ppr is not None:
            p.append(copy.deepcopy(ppr))
        poner_texto(p, ref, rpr)
        Paragraph(p, doc._body).alignment = WD_ALIGN_PARAGRAPH.LEFT  # justificado estira las URL largas
        ancla.addnext(p)
        ancla = p


def con_texto(doc, el, estilo_titulo):
    return el.tag == W + "p" and Paragraph(el, doc._body).text.strip() and nombre_estilo(doc, el) != estilo_titulo


def al_final(doc, titulo_texto, modelo_titulo, niveles):
    """Devuelve el título `titulo_texto`; si no existe, lo crea al final clonando `modelo_titulo`."""
    body = doc.element.body
    for el in body.iterchildren(W + "p"):
        if es_titulo(doc, el, niveles) and Paragraph(el, doc._body).text.strip() == titulo_texto:
            return el
    nuevo = copy.deepcopy(modelo_titulo)
    poner_texto(nuevo, titulo_texto)
    body[-1].addprevious(nuevo)  # body[-1] es el sectPr final
    return nuevo


def ers(doc, refs):
    ps = doc.element.body.findall(W + "p")
    titulo = next(el for el in ps if es_titulo(doc, el, [1]) and
                  re.fullmatch(r"BIBLIOGRAFÍA|Bibliografía y fuentes técnicas", Paragraph(el, doc._body).text.strip()))
    # El formato de las líneas se toma de Conclusiones: el texto de la bibliografía anterior puede estar resaltado.
    conclusiones = next(el for el in ps if es_titulo(doc, el, [1]) and
                        Paragraph(el, doc._body).text.strip().lower() == "conclusiones")
    sig = conclusiones.getnext()
    while not con_texto(doc, sig, "Heading 1"):
        sig = sig.getnext()
    rellenar(doc, titulo, sig, refs, [1])


def ecud(doc, refs):
    ps = doc.element.body.findall(W + "p")
    h1 = [el for el in ps if es_titulo(doc, el, [1]) and Paragraph(el, doc._body).text.startswith("ECUD")]
    modelo = next(el for el in ps if Paragraph(el, doc._body).text.startswith("A continuación, se presenta"))
    rellenar(doc, al_final(doc, "REFERENCIAS", h1[-1], [1]), modelo, refs, [1])


def manual(doc, refs):
    ps = doc.element.body.findall(W + "p")
    cap17 = next(el for el in ps if es_titulo(doc, el, [2]) and Paragraph(el, doc._body).text.startswith("17 "))
    modelo = cap17.getnext()
    rellenar(doc, al_final(doc, "18 Referencias", cap17, [1, 2]), modelo, refs, [1, 2])


def presentacion(prs, refs):
    def titulo(s):
        return next((sh for sh in s.shapes if sh.is_placeholder and sh.placeholder_format.type == 1), None) or \
               next((sh for sh in s.shapes if sh.is_placeholder and sh.placeholder_format.idx == 0), None)

    biblio = [s for s in prs.slides if titulo(s) is not None and titulo(s).text_frame.text.startswith("Bibliografía")]
    base = biblio[0]
    for s in biblio[1:]:  # al repetir, se quitan las diapositivas extra de una ejecución anterior
        sid = next(x for x in prs.slides._sldIdLst if prs.slides.get(int(x.get("id"))) is s)
        prs.part.drop_rel(sid.rId)
        prs.slides._sldIdLst.remove(sid)
    grupos = [refs[i:i + POR_DIAPOSITIVA] for i in range(0, len(refs), POR_DIAPOSITIVA)]
    lista = prs.slides._sldIdLst
    pos = list(prs.slides).index(base)
    for k, grupo in enumerate(grupos):
        s = base if k == 0 else clonar(prs, base)
        if k:
            el = lista[-1]
            lista.remove(el)
            lista.insert(pos + k, el)
        tf = titulo(s).text_frame
        tf.paragraphs[0].runs[0].text = f"Bibliografía ({k + 1}/{len(grupos)})"
        for r in tf.paragraphs[0].runs[1:]:
            r._r.getparent().remove(r._r)
        cuerpo = next(sh for sh in s.shapes if sh.is_placeholder and sh.placeholder_format.idx == 1)
        cuerpo.text_frame.word_wrap = True
        ps = cuerpo.text_frame.paragraphs
        modelo = ps[0]
        for p in ps[1:]:
            p._p.getparent().remove(p._p)
        for r in modelo.runs[1:]:
            r._r.getparent().remove(r._r)
        for i, ref in enumerate(grupo):
            p = modelo if i == 0 else cuerpo.text_frame.add_paragraph()
            if i and modelo._p.pPr is not None:
                p._p.insert(0, copy.deepcopy(modelo._p.pPr))
            r = p.runs[0] if p.runs else p.add_run()
            if i and modelo.runs[0]._r.rPr is not None:
                r._r.insert(0, copy.deepcopy(modelo.runs[0]._r.rPr))
            r.text = ref
            r.font.size = Pt(11)
            p.space_after = Pt(3)
            p.alignment = PP_ALIGN.LEFT  # justificado estira las URL largas
    return len(grupos)


def main(t, salida=None):
    cfg = TALLERES[t]
    tg = RAIZ / "talleres" / cfg["carpeta"]
    refs = referencias(cfg)
    destino = Path(salida) if salida else None
    for ruta, funcion in [(tg / "01. UML" / "01. ERS" / f"{cfg['base_ers']}.docx", ers),
                          (tg / "01. UML" / "02. ECUD" / f"{cfg['base_ecud']}.docx", ecud),
                          (tg / "05. DOCUMENTACION" / "01. MANUAL TECNICO" / f"{cfg['base_manual']}.docx", manual)]:
        doc = docx.Document(ruta)
        funcion(doc, refs)
        doc.save(destino / ruta.name if destino else ruta)
        print(t, ruta.name)
    carpeta = tg / "05. DOCUMENTACION" / "02. PRESENTACION"
    ruta = next(p for p in carpeta.glob("PRESENTACION_*.pptx") if ".updated." not in p.name)
    prs = Presentation(ruta)
    print(t, ruta.name, "diapositivas de bibliografía:", presentacion(prs, refs))
    prs.save(destino / ruta.name if destino else ruta)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else None)
