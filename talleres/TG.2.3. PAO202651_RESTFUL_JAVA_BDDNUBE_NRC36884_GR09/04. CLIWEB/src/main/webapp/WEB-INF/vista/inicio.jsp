<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Banca personal · EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="fragments/nav.jspf" %>
    <c:forEach var="c" items="${cuentas}">
        <c:if test="${c.numero eq cuenta}"><c:set var="cuentaActual" value="${c}" /></c:if>
    </c:forEach>

    <main class="app-main" id="contenido" tabindex="-1">
        <c:choose>
        <%-- Sin cuenta seleccionada: panel de inicio. --%>
        <c:when test="${not enMovimientos}">
            <header class="page-heading">
                <h1>Hola, <c:out value="${usuario}" /></h1>
                <p>Consulta tus saldos y accede a tus operaciones.</p>
            </header>
            <c:if test="${not empty mensaje}">
                <div class="alert ${error ? 'alert-error' : 'alert-success'}" role="${error ? 'alert' : 'status'}"><c:out value="${mensaje}" /></div>
            </c:if>

            <section class="dashboard-hero" aria-labelledby="tituloQr">
                <div class="hero-copy">
                    <span class="icon-tile hero-icon" aria-hidden="true"><svg class="icon"><use href="${icons}#qr" /></svg></span>
                    <h2 id="tituloQr">Paga con QR</h2>
                    <p>Escanea el código del comercio o ingrésalo manualmente.</p>
                    <a class="btn hero-button" href="${base}/pagos-qr">Iniciar pago QR <svg class="icon" aria-hidden="true"><use href="${icons}#flecha" /></svg></a>
                </div>
            </section>

            <div class="dashboard-layout">
                <section aria-labelledby="tituloCuentas">
                    <header class="section-heading">
                        <div class="section-heading-title">
                            <h2 id="tituloCuentas">Mis cuentas</h2>
                            <%@ include file="fragments/balance-toggle.jspf" %>
                        </div>
                    </header>
                    <c:set var="accountCarousel" value="${true}" />
                    <%@ include file="fragments/account-cards.jspf" %>
                </section>

                <section aria-labelledby="tituloAccesos">
                    <header class="section-heading"><h2 id="tituloAccesos">Accesos rápidos</h2></header>
                    <div class="quick-links">
                        <a href="${base}/movimientos?cuenta=${primeraCuenta}">
                            <span class="icon-tile" aria-hidden="true"><svg class="icon"><use href="${icons}#movimientos" /></svg></span>
                            <span><strong>Movimientos</strong><small>Deposita, retira o transfiere</small></span>
                            <svg class="icon quick-arrow" aria-hidden="true"><use href="${icons}#diagonal" /></svg>
                        </a>
                        <a href="${base}/conversion">
                            <span class="icon-tile" aria-hidden="true"><svg class="icon"><use href="${icons}#conversion" /></svg></span>
                            <span><strong>Convertir moneda</strong><small>Consulta el tipo de cambio</small></span>
                            <svg class="icon quick-arrow" aria-hidden="true"><use href="${icons}#diagonal" /></svg>
                        </a>
                        <a href="${base}/pagos-qr#historial">
                            <span class="icon-tile" aria-hidden="true"><svg class="icon"><use href="${icons}#historial" /></svg></span>
                            <span><strong>Historial de pagos</strong><small>Revisa y anula tus pagos QR</small></span>
                            <svg class="icon quick-arrow" aria-hidden="true"><use href="${icons}#diagonal" /></svg>
                        </a>
                    </div>
                </section>
            </div>
        </c:when>

        <%-- Movimientos, depósito, retiro y transferencia sobre la cuenta seleccionada. --%>
        <c:otherwise>
            <header class="page-heading">
                <h1>Movimientos</h1>
                <p>Consulta la actividad de una cuenta, deposita, retira o transfiere.</p>
            </header>

            <c:if test="${not empty mensaje}">
                <div class="alert ${error ? 'alert-error' : 'alert-success'}" role="${error ? 'alert' : 'status'}"><c:out value="${mensaje}" /></div>
            </c:if>
            <c:if test="${param.resultado eq 'registrado'}">
                <div class="alert alert-success" role="status">Operación registrada exitosamente.</div>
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
                                        <option value="${c.numero}" ${c.numero eq cuenta ? 'selected' : ''}>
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
                                <label for="cuentaDestino">Número de cuenta de destino · 8 dígitos, misma moneda</label>
                                <input id="cuentaDestino" name="cuentaDestino" list="cuentasSugeridas" inputmode="numeric" pattern="[0-9]{8}" maxlength="8" autocomplete="off" placeholder="Ej. 00100003" title="Número de cuenta de 8 dígitos" value="<c:out value='${cuentaDestino}'/>" required>
                                <%-- Se escribe a mano; las cuentas propias de la misma moneda solo se sugieren. --%>
                                <datalist id="cuentasSugeridas">
                                    <c:forEach var="c" items="${cuentas}">
                                        <c:if test="${c.numero ne cuentaActual.numero and c.moneda eq cuentaActual.moneda}">
                                            <option value="<c:out value='${c.numero}'/>"><c:out value="${c.nombreMoneda}" /></option>
                                        </c:if>
                                    </c:forEach>
                                </datalist>
                            </div>
                            <div>
                                <label for="valorTransferencia">Importe (<c:out value="${cuentaActual.nombreMoneda}" />)</label>
                                <input type="number" id="valorTransferencia" name="importe" min="0.01" max="9999999999.99" step="0.01" inputmode="decimal" required>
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
                            <th>Cuenta relacionada</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="m" items="${movimientos}">
                            <tr>
                                <td><c:out value="${m.numero}" /></td>
                                <td><c:out value="${m.fecha}" /></td>
                                <td><c:out value="${m.tipo}" /></td>
                                <td><span class="badge ${m.accion eq 'INGRESO' ? 'badge-ok' : 'badge-warn'}"><c:out value="${m.accion}" /></span></td>
                                <td><c:out value="${m.importe}" /></td>
                                <td><c:out value="${empty m.cuentaReferencia ? '—' : m.cuentaReferencia}" /></td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty movimientos}">
                            <tr>
                                <td colspan="6" class="muted">No existen movimientos registrados para esta cuenta.</td>
                            </tr>
                        </c:if>
                        </tbody>
                    </table>
                    </div>
                </section>
            </c:if>
        </c:otherwise>
        </c:choose>
    </main>
</div>
</body>
</html>
