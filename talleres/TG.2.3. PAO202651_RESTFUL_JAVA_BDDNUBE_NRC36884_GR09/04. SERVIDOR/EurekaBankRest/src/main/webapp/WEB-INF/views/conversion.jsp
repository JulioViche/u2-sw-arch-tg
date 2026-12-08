<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Conversión monetaria - EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="/WEB-INF/views/fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">

        <header class="page-heading">
            <h1>Conversión monetaria</h1>
            <p>Calcula un equivalente con la cotización de referencia de Frankfurter.</p>
        </header>

        <section class="card">
            <h2>Calculadora de cambio</h2>
            <p id="monedasAviso" class="muted" role="status"></p>

            <c:if test="${not empty error}">
                <div class="alert alert-error" role="alert"><c:out value="${error}" /></div>
            </c:if>

            <c:if test="${not empty cuentas}">
                <div class="stack-form">
                    <label for="cuentaOrigenRapida">Usar el saldo de una cuenta (opcional)</label>
                    <select id="cuentaOrigenRapida">
                        <option value="">Ingresar importe manualmente</option>
                        <c:forEach var="c" items="${cuentas}">
                            <option value="${c.idCuenta}" data-saldo="${c.saldo}" data-moneda="${c.moneda}">
                                <c:out value="${c.numeroCuenta}" /> (<c:out value="${c.moneda}" /> <c:out value="${c.saldo}" />)
                            </option>
                        </c:forEach>
                    </select>
                </div>
            </c:if>

            <form method="POST" action="${pageContext.request.contextPath}/conversion">
                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                <div class="form-grid">
                    <div>
                        <label for="importe">Importe:</label>
                        <input type="number" id="importe" name="importe" min="0" step="0.01" inputmode="decimal"
                               value="<c:out value='${importe}' />" required>
                    </div>
                    <div>
                        <label for="origen">Moneda de origen:</label>
                        <select id="origen" name="origen" data-seleccion="<c:out value='${origen}' />">
                            <option value="USD" ${origen == 'USD' ? 'selected' : ''}>Dólar (USD)</option>
                            <option value="EUR" ${origen == 'EUR' ? 'selected' : ''}>Euro (EUR)</option>
                            <option value="GBP" ${origen == 'GBP' ? 'selected' : ''}>Libra (GBP)</option>
                        </select>
                    </div>
                    <div>
                        <label for="destino">Moneda de destino:</label>
                        <select id="destino" name="destino" data-seleccion="<c:out value='${destino}' />">
                            <option value="EUR" ${empty destino || destino == 'EUR' ? 'selected' : ''}>Euro (EUR)</option>
                            <option value="USD" ${destino == 'USD' ? 'selected' : ''}>Dólar (USD)</option>
                            <option value="GBP" ${destino == 'GBP' ? 'selected' : ''}>Libra (GBP)</option>
                        </select>
                    </div>
                </div>
                <button type="submit">Convertir</button>
            </form>
        </section>

        <c:if test="${not empty conversion}">
            <section class="card result-card">
                <h2>Resultado de conversión</h2>
                <p class="receipt-amount"><c:out value="${conversion.importeConvertido()}" /> <c:out value="${conversion.monedaDestino()}" /></p>
                <p>
                    Importe original:
                    <strong><c:out value="${conversion.monedaOrigen()}" /> <c:out value="${conversion.importeOriginal()}" /></strong>
                </p>
                <p>
                    Tasa de cambio aplicada:
                    <strong>1 <c:out value="${conversion.monedaOrigen()}" /> = <c:out value="${conversion.tasa()}" /> <c:out value="${conversion.monedaDestino()}" /></strong>
                </p>
                <p class="muted">
                    Fecha de referencia de la cotización: <c:out value="${conversion.fechaReferencia()}" />
                </p>
            </section>
        </c:if>
    </main>
</div>
</body>
</html>
