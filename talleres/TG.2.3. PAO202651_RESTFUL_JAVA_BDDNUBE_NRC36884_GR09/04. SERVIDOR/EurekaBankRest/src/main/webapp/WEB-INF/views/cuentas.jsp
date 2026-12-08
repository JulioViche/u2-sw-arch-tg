<%@ page contentType="text/html;charset=UTF-8" %>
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
    <%@ include file="/WEB-INF/views/fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading page-heading-actions">
            <div>
                <h1>Mis cuentas</h1>
                <p>Gestiona tus cuentas y consulta tus saldos y movimientos.</p>
            </div>
            <%@ include file="/WEB-INF/views/fragments/balance-toggle.jspf" %>
        </header>

        <c:choose>
            <c:when test="${param.resultado eq 'registrada'}">
                <div class="alert alert-success" role="status">Cuenta registrada. Puedes activarla desde su tarjeta.</div>
            </c:when>
            <c:when test="${param.resultado eq 'activada'}">
                <div class="alert alert-success" role="status">Cuenta activada.</div>
            </c:when>
            <c:when test="${param.resultado eq 'cerrada'}">
                <div class="alert alert-success" role="status">Cuenta eliminada de tu lista.</div>
            </c:when>
            <c:when test="${param.resultado eq 'error'}">
                <div class="alert alert-error" role="alert">
                    <c:out value="${param.mensaje}" default="No se pudo completar la operación. Inténtalo nuevamente." />
                </div>
            </c:when>
        </c:choose>

        <section class="card" aria-labelledby="tituloRegistroCuenta">
            <h2 id="tituloRegistroCuenta">Registrar una cuenta</h2>
            <c:choose>
            <c:when test="${fn:length(cuentas) ge limiteCuentas}">
                <p class="muted">Ya tienes el máximo de ${limiteCuentas} cuentas bancarias.</p>
            </c:when>
            <c:otherwise>
            <form method="post" action="${base}/cuentas" class="selector-form">
                <input type="hidden" name="accion" value="registrar">
                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                <input type="hidden" name="claveRegistroCuenta" value="${claveRegistroCuenta}">
                <div>
                    <label for="tipoCuenta">Tipo de cuenta</label>
                    <select id="tipoCuenta" name="tipo" required>
                        <option value="AHORROS">Ahorros</option>
                        <option value="CORRIENTE">Corriente</option>
                    </select>
                </div>
                <button type="submit">Registrar cuenta</button>
            </form>
            </c:otherwise>
            </c:choose>
        </section>

        <%@ include file="/WEB-INF/views/fragments/account-cards.jspf" %>
    </main>
</div>
</body>
</html>
