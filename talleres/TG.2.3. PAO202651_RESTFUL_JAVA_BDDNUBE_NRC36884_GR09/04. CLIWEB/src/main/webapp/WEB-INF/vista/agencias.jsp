<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Localizador de Agencias | EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/eureka.css">
    <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
    <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
</head>
<body>
<header>
    <h1>EUREKABANK</h1>
    <nav style="display:flex;flex-wrap:wrap;gap:10px;align-items:center;">
        <a href="${pageContext.request.contextPath}/inicio" style="color:white;text-decoration:none;font-weight:600;padding:6px 10px;border-radius:6px;">Cuentas</a>
        <a href="${pageContext.request.contextPath}/conversion" style="color:white;text-decoration:none;font-weight:600;padding:6px 10px;border-radius:6px;">Conversión</a>
        <a href="${pageContext.request.contextPath}/pagos-qr" style="color:white;text-decoration:none;font-weight:600;padding:6px 10px;border-radius:6px;">Pagos QR</a>
        <a href="${pageContext.request.contextPath}/agencias" style="color:white;text-decoration:none;font-weight:700;padding:6px 10px;border-radius:6px;background:rgba(255,255,255,0.16);">Agencias</a>
    </nav>
    <span>Sesión de <strong><c:out value="${usuario}"/></strong></span>
    <form action="${pageContext.request.contextPath}/cerrar-sesion" method="post">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <button type="submit">Cerrar sesión</button>
    </form>
</header>
<main>
    <c:if test="${not empty mensaje}"><p class="status ${error ? 'error' : ''}" role="status"><c:out value="${mensaje}"/></p></c:if>

    <section class="panel" style="margin-top:0;">
        <div class="section-heading">
            <div>
                <p class="eyebrow">MASHUP GEO · LEAFLET + OPENSTREETMAP + OSRM</p>
                <h2>Localizador de agencias y rutas</h2>
            </div>
            <button type="button" id="btn-mi-ubicacion">Usar mi ubicación</button>
        </div>
        <p id="ruta-resumen" class="notice">Selecciona una agencia en el listado o en el mapa para trazar la ruta desde tu ubicación (Quito Centro por defecto si no autorizas GPS).</p>
        <div id="mapa-agencias" style="height:420px;border-radius:12px;border:1px solid var(--line);margin-top:14px;"></div>
    </section>

    <section class="accounts" style="margin-top:22px;">
        <div class="account-list">
            <c:forEach var="a" items="${agencias}">
                <article class="account-card" style="grid-template-columns:1fr;">
                    <div class="account-meta">
                        <span class="account-type"><c:out value="${a.codigo()}"/> · <c:out value="${a.ciudad()}"/></span>
                        <strong><c:out value="${a.nombre()}"/></strong>
                        <small><c:out value="${a.direccion()}"/></small>
                        <small>Horario: <c:out value="${a.horario()}"/></small>
                        <small>Servicios: <c:out value="${a.servicios()}"/></small>
                        <button type="button" class="quiet" style="margin-top:8px;"
                                onclick="trazarRuta(${a.latitud()}, ${a.longitud()}, '${a.nombre()}')">Trazar ruta OSRM</button>
                    </div>
                </article>
            </c:forEach>
        </div>
    </section>
</main>
<script>
const agencias = [
    <c:forEach var="a" items="${agencias}" varStatus="st">
    { codigo: "${a.codigo()}", nombre: "${a.nombre()}", direccion: "${a.direccion()}", lat: ${a.latitud()}, lng: ${a.longitud()} }<c:if test="${!st.last}">,</c:if>
    </c:forEach>
];

let origen = { lat: -0.220164, lng: -78.512327 };
const mapa = L.map('mapa-agencias').setView([origen.lat, origen.lng], 12);
L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    attribution: '&copy; OpenStreetMap contributors'
}).addTo(mapa);

let marcadorOrigen = L.marker([origen.lat, origen.lng]).addTo(mapa).bindPopup('Tu ubicación');
let capaRuta = null;

agencias.forEach(a => {
    L.marker([a.lat, a.lng]).addTo(mapa)
        .bindPopup('<strong>' + a.nombre + '</strong><br>' + a.direccion);
});

document.getElementById('btn-mi-ubicacion').addEventListener('click', () => {
    if (!navigator.geolocation) return;
    navigator.geolocation.getCurrentPosition(pos => {
        origen = { lat: pos.coords.latitude, lng: pos.coords.longitude };
        marcadorOrigen.setLatLng([origen.lat, origen.lng]).openPopup();
        mapa.setView([origen.lat, origen.lng], 13);
        document.getElementById('ruta-resumen').textContent = 'Ubicación actualizada. Selecciona una agencia para calcular la ruta.';
    });
});

async function trazarRuta(destLat, destLng, nombre) {
    const url = 'https://router.project-osrm.org/route/v1/driving/' +
        origen.lng + ',' + origen.lat + ';' + destLng + ',' + destLat + '?overview=full&geometries=geojson';
    try {
        const res = await fetch(url);
        const data = await res.json();
        if (!data.routes || !data.routes.length) return;
        const route = data.routes[0];
        if (capaRuta) mapa.removeLayer(capaRuta);
        capaRuta = L.geoJSON(route.geometry, { style: { color: '#087f7b', weight: 5 } }).addTo(mapa);
        mapa.fitBounds(capaRuta.getBounds(), { padding: [30, 30] });
        const km = (route.distance / 1000).toFixed(2);
        const min = Math.round(route.duration / 60);
        document.getElementById('ruta-resumen').textContent = 'Ruta hacia ' + nombre + ': ' + km + ' km (~' + min + ' min en auto).';
    } catch (e) {
        document.getElementById('ruta-resumen').textContent = 'No se pudo consultar OSRM en este momento.';
    }
}
</script>
</body>
</html>
