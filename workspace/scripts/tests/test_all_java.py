import urllib.request
import urllib.parse
import http.cookiejar
import json
import re
import sys

def banner(title):
    print("\n" + "=" * 60)
    print(f" {title}")
    print("=" * 60)

passed = 0
failed = 0

def assert_true(condition, msg):
    global passed, failed
    if condition:
        print(f"  [PASS] {msg}")
        passed += 1
    else:
        print(f"  [FAIL] {msg}")
        failed += 1

# ==============================================================
# 1. TG.1.1 SOAP JAVA SERVIDOR
# ==============================================================
banner("1. VERIFICANDO TG.1.1 SOAP JAVA SERVIDOR (Port 8080)")

soap_endpoint = "http://localhost:8080/eurekabank-soap-java-servidor/WSEureka"

try:
    with urllib.request.urlopen(f"{soap_endpoint}?wsdl", timeout=5) as r:
        assert_true(r.status == 200, "WSDL accesible en /eurekabank-soap-java-servidor/WSEureka?wsdl")
except Exception as e:
    assert_true(False, f"Acceso a WSDL falló: {e}")

def soap_crear_sesion(user, pwd):
    body = f"""<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
  <soap:Body>
    <ns:crearSesion xmlns:ns="http://ws.monster.edu.ec/">
      <usuario>{user}</usuario>
      <contrasena>{pwd}</contrasena>
    </ns:crearSesion>
  </soap:Body>
</soap:Envelope>"""
    req = urllib.request.Request(soap_endpoint, data=body.encode("utf-8"), headers={"Content-Type": "text/xml; charset=utf-8"})
    with urllib.request.urlopen(req, timeout=5) as r:
        content = r.read().decode("utf-8")
        m = re.search(r'<token>([^<]+)</token>', content)
        return m.group(1) if m else None

def soap_traer_cuentas(token):
    body = f"""<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
  <soap:Body>
    <ns:traerCuentas xmlns:ns="http://ws.monster.edu.ec/">
      <token>{token}</token>
    </ns:traerCuentas>
  </soap:Body>
</soap:Envelope>"""
    req = urllib.request.Request(soap_endpoint, data=body.encode("utf-8"), headers={"Content-Type": "text/xml; charset=utf-8"})
    with urllib.request.urlopen(req, timeout=5) as r:
        return re.findall(r'<numero>([^<]+)</numero>', r.read().decode("utf-8"))

for cred_pwd in ["MONSTER", "MONSTER9", "MONSTER09"]:
    try:
        t = soap_crear_sesion("MONSTER", cred_pwd)
        assert_true(t is not None, f"SOAP crearSesion con password '{cred_pwd}' generó token")
        if t:
            cuentas = soap_traer_cuentas(t)
            assert_true("00100001" in cuentas and "00100002" in cuentas, f"SOAP traerCuentas recuperó cuentas asignadas {cuentas}")
    except Exception as e:
        assert_true(False, f"SOAP crearSesion con '{cred_pwd}' falló: {e}")

# ==============================================================
# 2. TG.1.1 SOAP JAVA CLIENTE WEB
# ==============================================================
banner("2. VERIFICANDO TG.1.1 SOAP CLIENTE WEB (/04.%20CLIWEB)")

web_soap_url = "http://localhost:8080/04.%20CLIWEB"

for cred_pwd in ["MONSTER", "MONSTER09"]:
    cj = http.cookiejar.CookieJar()
    opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(cj))
    try:
        login_page = opener.open(f"{web_soap_url}/login", timeout=5).read().decode("utf-8")
        csrf_m = re.search(r'name="_csrf"\s+value="([^"]+)"', login_page)
        csrf = csrf_m.group(1) if csrf_m else ""
        
        post_data = urllib.parse.urlencode({"_csrf": csrf, "usuario": "MONSTER", "contrasena": cred_pwd}).encode("utf-8")
        post_resp = opener.open(f"{web_soap_url}/login", data=post_data, timeout=5)
        assert_true("/menu" in post_resp.geturl(), f"CLIWEB SOAP login con '{cred_pwd}' redirigió a /menu")
        
        dep_page = opener.open(f"{web_soap_url}/depositos", timeout=5).read().decode("utf-8")
        cuentas_dep = set(re.findall(r'0010000[12]', dep_page))
        assert_true("00100001" in cuentas_dep and "00100002" in cuentas_dep, f"CLIWEB SOAP página /depositos muestra cuentas {cuentas_dep}")
    except Exception as e:
        assert_true(False, f"CLIWEB SOAP login con '{cred_pwd}' falló: {e}")

# ==============================================================
# 3. TG.1.3 RESTFUL JAVA SERVIDOR
# ==============================================================
banner("3. VERIFICANDO TG.1.3 RESTFUL JAVA SERVIDOR (Port 8080)")

rest_endpoint = "http://localhost:8080/eurekabank-rest-java-servidor/api/eureka"

for cred_pwd in ["MONSTER", "MONSTER9", "MONSTER09"]:
    try:
        login_payload = json.dumps({"usuario": "MONSTER", "contrasena": cred_pwd}).encode("utf-8")
        req = urllib.request.Request(f"{rest_endpoint}/login", data=login_payload, headers={"Content-Type": "application/json"})
        with urllib.request.urlopen(req, timeout=5) as r:
            res = json.loads(r.read().decode("utf-8"))
            t = res.get("token")
            assert_true(res.get("autenticado") and t, f"REST /login con password '{cred_pwd}' generó token")
            
            if t:
                req_cuentas = urllib.request.Request(f"{rest_endpoint}/cuentas", headers={"Authorization": f"Bearer {t}"})
                with urllib.request.urlopen(req_cuentas, timeout=5) as r_cuentas:
                    cuentas_data = json.loads(r_cuentas.read().decode("utf-8"))
                    nums = [c.get("numero") for c in cuentas_data]
                    assert_true("00100001" in nums and "00100002" in nums, f"REST /cuentas recuperó cuentas asignadas {nums}")
    except Exception as e:
        assert_true(False, f"REST /login con '{cred_pwd}' falló: {e}")

# ==============================================================
# 4. TG.1.3 RESTFUL JAVA CLIENTE WEB
# ==============================================================
banner("4. VERIFICANDO TG.1.3 RESTFUL CLIENTE WEB (/eurekabank-web-java-gr09)")

web_rest_url = "http://localhost:8080/eurekabank-web-java-gr09"

for cred_pwd in ["MONSTER", "MONSTER09"]:
    cj = http.cookiejar.CookieJar()
    opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(cj))
    try:
        post_data = urllib.parse.urlencode({"usuario": "MONSTER", "contrasena": cred_pwd}).encode("utf-8")
        post_resp = opener.open(f"{web_rest_url}/login", data=post_data, timeout=5)
        assert_true("/inicio" in post_resp.geturl(), f"CLIWEB REST login con '{cred_pwd}' redirigió a /inicio")
        
        inicio_content = post_resp.read().decode("utf-8")
        cuentas_inicio = set(re.findall(r'0010000[12]', inicio_content))
        assert_true("00100001" in cuentas_inicio and "00100002" in cuentas_inicio, f"CLIWEB REST dashboard muestra cuentas {cuentas_inicio}")
    except Exception as e:
        assert_true(False, f"CLIWEB REST login con '{cred_pwd}' falló: {e}")

banner("RESUMEN DE VERIFICACIÓN GLOBAL")
print(f"Total pruebas exitosas: {passed}")
print(f"Total pruebas fallidas: {failed}")
if failed > 0:
    print("\n>>> ALERTA: Hubo fallos en la verificación <<<")
    sys.exit(1)
else:
    print("\n>>> TODOS LOS CLIENTES Y SERVIDORES OPERATIVOS AL 100% <<<")

