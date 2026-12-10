"""Genera la especificación JSON de los diagramas Mashup (casos de uso, actividad y secuencia) de un taller.

Uso: python spec_mashup.py <TG.2.1|TG.2.2|TG.2.3|TG.2.4> <plan.txt>
El plan (líneas separadas por |) lo lee generar_diagramas_mashup.vbs.
Los casos y actividades son comunes; los participantes y operaciones de secuencia dependen del stack.
"""
import sys

# (clave, código, nombre, actor, pasos de actividad, resultado correcto)
CASOS = [
    ("Conversion", "CU11", "Convertir moneda", "Usuario bancario",
     ["Ingresar moneda origen, destino y monto", "Validar monedas y monto positivo",
      "Solicitar conversión al servicio", "Consultar tasa vigente en Frankfurter API"],
     "Mostrar monto convertido, tasa y fecha"),
    ("PagoQr", "CU12", "Pagar con código QR", "Usuario bancario",
     ["Escanear o elegir el código QR del comercio", "Seleccionar cuenta de origen e importe",
      "Enviar pago con clave de idempotencia", "Validar token QR, titularidad, moneda y saldo",
      "Debitar origen y acreditar comercio en una transacción"],
     "Mostrar comprobante del pago"),
    ("Comprobante", "CU13", "Consultar comprobante e historial QR", "Usuario bancario",
     ["Abrir historial de pagos QR", "Solicitar pagos del titular al servicio",
      "Seleccionar una referencia de pago", "Consultar comprobante del titular"],
     "Mostrar comprobante con comercio, RUC e importe"),
    ("Agencias", "CU14", "Localizar agencias y calcular ruta", "Usuario bancario",
     ["Abrir el localizador de agencias", "Obtener agencias activas del servicio",
      "Obtener ubicación del usuario (Geolocation API)", "Calcular tiempos y rutas con OSRM"],
     "Mostrar mapa, agencia recomendada y ruta"),
    ("Perfil", "CU15", "Consultar perfil", "Usuario bancario",
     ["Abrir Mi perfil", "Solicitar perfil con el token de sesión", "Leer datos del titular y su rol"],
     "Mostrar datos personales, rol y cuentas activas"),
    ("AdminQr", "CU16", "Administrar comercios y códigos QR", "Administrador",
     ["Abrir administración de comercios", "Ingresar datos del comercio y cuenta receptora",
      "Verificar rol ADMIN en el servidor", "Registrar comercio o emitir un nuevo código QR"],
     "Mostrar comercios y códigos QR vigentes"),
    ("Clientes", "CU17", "Administrar clientes", "Administrador",
     ["Abrir gestión de clientes", "Buscar o ingresar datos del nuevo cliente",
      "Verificar rol ADMIN y datos únicos (DNI, usuario)",
      "Registrar cliente, primera cuenta y credencial PBKDF2"],
     "Mostrar cliente registrado y su detalle"),
]

STACKS = {
    "TG.2.1": dict(cliente="Cliente SOAP", proto="SOAP / HTTP / XML", endpoint="WSEureka JAX-WS",
                   endpoint_admin="WSEureka JAX-WS", servicio="EurekaService", servicio_admin="EurekaService",
                   repo="EurekaBankDao", repo_jpa="RepositorioJpa Hibernate",
                   ops=dict(Conversion="convertirMoneda(origen, destino, monto)",
                            PagoQr="pagarConQr(token, cuenta, tokenQr, importe, clave)",
                            Comprobante="obtenerComprobanteQr(token, referencia)",
                            Agencias="listarAgencias(token)", Perfil="obtenerPerfil(token)",
                            AdminQr="registrarEstablecimiento / emitirCodigoQr",
                            Clientes="registrarCliente(token, datos)")),
    "TG.2.2": dict(cliente="Cliente SOAP", proto="SOAP / HTTP / XML", endpoint="ControladorEurekaSoap CoreWCF",
                   endpoint_admin="ControladorEurekaSoap CoreWCF", servicio="EurekaBankService",
                   servicio_admin="AdministracionService", repo="EurekaBankRepository", repo_jpa="EurekaBankRepository",
                   ops=dict(Conversion="ConvertirMoneda(origen, destino, monto)",
                            PagoQr="PagarConQr(token, cuenta, tokenQr, importe, clave)",
                            Comprobante="ObtenerComprobanteQr(token, referencia)",
                            Agencias="ListarAgencias(token)", Perfil="ObtenerPerfil(token)",
                            AdminQr="RegistrarEstablecimiento / EmitirCodigoQr",
                            Clientes="RegistrarCliente(token, datos)")),
    "TG.2.3": dict(cliente="Cliente REST", proto="REST / HTTP / JSON", endpoint="ControladorEureka Jakarta REST",
                   endpoint_admin="ControladorEureka Jakarta REST", servicio="EurekaBankService",
                   servicio_admin="EurekaBankService", repo="EurekaBankDao", repo_jpa="RepositorioJpa Hibernate",
                   ops=dict(Conversion="GET /api/eureka/conversion", PagoQr="POST /api/eureka/qr/pagar",
                            Comprobante="GET /api/eureka/qr/pagos/{referencia}", Agencias="GET /api/eureka/agencias",
                            Perfil="GET /api/eureka/perfil", AdminQr="POST /api/eureka/qr/establecimientos y qr/emitir",
                            Clientes="POST /api/eureka/admin/clientes")),
    "TG.2.4": dict(cliente="Cliente REST", proto="REST / HTTP / JSON", endpoint="EurekaController ASP.NET Core",
                   endpoint_admin="AdministracionController ASP.NET Core", servicio="EurekaBankService",
                   servicio_admin="AdministracionService", repo="SqlEurekaBankRepository",
                   repo_jpa="SqlEurekaBankRepository",
                   ops=dict(Conversion="GET /api/eureka/conversion", PagoQr="POST /api/eureka/qr/pagar",
                            Comprobante="GET /api/eureka/qr/pagos/{referencia}", Agencias="GET /api/eureka/agencias",
                            Perfil="GET /api/eureka/perfil", AdminQr="POST /api/eureka/qr/establecimientos y qr/emitir",
                            Clientes="POST /api/eureka/admin/clientes")),
}

TAREA_REPO = {
    "PagoQr": ("Bloquear cuentas, validar QR e idempotencia y registrar pago en una transacción", "repo"),
    "Comprobante": ("Consultar comprobante del titular", "repo_jpa"),
    "Agencias": ("Consultar agencias activas", "repo"),
    "Perfil": ("Consultar cliente, rol y cuentas", "repo_jpa"),
    "AdminQr": ("Exigir rol ADMIN; registrar comercio o emitir código QR", "repo_jpa"),
    "Clientes": ("Exigir rol ADMIN; registrar cliente, cuenta y credencial", "repo_jpa"),
}


def secuencia(stack, clave):
    s = STACKS[stack]
    admin = clave in ("AdminQr", "Clientes")
    ep = s["endpoint_admin"] if admin else s["endpoint"]
    sv = s["servicio_admin"] if admin else s["servicio"]
    actor = "Administrador" if admin else "Usuario bancario"
    op = s["ops"][clave]
    m = [(actor, "Vista MVC", "Capturar datos", "C"),
         ("Vista MVC", "Controlador de sesión", "Validar entrada y sesión", "C"),
         ("Controlador de sesión", s["cliente"], op, "C"),
         (s["cliente"], ep, f"{s['proto']}: {op}", "C"),
         (ep, sv, "Delegar regla de negocio", "C")]
    if clave == "Conversion":
        m += [(sv, "Frankfurter API", "GET /v2/rate/{origen}/{destino} (FrankfurterClient)", "C"),
              ("Frankfurter API", sv, "Tasa y fecha de referencia", "R")]
    else:
        tarea, repo_key = TAREA_REPO[clave]
        repo = s[repo_key]
        m += [(sv, repo, tarea, "C"),
              (repo, "Persistencia bancaria existente", "Leer o confirmar cambios", "C"),
              ("Persistencia bancaria existente", repo, "Resultado de persistencia", "R"),
              (repo, sv, "Resultado o error", "R")]
    m += [(sv, ep, "Respuesta de operación", "R"),
          (ep, s["cliente"], f"Respuesta {s['proto']}", "R"),
          # Cadena continua: PowerDesigner ubica cada mensaje tras el último que toca sus líneas de vida.
          (s["cliente"], "Controlador de sesión", "Resultado de la operación", "R"),
          ("Controlador de sesión", "Vista MVC", "Actualizar vista", "C")]
    if clave == "Agencias":
        m += [("Vista MVC", "OSRM y OpenStreetMap", "Calcular tiempos y rutas (OSRM Table / Route)", "C"),
              ("OSRM y OpenStreetMap", "Vista MVC", "Distancias, duraciones y geometrías", "R")]
    m.append(("Vista MVC", actor, "Presentar resultado", "R"))
    participantes = []
    for a, b, _, _ in m:
        for p in (a, b):
            if p not in participantes:
                participantes.append(p)
    actores = [p for p in participantes if p in ("Usuario bancario", "Administrador")]
    return dict(nombre=f"DS_{clave}", actores=actores,
                objetos=[p for p in participantes if p not in actores],
                mensajes=[dict(origen=a, destino=b, nombre=n, flujo=f) for a, b, n, f in m])


def construir(stack):
    casos = [dict(clave=k, codigo=c, nombre=n, actor=a) for k, c, n, a, _, _ in CASOS]
    actividades = [dict(nombre=f"DA_{k}", pasos=p, ok=ok) for k, _, _, _, p, ok in CASOS]
    return dict(casos=casos, actividades=actividades, secuencias=[secuencia(stack, c[0]) for c in CASOS])


if __name__ == "__main__":
    spec = construir(sys.argv[1])
    assert len(spec["secuencias"]) == 7 and all(s["mensajes"][-1]["flujo"] == "R" for s in spec["secuencias"])
    lineas = [f"CU|{c['clave']}|{c['codigo']}|{c['nombre']}|{c['actor']}" for c in spec["casos"]]
    lineas += [f"DA|{a['nombre']}|{a['ok']}|{';'.join(a['pasos'])}" for a in spec["actividades"]]
    for s in spec["secuencias"]:
        lineas.append(f"DS|{s['nombre']}|{';'.join(s['actores'])}|{';'.join(s['objetos'])}")
        lineas += [f"M|{m['origen']}|{m['destino']}|{m['nombre']}|{m['flujo']}" for m in s["mensajes"]]
    assert not any(l.count("|") > 4 for l in lineas)
    with open(sys.argv[2], "w", encoding="utf-8") as f:
        f.write("\n".join(lineas) + "\n")
