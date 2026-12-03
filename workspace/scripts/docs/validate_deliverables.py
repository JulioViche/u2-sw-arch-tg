#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
validate_deliverables.py - Validador de estructura y contenido de entregables para TG.
Repositorio: u1-arch-tg (Arquitectura de Software - ESPE)
"""

import os
import sys
import zipfile
from pathlib import Path

ROOT_DIR = Path(__file__).resolve().parent.parent

PREFIXES = [
    ("TG.1.1", "SOAP Java CON BDD"),
    ("TG.1.2", "SOAP .NET CON BDD"),
    ("TG.1.3", "RESTful Java CON BDD"),
    ("TG.1.4", "RESTful .NET CON BDD")
]

REQUIRED_SUBDIRS = [
    "01. UML/01. ERS",
    "01. UML/02. ECUD",
    "01. UML/03. DIAGRAMAS UML",
    "02. MER",
    "03. BDD",
    "04. CLICON",
    "04. CLIESC",
    "04. CLIMOV",
    "04. CLIWEB",
    "04. SERVIDOR",
    "05. DOCUMENTACION"
]

REQUIRED_AUTHORS = [
    "Julio Enrique Viche Castillo",
    "Gabriel Omar Murillo Medina"
]

def find_variant_dir(prefix):
    for d in ROOT_DIR.iterdir():
        if d.is_dir() and d.name.startswith(prefix):
            return d
    return None

def validate_variant(prefix, label):
    variant_path = find_variant_dir(prefix)
    if not variant_path:
        print(f"\n--- Validando {prefix} ({label}) ---")
        print(f"  [PENDIENTE] Carpeta del proyecto con prefijo {prefix} aun no encontrada.")
        return 1

    print(f"\n--- Validando {variant_path.name} ---")
    errors = 0

    # 1. Validar subcarpetas requeridas
    for sub in REQUIRED_SUBDIRS:
        sub_path = variant_path / sub
        if not sub_path.exists():
            print(f"  [ERROR] Subcarpeta faltante: {sub}")
            errors += 1
        else:
            print(f"  [OK] Subcarpeta presente: {sub}")

    return errors

def main():
    print("=" * 65)
    print("  AUDITORIA DE ENTREGABLES FORMALES TG (EUREKABANK) - GR09")
    print("=" * 65)
    total_errors = 0
    for prefix, label in PREFIXES:
        total_errors += validate_variant(prefix, label)

    print("\n" + "=" * 65)
    if total_errors == 0:
        print("  [EXITO] Todos los proyectos cumplen con la estructura al 100%.")
    else:
        print(f"  [AVISO] Se detectaron {total_errors} elementos pendientes o faltantes.")
    print("=" * 65)
    return total_errors

if __name__ == "__main__":
    sys.exit(main())
