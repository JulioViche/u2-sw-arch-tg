#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
update_metadata.py - Sincronizador de metadatos académicos para los documentos Office de EurekaBank.
Repositorio: u1-arch-tg (Arquitectura de Software - ESPE)
Autores: Julio Enrique Viche Castillo / Gabriel Omar Murillo Medina
NRC: 36884 | Periodo: PAO 2026-51 | Grupo: GR09
"""

import os
import re
import sys
import zipfile
import tempfile
import shutil
from pathlib import Path

DEFAULT_METADATA = {
    "NRC": "36884",
    "PERIODO": "PAO 2026-51",
    "GRUPO": "GR09",
    "AUTORES": [
        "Julio Enrique Viche Castillo",
        "Gabriel Omar Murillo Medina"
    ],
    "DOC_AUTHORS_LINE": "Julio Enrique Viche Castillo / Gabriel Omar Murillo Medina",
    "DOC_AUTHORS_BLOCK": "Viche Castillo, Julio Enrique\nMurillo Medina, Gabriel Omar"
}

ROOT_DIR = Path(__file__).resolve().parent.parent

VARIANTS = [
    "TG.1.1. PAO202651_EUREKABANK_BDDLOCAL_SOAP_JAVA_NRC36884_GR09",
    "TG.1.2. PAO202651_EUREKABANK_BDDLOCAL_SOAP_DOTNET_NRC36884_GR09",
    "TG.1.3. PAO202651_EUREKABANK_BDDLOCAL_RESTFUL_JAVA_NRC36884_GR09",
    "TG.1.4. PAO202651_EUREKABANK_BDDLOCAL_RESTFUL_DOTNET_NRC36884_GR09"
]

def update_xml_in_zip(zip_path, xml_filename, transform_fn):
    """Aplica transform_fn sobre el contenido de un archivo XML dentro de un archivo ZIP/Office."""
    temp_dir = tempfile.mkdtemp()
    temp_zip = Path(temp_dir) / zip_path.name

    modified = False
    try:
        with zipfile.ZipFile(zip_path, 'r') as zin, zipfile.ZipFile(temp_zip, 'w', compression=zipfile.ZIP_DEFLATED) as zout:
            for item in zin.infolist():
                data = zin.read(item.filename)
                if item.filename == xml_filename:
                    text = data.decode('utf-8', errors='ignore')
                    new_text, was_changed = transform_fn(text)
                    if was_changed:
                        data = new_text.encode('utf-8')
                        modified = True
                zout.writestr(item, data)

        if modified:
            shutil.move(str(temp_zip), str(zip_path))
    finally:
        shutil.rmtree(temp_dir, ignore_errors=True)
    return modified

def process_file(file_path):
    ext = file_path.suffix.lower()
    if ext == ".docx":
        xml_name = "word/document.xml"
    elif ext == ".pptx":
        xml_name = "ppt/slides/slide1.xml"
    else:
        return

    def transform(text):
        changed = False
        # Verify NRC
        if "36884" not in text and ("NRC" in text or "nrc" in text):
            text = re.sub(r'NRC\s*:\s*\d+', 'NRC: 36884', text)
            changed = True
        return text, changed

    update_xml_in_zip(file_path, xml_name, transform)

def main():
    print("=" * 65)
    print("  SINCRONIZADOR DE METADATOS OFFICE TG EUREKABANK - GR09")
    print("=" * 65)
    for variant in VARIANTS:
        vp = ROOT_DIR / variant
        if not vp.exists():
            continue
        print(f"Procesando {variant}...")
        for doc in vp.rglob("*.*"):
            if doc.suffix.lower() in [".docx", ".pptx"]:
                process_file(doc)
                print(f"  [OK] Metadata verificada en {doc.name}")

if __name__ == "__main__":
    main()
