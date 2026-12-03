import urllib.request
import urllib.parse
import http.cookiejar
import re

def test_login(name, url, username, password, expected_path):
    cj = http.cookiejar.CookieJar()
    opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(cj))
    resp = opener.open(url, timeout=5).read().decode("utf-8")
    m = re.search(r'name="_csrf"\s+value="([^"]+)"', resp)
    data = {"usuario": username, "contrasena": password}
    if m:
        data["_csrf"] = m.group(1)
    post_resp = opener.open(url, data=urllib.parse.urlencode(data).encode("utf-8"), timeout=5)
    final_url = post_resp.geturl()
    content = post_resp.read().decode("utf-8")
    ok = expected_path in final_url
    print(f"[{name}] {username} / {password} -> {final_url} (OK: {ok})")
    if not ok:
        print("  Respuesta:", content[:300])
    return ok

print("=== VERIFICACIÓN CREDENCIALES MONSTER / MONSTER09 ===")
test_login("TG.1.1 SOAP", "http://localhost:8080/ClienteWebEurekaBank/login", "MONSTER", "MONSTER09", "/menu")
test_login("TG.1.1 SOAP", "http://localhost:8080/ClienteWebEurekaBank/login", "MONSTER", "MONSTER", "/menu")
test_login("TG.1.3 REST", "http://localhost:8080/eurekabank-web-java-gr09/login", "MONSTER", "MONSTER09", "/inicio")
test_login("TG.1.3 REST", "http://localhost:8080/eurekabank-web-java-gr09/login", "MONSTER", "MONSTER", "/inicio")
