import urllib.request
import xml.etree.ElementTree as ET
import sys

URL = "http://localhost:5083/WSEureka"

def soap_request(action, body_content):
    envelope = f"""<?xml version="1.0" encoding="utf-8"?>
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/" xmlns:ws="http://ws.monster.edu.ec/">
    <soap:Header/>
    <soap:Body>
        {body_content}
    </soap:Body>
</soap:Envelope>"""
    headers = {
        "Content-Type": "text/xml; charset=utf-8",
        "SOAPAction": f'"{action}"'
    }
    req = urllib.request.Request(URL, data=envelope.encode("utf-8"), headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            return resp.read().decode("utf-8")
    except urllib.error.HTTPError as e:
        print("HTTP Error:", e.code, e.read().decode("utf-8"))
        raise

def test():
    print("1. Creando sesion para Monster...")
    body_login = """
        <ws:crearSesion>
            <ws:usuario>MONSTER</ws:usuario>
            <ws:contrasena>MONSTER</ws:contrasena>
        </ws:crearSesion>
    """
    res = soap_request("http://ws.monster.edu.ec/WSEureka/crearSesion", body_login)
    print("Respuesta crearSesion:", res)
    root = ET.fromstring(res)
    token = None
    for elem in root.iter():
        if elem.tag.endswith("token") and elem.text:
            token = elem.text.strip()
            break
    print("Token obtenido:", token)
    if not token:
        raise Exception("No se pudo obtener el token")

    print("\n2. Consultando cuentas...")
    body_cuentas = f"""
        <ws:traerCuentas>
            <ws:token>{token}</ws:token>
        </ws:traerCuentas>
    """
    res = soap_request("http://ws.monster.edu.ec/WSEureka/traerCuentas", body_cuentas)
    print("Cuentas XML:", res)

    print("\n3. Ejecutando Retiro (regRetiro) de 100.00 en 00100001...")
    body_retiro = f"""
        <ws:regRetiro>
            <ws:token>{token}</ws:token>
            <ws:cuenta>00100001</ws:cuenta>
            <ws:importe>100.00</ws:importe>
        </ws:regRetiro>
    """
    res = soap_request("http://ws.monster.edu.ec/WSEureka/regRetiro", body_retiro)
    print("Respuesta regRetiro:", res)
    if "resultado>1<" in res:
        print("\n>>> RETIRO EXITOSO (resultado = 1) <<<")
    else:
        print("\n>>> ERROR EN RETIRO <<<")
        sys.exit(1)

if __name__ == "__main__":
    test()
