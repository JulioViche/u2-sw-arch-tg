<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Registrar Retiro | EurekaBank</title>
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
        <p class="status" role="status">Retiro registrado exitosamente.</p>
    </c:if>
    <c:if test="${not empty error}">
        <p class="status error" role="alert"><c:out value="${error}"/></p>
    </c:if>

    <div class="grid" style="grid-template-columns: 1fr; max-width: 600px; margin: 20px auto;">
        <section aria-labelledby="retiro-titulo">
            <h2 id="retiro-titulo">Registrar retiro</h2>
            <form action="${pageContext.request.contextPath}/retiros" method="post">
                <input type="hidden" name="_csrf" value="${csrf}">
                <label for="cuenta">Número de cuenta</label>
                <select id="cuenta" name="cuenta" required>
                    <c:forEach var="c" items="${cuentas}">
                        <option value="<c:out value='${c.numero}'/>" ${param.cuenta eq c.numero or cuenta eq c.numero ? 'selected' : ''}><c:out value="${c.numero}"/> · <c:out value="${c.nombreMoneda()}"/> · <c:out value="${c.simbolo()}"/> <c:out value="${c.saldoFormateado()}"/></option>
                    </c:forEach>
                </select>
                <label for="importe">Importe en la moneda de la cuenta</label>
                <input id="importe" name="importe" inputmode="decimal" type="number" min="0.01" max="9999999999.99" step="0.01" required>
                <p class="form-hint">El importe debe ser positivo y no superar el saldo disponible de la cuenta.</p>
                <button type="submit">Confirmar retiro</button>
            </form>
        </section>
    </div>
</main>
</body>
</html>
