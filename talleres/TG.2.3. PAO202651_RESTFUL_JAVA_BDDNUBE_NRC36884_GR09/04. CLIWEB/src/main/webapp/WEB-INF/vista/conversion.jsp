<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Conversión monetaria · EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading">
            <h1>Conversión monetaria</h1>
            <p>Calcula un equivalente con la cotización de referencia de Frankfurter.</p>
        </header>

        <section class="card">
            <h2>Calculadora de cambio</h2>
            <c:if test="${not empty mensaje}">
                <div class="alert ${error ? 'alert-error' : 'alert-success'}" role="${error ? 'alert' : 'status'}"><c:out value="${mensaje}" /></div>
            </c:if>

            <form method="POST" action="${base}/conversion">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <div class="form-grid">
                    <div>
                        <label for="monto">Importe</label>
                        <input type="number" id="monto" name="monto" min="0.01" step="0.01" inputmode="decimal"
                               value="<c:out value='${monto}' />" required>
                    </div>
                    <div>
                        <label for="origen">Moneda de origen</label>
                        <select id="origen" name="origen">
                            <c:forEach var="m" items="USD,EUR,GBP,MXN,COP,PEN,BRL,CHF,JPY">
                                <option value="${m}" ${origen eq m ? 'selected' : ''}>${m}</option>
                            </c:forEach>
                        </select>
                    </div>
                    <div>
                        <label for="destino">Moneda de destino</label>
                        <select id="destino" name="destino">
                            <c:forEach var="m" items="EUR,USD,GBP,MXN,COP,PEN,BRL,CHF,JPY">
                                <option value="${m}" ${destino eq m ? 'selected' : ''}>${m}</option>
                            </c:forEach>
                        </select>
                    </div>
                </div>
                <button type="submit">Convertir</button>
            </form>
        </section>

        <c:if test="${not empty resultadoConversion}">
            <section class="card result-card" aria-live="polite">
                <h2>Resultado de conversión</h2>
                <p class="receipt-amount"><c:out value="${resultadoConversion.montoConvertido()}" /> <c:out value="${resultadoConversion.destino()}" /></p>
                <p>
                    Importe original:
                    <strong><c:out value="${resultadoConversion.origen()}" /> <c:out value="${resultadoConversion.montoOriginal()}" /></strong>
                </p>
                <p>
                    Tasa de cambio aplicada:
                    <strong>1 <c:out value="${resultadoConversion.origen()}" /> = <c:out value="${resultadoConversion.tasa()}" /> <c:out value="${resultadoConversion.destino()}" /></strong>
                </p>
                <p class="muted">Fecha de referencia de la cotización: <c:out value="${resultadoConversion.fecha()}" /></p>
            </section>
        </c:if>
    </main>
</div>
</body>
</html>
