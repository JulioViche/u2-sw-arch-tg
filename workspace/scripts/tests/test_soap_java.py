import urllib.request
import xml.etree.ElementTree as ET
import sys

URL = "http://localhost:8080/eurekabank-soap-java-servidor/WSEureka"

def soap_request(body_content):
    envelope = f"""<?xml version="1.0" encoding="utf-8"?>
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/" xmlns:ws="http://ws.monster.edu.ec/">
    <soap:Header/>
    <soap:Body>
        {body_content}
    </soap:Body>
</soap:Envelope>"""
    headers = {
        "Content-Type": "text/xml; charset=utf-8"
    }
    req = urllib.request.Request(URL, data=envelope.encode("utf-8"), headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            return resp.read().decode("utf-8")
    except urllib.error.HTTPError as e:
        print("HTTP Error:", e.code, e.read().decode("utf-8"))
        raise

def test():
    print("1. Creando sesion para Monster en SOAP Java...")
    body_login = """
        <ws:crearSesion>
            <usuario>MONSTER</usuario>
            <contrasena>MONSTER</contrasena>
        </ws:crearSesion>
    """
    res = soap_request(body_login)
    print("Respuesta crearSesion:", res)
    root = ET.fromstring(res)
    token = None
    for elem in root.iter():
        if elem.tag.endswith("token") and elem.text:
            token = elem.text.strip()
            break
    print("Token obtenido:", token)
    if not token:
        raise Exception("No se pudo obtener el token en SOAP Java")

    print("\n2. Consultando cuentas...")
    body_cuentas = f"""
        <ws:traerCuentas>
            <token>{token}</token>
        </ws:traerCuentas>
    """
    res = soap_request(body_cuentas)
    print("Cuentas XML:", res)

    print("\n3. Ejecutando Retiro (regRetiro) de 100.00 en 00100001...")
    body_retiro = f"""
        <ws:regRetiro>
            <token>{token}</token>
            <cuenta>00100001</cuenta>
            <importe>100.00</importe>
        </ws:regRetiro>
    """
    res = soap_request(body_retiro)
    print("Respuesta regRetiro:", res)
    if "resultado>1<" in res:
        print("\n>>> RETIRO SOAP JAVA EXITOSO (resultado = 1) <<<")
    else:
        print("\n>>> ERROR EN RETIRO SOAP JAVA <<<")
        sys.exit(1)

if __name__ == "__main__":
    test()
