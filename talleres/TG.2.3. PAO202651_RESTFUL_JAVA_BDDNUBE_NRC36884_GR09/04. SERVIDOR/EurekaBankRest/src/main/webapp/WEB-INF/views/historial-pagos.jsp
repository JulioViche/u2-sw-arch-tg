<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="eureka" tagdir="/WEB-INF/tags" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Historial de pagos QR - EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="/WEB-INF/views/fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading page-heading-actions">
            <div>
                <h1>Historial de pagos QR</h1>
                <p>Consulta el estado de tus pagos y sus comprobantes.</p>
            </div>
            <a class="btn" href="${base}/pago-qr"><svg class="icon" aria-hidden="true"><use href="${icons}#qr" /></svg> Nuevo pago</a>
        </header>

        <section class="card">

            <c:if test="${param.anulacion == 'exito'}">
                <div class="alert alert-success" role="status">Pago anulado y saldo revertido correctamente.</div>
            </c:if>
            <c:if test="${param.anulacion == 'error'}">
                <div class="alert alert-error" role="alert"><c:out value="${param.mensaje}" /></div>
            </c:if>

            <c:choose>
            <c:when test="${empty pagos}">
                <h2>Todavía no hay pagos</h2>
                <p class="muted">Cuando hagas un pago QR, podrás consultar aquí su comprobante.</p>
            </c:when>
            <c:otherwise>
            <div class="table-scroll" tabindex="0" role="region" aria-label="Pagos realizados">
            <table>
                <thead>
                <tr>
                    <th>Referencia</th>
                    <th>Establecimiento</th>
                    <th>Cuenta origen</th>
                    <th>Importe</th>
                    <th>Moneda</th>
                    <th>Fecha</th>
                    <th>Estado</th>
                    <th>Acciones</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="p" items="${pagos}">
                    <tr>
                        <td><code><c:out value="${p.referencia}" /></code></td>
                        <td class="wrap-cell"><c:out value="${p.establecimiento.nombre}" /></td>
                        <td><c:out value="${p.cuentaOrigen.numeroCuenta}" /></td>
                        <td><c:out value="${p.importe}" /></td>
                        <td><c:out value="${p.moneda}" /></td>
                        <td><eureka:fechaHora fecha="${p.fechaPago}" /></td>
                        <td>
                            <span class="badge ${p.estado == 'CONFIRMADO' ? 'badge-ok' : 'badge-warn'}">
                                <c:out value="${p.estado}" />
                            </span>
                        </td>
                        <td>
                            <div class="table-actions">
                            <a class="btn btn-secondary" href="${base}/pago/comprobante?referencia=${p.referencia}">
                                Comprobante
                            </a>
                            <c:if test="${p.estado == 'CONFIRMADO'}">
                                <form class="inline-form" method="POST" action="${pageContext.request.contextPath}/pago/anular">
                                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                    <input type="hidden" name="referencia" value="<c:out value='${p.referencia}' />">
                                    <button type="submit" class="btn-danger"
                                            onclick="return confirm('¿Desea anular este pago y revertir el monto?');">
                                        Anular
                                    </button>
                                </form>
                            </c:if>
                            </div>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
            </div>
            </c:otherwise>
            </c:choose>
        </section>
    </main>
</div>
</body>
</html>
