<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Movimientos · EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading">
            <h1>Movimientos</h1>
            <p>Consulta la actividad de una cuenta, deposita, retira o transfiere.</p>
        </header>

        <c:if test="${not empty mensaje}">
            <div class="alert ${error ? 'alert-error' : 'alert-success'}" role="${error ? 'alert' : 'status'}"><c:out value="${mensaje}" /></div>
        </c:if>
        <c:if test="${param.resultado eq 'exito'}">
            <div class="alert alert-success" role="status">Movimiento bancario registrado correctamente.</div>
        </c:if>
        <c:if test="${param.resultado eq 'error' and empty mensaje}">
            <div class="alert alert-error" role="alert"><c:out value="${param.mensaje}" default="No se pudo completar la operación." /></div>
        </c:if>

        <c:choose>
            <c:when test="${empty cuentas}">
                <p class="empty-state">Todavía no tienes cuentas para consultar movimientos.</p>
            </c:when>
            <c:otherwise>
                <section class="card">
                    <form class="selector-form" method="GET" action="${base}/movimientos">
                        <div>
                            <label for="cuentaSelector">Cuenta bancaria</label>
                            <select id="cuentaSelector" name="cuenta" data-submit-on-change>
                                <c:forEach var="c" items="${cuentas}">
                                    <option value="${c.numero}" ${cuentaActual != null and cuentaActual.numero eq c.numero ? 'selected' : ''}>
                                        <c:out value="${c.numero}" /> · <c:out value="${c.nombreMoneda}" /> · <c:out value="${c.simbolo}" /> <c:out value="${c.saldoFormateado}" />
                                    </option>
                                </c:forEach>
                            </select>
                        </div>
                        <button type="submit" class="btn-secondary">Cargar cuenta</button>
                    </form>
                </section>
            </c:otherwise>
        </c:choose>

        <c:if test="${cuentaActual != null}">
            <section class="card">
                <h2>Registrar depósito o retiro</h2>
                <p class="muted">
                    Cuenta seleccionada: <strong><c:out value="${cuentaActual.numero}" /></strong> —
                    Saldo disponible: <strong><c:out value="${cuentaActual.simbolo}" /> <c:out value="${cuentaActual.saldoFormateado}" /> <c:out value="${cuentaActual.nombreMoneda}" /></strong>
                </p>
                <form method="POST" action="${base}/deposito">
                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="cuenta" value="<c:out value='${cuentaActual.numero}'/>">
                    <div class="form-grid">
                        <div>
                            <label for="importe">Importe (<c:out value="${cuentaActual.nombreMoneda}" />)</label>
                            <input type="number" id="importe" name="importe" min="0.01" step="0.01" inputmode="decimal" required>
                        </div>
                    </div>
                    <div class="form-actions">
                        <button type="submit">Registrar depósito</button>
                        <button type="submit" class="btn-secondary" formaction="${base}/retiro">Registrar retiro</button>
                    </div>
                </form>
            </section>

            <section class="card">
                <h2>Transferir a otra cuenta</h2>
                <form method="POST" action="${base}/transferencia">
                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="cuentaOrigen" value="<c:out value='${cuentaActual.numero}'/>">
                    <input type="hidden" name="claveOperacion" value="<c:out value='${claveOperacion}'/>">
                    <div class="form-grid">
                        <div>
                            <label for="cuentaDestino">Número de cuenta de destino · misma moneda</label>
                            <select id="cuentaDestino" name="cuentaDestino" required>
                                <option value="">Seleccione cuenta de destino</option>
                                <c:forEach var="c" items="${cuentas}">
                                    <c:if test="${c.numero ne cuentaActual.numero and c.moneda eq cuentaActual.moneda}">
                                        <option value="${c.numero}"><c:out value="${c.numero}" /> · <c:out value="${c.nombreMoneda}" /></option>
                                    </c:if>
                                </c:forEach>
                            </select>
                        </div>
                        <div>
                            <label for="valorTransferencia">Importe (<c:out value="${cuentaActual.nombreMoneda}" />)</label>
                            <input type="number" id="valorTransferencia" name="importe" min="0.01" step="0.01" inputmode="decimal" required>
                        </div>
                    </div>
                    <button type="submit">Transferir</button>
                </form>
            </section>

            <section class="card">
                <h2 id="tituloMovimientos">Historial de movimientos</h2>
                <div class="table-scroll" tabindex="0" role="region" aria-labelledby="tituloMovimientos">
                <table>
                    <thead>
                    <tr>
                        <th>N.º</th>
                        <th>Fecha</th>
                        <th>Tipo</th>
                        <th>Acción</th>
                        <th>Valor</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="m" items="${movimientos}">
                        <tr>
                            <td><c:out value="${m.numero}" /></td>
                            <td><c:out value="${m.fecha}" /></td>
                            <td><c:out value="${m.tipo}" /></td>
                            <td><span class="badge ${m.accion eq 'INGRESO' ? 'badge-ok' : 'badge-warn'}"><c:out value="${m.accion}" /></span></td>
                            <td><c:out value="${m.importeFormateado}" /></td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty movimientos}">
                        <tr>
                            <td colspan="5" class="muted">No existen movimientos registrados para esta cuenta.</td>
                        </tr>
                    </c:if>
                    </tbody>
                </table>
                </div>
            </section>
        </c:if>
    </main>
</div>
</body>
</html>
