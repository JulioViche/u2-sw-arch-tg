<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Transferencias | EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/eureka.css">
</head>
<body>
<header>
    <h1>EUREKABANK</h1>
    <span>Sesión de <strong><c:out value="${usuario}"/></strong></span>
    <form action="${pageContext.request.contextPath}/salir" method="post">
        <input type="hidden" name="_csrf" value="${csrf}">
        <button type="submit">Cerrar sesión</button>
    </form>
</header>
<main>
    <a class="back" href="${pageContext.request.contextPath}/menu">← Volver al menú principal</a>

    <c:if test="${not empty param.resultado and param.resultado eq 'registrado'}">
        <p class="status" role="status">Transferencia realizada exitosamente.</p>
    </c:if>
    <c:if test="${not empty error}">
        <p class="status error" role="alert"><c:out value="${error}"/></p>
    </c:if>

    <div class="grid" style="grid-template-columns: 1fr; max-width: 600px; margin: 20px auto;">
        <section aria-labelledby="transferencia-titulo">
            <h2 id="transferencia-titulo">Transferir</h2>
            <form action="${pageContext.request.contextPath}/transferencias" method="post">
                <input type="hidden" name="_csrf" value="${csrf}">
                <label for="cuenta-origen">Cuenta de origen</label>
                <select id="cuenta-origen" name="cuentaOrigen" required>
                    <c:forEach var="c" items="${cuentas}">
                        <option value="<c:out value='${c.numero}'/>" data-currency="<c:out value='${c.moneda}'/>" ${c.numero eq (not empty param.origen ? param.origen : cuentaOrigen) ? 'selected' : ''}><c:out value="${c.numero}"/> · <c:out value="${c.nombreMoneda()}"/> · <c:out value="${c.simbolo()}"/> <c:out value="${c.saldoFormateado()}"/></option>
                    </c:forEach>
                </select>
                <label for="cuenta-destino">Cuenta de destino · 8 dígitos, misma moneda</label>
                <input id="cuenta-destino" name="cuentaDestino" list="cuentas-sugeridas" inputmode="numeric" pattern="[0-9]{8}" maxlength="8" autocomplete="off" placeholder="Ej. 00100003" title="Número de cuenta de 8 dígitos" value="<c:out value='${not empty param.destino ? param.destino : cuentaDestino}'/>" required>
                <datalist id="cuentas-sugeridas"><c:forEach var="c" items="${cuentas}"><option value="<c:out value='${c.numero}'/>"><c:out value="${c.nombreMoneda()}"/></option></c:forEach></datalist>
                <p id="resumen-transferencia" class="form-hint" role="status">Escribe el número de la cuenta de destino.</p>
                <label for="importe-transferencia">Importe en la moneda de la cuenta</label>
                <input id="importe-transferencia" name="importe" inputmode="decimal" type="number" min="0.01" max="9999999999.99" step="0.01" required>
                <p class="form-hint">Verifica origen, destino y saldo antes de confirmar.</p>
                <button type="submit">Confirmar transferencia</button>
            </form>
        </section>
    </div>
    <script src="${pageContext.request.contextPath}/assets/eureka.js" defer></script>
</main>
</body>
</html>
