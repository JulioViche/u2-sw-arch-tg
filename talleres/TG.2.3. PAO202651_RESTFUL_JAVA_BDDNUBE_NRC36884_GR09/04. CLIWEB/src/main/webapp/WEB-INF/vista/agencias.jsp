<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Agencias y rutas · EurekaBank</title>
    <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/mapa.css">
</head>
<body class="agencias-page">
<div class="app-shell">
    <%@ include file="fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading">
            <h1>Agencias y rutas</h1>
            <p>Encuentra una agencia de EurekaBank y planifica cómo llegar.</p>
        </header>

        <c:if test="${not empty mensaje}">
            <div class="alert ${error ? 'alert-error' : 'alert-success'}" role="${error ? 'alert' : 'status'}"><c:out value="${mensaje}" /></div>
        </c:if>

        <div class="map-layout">
            <section class="map-card map-controls" aria-labelledby="tituloOrigen">
                <h3 id="tituloOrigen">Punto de partida</h3>
                <div class="location-actions">
                    <button type="button" id="btnUbicacion" class="map-secondary">Usar mi ubicación</button>
                    <button type="button" id="btnUbicacionMapa" class="map-secondary">Marcar en el mapa</button>
                </div>
                <p id="estadoUbicacion" class="map-status" role="status">Elige desde dónde quieres salir.</p>

                <details class="manual-coords">
                    <summary>Ingresar coordenadas</summary>
                    <div class="coordinate-fields">
                        <div>
                            <label for="latManual">Latitud</label>
                            <input type="number" id="latManual" step="any" min="-90" max="90" placeholder="-0.180653">
                        </div>
                        <div>
                            <label for="lngManual">Longitud</label>
                            <input type="number" id="lngManual" step="any" min="-180" max="180" placeholder="-78.467834">
                        </div>
                    </div>
                    <button type="button" id="btnAplicarManual" class="map-secondary">Aplicar coordenadas</button>
                </details>

                <div class="map-destination">
                    <h3>Destino</h3>
                    <label for="agencia">Agencia</label>
                    <select id="agencia" required>
                        <option value="">Elige una agencia</option>
                    </select>
                    <button type="button" id="btnRecomendar" class="map-secondary">Recomendar la agencia más conveniente</button>
                    <div id="recomendacion" class="agencia-box" aria-live="polite"></div>
                    <div id="datosAgencia" class="agencia-box" aria-live="polite"></div>

                    <label for="criterio">Criterio (rutas y recomendación)</label>
                    <select id="criterio">
                        <option value="tiempo">Ruta más rápida</option>
                        <option value="distancia">Ruta más corta</option>
                        <option value="equilibrada">Ruta equilibrada</option>
                    </select>
                    <button type="button" id="btnRutas">Calcular rutas</button>
                </div>
            </section>

            <div class="map-content">
                <section class="map-card map-preview" aria-labelledby="tituloMapa">
                    <h3 id="tituloMapa">Mapa de agencias</h3>
                    <div id="map"></div>
                </section>
                <section class="map-card map-results" aria-labelledby="tituloRutas">
                    <h3 id="tituloRutas">Rutas disponibles</h3>
                    <p id="estadoRutas" class="map-status" role="status">Las rutas aparecerán aquí al calcular el recorrido.</p>
                    <div id="resultadosRutas"></div>
                </section>
            </div>
        </div>
    </main>
</div>

<script id="datos-agencias" type="application/json"><c:out value="${empty agenciasJson ? '[]' : agenciasJson}" escapeXml="false"/></script>
<script>
window.EUREKA_BASE_URL = "${pageContext.request.contextPath}";
</script>
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<script src="${pageContext.request.contextPath}/js/mapa.js"></script>
</body>
</html>
