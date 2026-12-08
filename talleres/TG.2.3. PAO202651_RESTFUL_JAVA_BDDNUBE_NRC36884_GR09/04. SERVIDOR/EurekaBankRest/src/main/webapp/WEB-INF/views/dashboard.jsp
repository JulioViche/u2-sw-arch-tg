<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Inicio · EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="/WEB-INF/views/fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading">
            <h1>Hola, <c:out value="${cliente.nombre}" /></h1>
            <p>Consulta tus saldos y accede a tus operaciones.</p>
        </header>

        <section class="dashboard-hero" aria-labelledby="tituloQr">
            <div class="hero-copy">
                <span class="icon-tile hero-icon" aria-hidden="true"><svg class="icon"><use href="${icons}#qr" /></svg></span>
                <h2 id="tituloQr">Paga con QR</h2>
                <p>Escanea el código del comercio o ingrésalo manualmente.</p>
                <a class="btn hero-button" href="${base}/pago-qr">Iniciar pago QR <svg class="icon" aria-hidden="true"><use href="${icons}#flecha" /></svg></a>
            </div>
        </section>

        <div class="dashboard-layout">
            <section aria-labelledby="tituloCuentas">
                <header class="section-heading">
                    <div class="section-heading-title">
                        <h2 id="tituloCuentas">Mis cuentas</h2>
                        <%@ include file="/WEB-INF/views/fragments/balance-toggle.jspf" %>
                    </div>
                    <a class="text-link" href="${base}/cuentas">Ver todas <svg class="icon" aria-hidden="true"><use href="${icons}#flecha" /></svg></a>
                </header>
                <c:set var="accountCarousel" value="${true}" />
                <%@ include file="/WEB-INF/views/fragments/account-cards.jspf" %>
            </section>

            <section aria-labelledby="tituloAccesos">
                <header class="section-heading"><h2 id="tituloAccesos">Accesos rápidos</h2></header>
                <div class="quick-links">
                    <a href="${base}/movimientos">
                        <span class="icon-tile" aria-hidden="true"><svg class="icon"><use href="${icons}#movimientos" /></svg></span>
                        <span><strong>Movimientos</strong><small>Deposita, retira o transfiere</small></span>
                        <svg class="icon quick-arrow" aria-hidden="true"><use href="${icons}#diagonal" /></svg>
                    </a>
                    <a href="${base}/conversion">
                        <span class="icon-tile" aria-hidden="true"><svg class="icon"><use href="${icons}#conversion" /></svg></span>
                        <span><strong>Convertir moneda</strong><small>Consulta el tipo de cambio</small></span>
                        <svg class="icon quick-arrow" aria-hidden="true"><use href="${icons}#diagonal" /></svg>
                    </a>
                    <a href="${base}/pagos/historial">
                        <span class="icon-tile" aria-hidden="true"><svg class="icon"><use href="${icons}#historial" /></svg></span>
                        <span><strong>Historial de pagos</strong><small>Revisa tus comprobantes QR</small></span>
                        <svg class="icon quick-arrow" aria-hidden="true"><use href="${icons}#diagonal" /></svg>
                    </a>
                </div>
            </section>
        </div>
    </main>
</div>
</body>
</html>
