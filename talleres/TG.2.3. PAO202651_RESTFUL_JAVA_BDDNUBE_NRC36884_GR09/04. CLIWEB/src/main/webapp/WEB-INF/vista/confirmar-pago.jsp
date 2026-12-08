<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Confirmar pago QR · EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading">
            <h1>Confirmar pago QR</h1>
            <p>Revisa el destinatario y el importe antes de autorizar el débito.</p>
        </header>

        <c:if test="${not empty error}">
            <div class="alert alert-error" role="alert"><c:out value="${error}" /></div>
        </c:if>

        <section class="card">
            <p class="muted">Establecimiento receptor</p>
            <h2><c:out value="${establecimiento.nombre}" /></h2>
            <p><strong>RUC:</strong> <c:out value="${establecimiento.ruc}" /></p>
            <p><strong>Dirección:</strong> <c:out value="${establecimiento.direccion}" /></p>
            <hr>

            <h2>Datos de la operación</h2>
            <c:choose>
                <c:when test="${empty cuentas}">
                    <div class="alert alert-error" role="alert">No dispone de cuentas activas para realizar el pago.</div>
                </c:when>
                <c:otherwise>
                    <form class="stack-form" method="POST" action="${base}/pagos/confirmar">
                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                        <input type="hidden" name="contenido" value="<c:out value='${contenido}'/>">
                        <input type="hidden" name="clave" value="<c:out value='${clave}'/>">

                        <label for="cuenta">Cuenta de origen</label>
                        <select id="cuenta" name="cuenta" required>
                            <c:forEach var="c" items="${cuentas}">
                                <option value="${c.numero}">
                                    <c:out value="${c.numero}" /> - <c:out value="${c.nombreMoneda}" /> - <c:out value="${c.simbolo}" /> <c:out value="${c.saldoFormateado}" />
                                </option>
                            </c:forEach>
                        </select>

                        <label for="importe">Importe del pago (USD)</label>
                        <input type="number" id="importe" name="importe" min="0.01" max="9999999999999.99" step="0.01" inputmode="decimal" required>

                        <div class="form-actions">
                            <button type="submit">Confirmar pago</button>
                            <a class="btn btn-secondary" href="${base}/pago-qr">Cancelar</a>
                        </div>
                    </form>
                </c:otherwise>
            </c:choose>
        </section>
    </main>
</div>
</body>
</html>
