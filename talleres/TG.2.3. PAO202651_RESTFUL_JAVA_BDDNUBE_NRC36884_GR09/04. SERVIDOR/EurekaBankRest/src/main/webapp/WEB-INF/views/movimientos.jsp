<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="eureka" tagdir="/WEB-INF/tags" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Movimientos - EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="/WEB-INF/views/fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading">
            <h1>Movimientos</h1>
            <p>Consulta la actividad de una cuenta, deposita, retira o transfiere.</p>
        </header>

        <c:if test="${param.resultado == 'exito'}">
            <div class="alert alert-success" role="status">Movimiento bancario registrado correctamente.</div>
        </c:if>
        <c:if test="${param.resultado == 'error'}">
            <div class="alert alert-error" role="alert">
                <c:out value="${not empty param.mensaje ? param.mensaje : 'Error al procesar el movimiento'}" />
            </div>
        </c:if>

        <c:choose>
            <c:when test="${empty cuentas}"><p class="empty-state">Todavía no tienes cuentas para consultar movimientos.</p></c:when>
            <c:otherwise>
                <section class="card">
                    <form class="selector-form" method="GET" action="${base}/movimientos">
                        <div>
                            <label for="idCuentaSelector">Cuenta bancaria</label>
                            <select id="idCuentaSelector" name="idCuenta" data-submit-on-change>
                                <c:forEach var="c" items="${cuentas}">
                                    <option value="${c.idCuenta}" ${cuentaActual != null && cuentaActual.idCuenta == c.idCuenta ? 'selected' : ''}>
                                        <c:out value="${c.numeroCuenta}" /> · <c:out value="${c.tipo}" /> · <c:out value="${c.moneda}" /> <c:out value="${c.saldo}" /> · <c:out value="${c.estado}" />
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
                    Cuenta seleccionada: <strong><c:out value="${cuentaActual.numeroCuenta}" /></strong> —
                    Saldo disponible: <strong><c:out value="${cuentaActual.moneda}" /> <c:out value="${cuentaActual.saldo}" /></strong>
                </p>
                <form method="POST" action="${pageContext.request.contextPath}/movimientos">
                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                    <input type="hidden" name="idCuenta" value="${cuentaActual.idCuenta}">
                    <div class="form-grid">
                        <div>
                            <label for="tipo">Tipo de operación:</label>
                            <select id="tipo" name="tipo" required>
                                <option value="DEPOSITO">Depósito</option>
                                <option value="RETIRO">Retiro</option>
                            </select>
                        </div>
                        <div>
                            <label for="valor">Importe (<c:out value="${cuentaActual.moneda}" />)</label>
                            <input type="number" id="valor" name="valor" min="0.01" step="0.01" inputmode="decimal" required>
                        </div>
                        <div>
                            <label for="descripcion">Descripción:</label>
                            <input type="text" id="descripcion" name="descripcion" maxlength="200" placeholder="Opcional">
                        </div>
                    </div>
                    <button type="submit">Registrar movimiento</button>
                </form>
            </section>

            <section class="card">
                <h2>Transferir a otra cuenta</h2>
                <form method="POST" action="${pageContext.request.contextPath}/movimientos">
                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                    <input type="hidden" name="idCuenta" value="${cuentaActual.idCuenta}">
                    <input type="hidden" name="tipo" value="TRANSFERENCIA">
                    <div class="form-grid">
                        <div>
                            <label for="cuentaDestino">Número de cuenta de destino</label>
                            <input type="text" id="cuentaDestino" name="cuentaDestino" maxlength="30" required>
                        </div>
                        <div>
                            <label for="valorTransferencia">Importe (<c:out value="${cuentaActual.moneda}" />)</label>
                            <input type="number" id="valorTransferencia" name="valor" min="0.01" step="0.01" inputmode="decimal" required>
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
                        <th>Fecha</th>
                        <th>Tipo</th>
                        <th>Descripción</th>
                        <th>Valor</th>
                        <th>Saldo resultante</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="m" items="${movimientos}">
                        <tr>
                            <td><eureka:fechaHora fecha="${m.fecha}" /></td>
                            <td><c:out value="${m.tipo}" /></td>
                            <td class="wrap-cell"><c:out value="${m.descripcion}" /></td>
                            <td><c:out value="${m.valor}" /></td>
                            <td><c:out value="${m.saldoResultante}" /></td>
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
