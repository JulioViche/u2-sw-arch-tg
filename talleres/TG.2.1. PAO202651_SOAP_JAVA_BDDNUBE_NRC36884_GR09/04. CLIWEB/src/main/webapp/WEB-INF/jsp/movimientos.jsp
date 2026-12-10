<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Consultar Movimientos | EurekaBank</title>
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

    <c:if test="${not empty error}">
        <p class="status error" role="alert"><c:out value="${error}"/></p>
    </c:if>

    <div class="grid" style="grid-template-columns: 1fr; max-width: 600px; margin: 20px auto;">
        <section aria-labelledby="consulta-titulo">
            <h2 id="consulta-titulo">Consultar movimientos</h2>
            <form action="${pageContext.request.contextPath}/movimientos" method="post">
                <input type="hidden" name="_csrf" value="${csrf}">
                <label for="cuenta">Número de cuenta</label>
                <select id="cuenta" name="cuenta" required>
                    <c:forEach var="c" items="${cuentas}">
                        <option value="<c:out value='${c.numero}'/>" ${param.cuenta eq c.numero ? 'selected' : ''}><c:out value="${c.numero}"/> · <c:out value="${c.nombreMoneda()}"/> · <c:out value="${c.simbolo()}"/> <c:out value="${c.saldoFormateado()}"/></option>
                    </c:forEach>
                </select>
                <button type="submit">Ver movimientos</button>
            </form>
        </section>
    </div>

    <c:if test="${not empty movimientos}">
        <div class="tabla">
            <table>
                <caption>Movimientos de la cuenta <c:out value="${cuenta}"/></caption>
                <thead>
                    <tr>
                        <th scope="col">N.º</th>
                        <th scope="col">Fecha</th>
                        <th scope="col">Tipo</th>
                        <th scope="col">Acción</th>
                        <th scope="col">Importe</th>
                        <th scope="col">Cuenta relacionada</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="m" items="${movimientos}">
                        <tr>
                            <td><c:out value="${m.numero}"/></td>
                            <td><c:out value="${m.fecha}"/></td>
                            <td><c:out value="${m.tipo}"/></td>
                            <td><c:out value="${m.accion}"/></td>
                            <td><c:out value="${m.importe}"/></td>
                            <td><c:out value="${empty m.cuentaReferencia ? '—' : m.cuentaReferencia}"/></td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </div>
    </c:if>
</main>
</body>
</html>
