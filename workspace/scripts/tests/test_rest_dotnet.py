import urllib.request
import json
import sys

URL = "http://localhost:5081/api/eureka"

def test():
    print("1. Login en TG.1.4 REST .NET...")
    login_data = json.dumps({"usuario": "MONSTER", "contrasena": "MONSTER"}).encode("utf-8")
    req = urllib.request.Request(f"{URL}/login", data=login_data, headers={"Content-Type": "application/json"})
    with urllib.request.urlopen(req, timeout=10) as resp:
        res = json.loads(resp.read().decode("utf-8"))
    print("Respuesta login:", res)
    token = res.get("token")
    if not token or not res.get("autenticado"):
        raise Exception("Login falló")
    
    print("\n2. Consultar cuentas...")
    req = urllib.request.Request(f"{URL}/cuentas", headers={"Authorization": f"Bearer {token}"})
    with urllib.request.urlopen(req, timeout=10) as resp:
        cuentas = json.loads(resp.read().decode("utf-8"))
    print("Cuentas:", cuentas)

    print("\n3. Ejecutar Retiro de 50.00 de 00100001...")
    retiro_data = json.dumps({"cuenta": "00100001", "importe": 50.00}).encode("utf-8")
    req = urllib.request.Request(f"{URL}/retiros", data=retiro_data, headers={
        "Content-Type": "application/json",
        "Authorization": f"Bearer {token}"
    })
    with urllib.request.urlopen(req, timeout=10) as resp:
        res_retiro = json.loads(resp.read().decode("utf-8"))
    print("Respuesta retiro:", res_retiro)
    if res_retiro.get("registrado") is True:
        print("\n>>> RETIRO REST .NET EXITOSO <<<")
    else:
        print("\n>>> ERROR EN RETIRO REST .NET <<<")
        sys.exit(1)

if __name__ == "__main__":
    test()

