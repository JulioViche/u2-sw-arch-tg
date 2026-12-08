<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Mis cuentas · EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading page-heading-actions">
            <div>
                <h1>Mis cuentas</h1>
                <p>Consulta tus saldos y accede a los movimientos de cada cuenta.</p>
            </div>
            <%@ include file="fragments/balance-toggle.jspf" %>
        </header>

        <section class="card" aria-labelledby="tituloResumenCuentas">
            <h2 id="tituloResumenCuentas">Resumen de cuentas</h2>
            <p class="muted">Desde cada tarjeta puedes consultar el historial y registrar depósitos, retiros o transferencias.</p>
            <a class="btn" href="${base}/movimientos">Ir a movimientos <svg class="icon" aria-hidden="true"><use href="${icons}#flecha" /></svg></a>
        </section>

        <%@ include file="fragments/account-cards.jspf" %>
    </main>
</div>
</body>
</html>
