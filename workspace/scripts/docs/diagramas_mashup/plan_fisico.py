"""Extrae de los scripts DDL Mashup las tablas, columnas y claves foráneas para el modelo físico de PowerDesigner.

Uso: python plan_fisico.py <salida.txt> <script.sql>...
Líneas: T|tabla ; C|tabla|columna|tipo|pk(1/0)|obligatoria(1/0) ; R|hija|columna|padre|columna_padre ; A|tabla|columna|tipo (ALTER ADD)
"""
import re
import sys

TABLA = re.compile(r"CREATE TABLE\s+(?:IF NOT EXISTS\s+)?(?:dbo\.)?`?(\w+)`?\s*\((.*?)\n\s*\)\s*(?:ENGINE[^;]*)?;?", re.S | re.I)
FK = re.compile(r"FOREIGN KEY\s*\((\w+)\)\s*REFERENCES\s+(?:dbo\.)?`?(\w+)`?\s*\((\w+)\)", re.I)
ADD = re.compile(r"ALTER TABLE\s+(?:dbo\.)?`?(\w+)`?\s+(?:WITH CHECK\s+)?ADD\s+(?:COLUMN\s+)?(\w+)\s+([A-Z]+(?:\(\d+(?:,\d+)?\))?)", re.I)
ADD_FK = re.compile(r"ALTER TABLE\s+(?:dbo\.)?`?(\w+)`?\s+ADD\s+(\w+)\s+[^;]*?REFERENCES\s+(?:dbo\.)?`?(\w+)`?\s*\((\w+)\)", re.I | re.S)


def plan(textos):
    out, vistos = [], set()
    for sql in textos:
        sql = re.sub(r"--[^\n]*", "", sql)
        for nombre, cuerpo in TABLA.findall(sql):
            if nombre in vistos:
                continue
            vistos.add(nombre)
            out.append(f"T|{nombre}")
            for linea in cuerpo.split("\n"):
                m = re.match(r"\s*`?(\w+)`?\s+([A-Z]+(?:\s*\(\d+(?:\s*,\s*\d+)?\))?)(.*)", linea, re.I)
                if not m or m.group(1).upper() in ("CONSTRAINT", "PRIMARY", "FOREIGN", "UNIQUE", "KEY", "INDEX", "CHECK", "ON", "REFERENCES"):
                    continue
                resto = m.group(3).upper()
                pk = "PRIMARY KEY" in resto
                obligatoria = pk or "NOT NULL" in resto
                out.append(f"C|{nombre}|{m.group(1)}|{m.group(2).replace(' ', '').upper()}|{int(pk)}|{int(obligatoria)}")
            out += [f"R|{nombre}|{c}|{p}|{pc}" for c, p, pc in FK.findall(cuerpo)]
        for tabla, col, padre, pcol in ADD_FK.findall(sql):
            out.append(f"A|{tabla}|{col}|INT")
            out.append(f"R|{tabla}|{col}|{padre}|{pcol}")
        for tabla, col, tipo in ADD.findall(sql):
            if f"A|{tabla}|{col}|INT" not in out and col.upper() != "CONSTRAINT":
                out.append(f"A|{tabla}|{col}|{tipo.upper()}")
    return out


if __name__ == "__main__":
    lineas = plan(open(f, encoding="utf-8-sig").read() for f in sys.argv[2:])
    assert any(l == "T|PagoQR" for l in lineas) and any(l.startswith("R|PagoQR|") for l in lineas), lineas
    open(sys.argv[1], "w", encoding="utf-8").write("\n".join(lineas) + "\n")
    print("\n".join(lineas))
