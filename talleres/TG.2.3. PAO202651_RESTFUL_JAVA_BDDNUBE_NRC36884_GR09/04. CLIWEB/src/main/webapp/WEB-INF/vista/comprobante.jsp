<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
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

        <section class="card receipt-card" aria-labelledby="tituloComprobante">
            <header class="receipt-header">
                <span class="icon-tile" aria-hidden="true"><svg class="icon"><use href="${icons}#historial" /></svg></span>
                <h1 id="tituloComprobante">Comprobante de pago QR</h1>
                <span class="badge ${pago.estado eq 'CONFIRMADO' ? 'badge-ok' : 'badge-warn'}">
                    <c:out value="${pago.estado}" />
                </span>
                <p class="receipt-amount"><c:out value="${pago.importeTexto}" /> <c:out value="${pago.moneda}" /></p>
            </header>

            <dl class="details-list">
                <div><dt>Institución</dt><dd>EurekaBank</dd></div>
                <div><dt>Referencia</dt><dd><code><c:out value="${pago.referencia}" /></code></dd></div>
                <div><dt>Cuenta de origen</dt><dd><c:out value="${pago.numeroCuenta}" /></dd></div>
                <div><dt>Establecimiento</dt><dd><c:out value="${pago.comercio.nombre}" /></dd></div>
                <div><dt>Fecha</dt><dd><c:out value="${pago.fechaTexto}" /></dd></div>
            </dl>

            <div class="form-actions">
                <button type="button" data-print hidden><svg class="icon" aria-hidden="true"><use href="${icons}#imprimir" /></svg> Imprimir</button>
                <a class="btn btn-secondary" href="${base}/pagos/historial">Ir al historial</a>
                <a class="btn btn-secondary" href="${base}/pago-qr">Nuevo pago QR</a>
            </div>
        </section>
    </main>
</div>
</body>
</html>
