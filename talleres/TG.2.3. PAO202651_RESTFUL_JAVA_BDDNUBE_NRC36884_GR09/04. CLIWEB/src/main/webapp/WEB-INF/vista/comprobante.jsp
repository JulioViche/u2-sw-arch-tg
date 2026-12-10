<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Comprobante de pago QR · EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <c:if test="${not empty param.pagado and empty error}">
            <div class="alert alert-success" role="status">Pago QR registrado correctamente.</div>
        </c:if>
        <c:choose>
        <c:when test="${not empty error}">
            <div class="alert alert-error" role="alert"><c:out value="${error}" /></div>
            <a class="btn btn-secondary" href="${base}/pagos-qr#historial">Ir al historial</a>
        </c:when>
        <c:otherwise>
        <section class="card receipt-card" aria-labelledby="tituloComprobante">
            <header class="receipt-header">
                <span class="icon-tile" aria-hidden="true"><svg class="icon"><use href="${icons}#historial" /></svg></span>
                <h1 id="tituloComprobante">Comprobante de pago QR</h1>
                <span class="badge ${pago.path('estado').asText() eq 'PAGADO' ? 'badge-ok' : 'badge-warn'}">
                    <c:out value="${pago.path('estado').asText()}" />
                </span>
                <p class="receipt-amount"><c:out value="${pago.path('importe').asText()}" /> <c:out value="${pago.path('moneda').asText()}" /></p>
            </header>

            <dl class="details-list">
                <div><dt>Institución</dt><dd>EurekaBank</dd></div>
                <div><dt>Referencia</dt><dd><code><c:out value="${pago.path('referencia').asText()}" /></code></dd></div>
                <div><dt>Fecha</dt><dd><c:out value="${pago.path('fecha').asText()}" /></dd></div>
                <div><dt>Establecimiento</dt><dd><c:out value="${pago.path('establecimiento').asText()}" /></dd></div>
                <div><dt>RUC</dt><dd><c:out value="${pago.path('ruc').asText()}" /></dd></div>
                <div><dt>Cuenta de origen</dt><dd><c:out value="${pago.path('cuentaOrigen').asText()}" /></dd></div>
            </dl>

            <div class="form-actions">
                <button type="button" data-print hidden><svg class="icon" aria-hidden="true"><use href="${icons}#imprimir" /></svg> Imprimir</button>
                <a class="btn btn-secondary" href="${base}/pagos-qr#historial">Ir al historial</a>
                <a class="btn btn-secondary" href="${base}/pagos-qr">Nuevo pago QR</a>
            </div>
        </section>
        </c:otherwise>
        </c:choose>
    </main>
</div>
</body>
</html>
