<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <meta name="context-path" content="${pageContext.request.contextPath}">
    <title>Inicio · EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/cuenta.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading">
            <h1>Hola, <c:out value="${usuario}" /></h1>
            <p>Consulta tus saldos, revisa movimientos y opera con tus cuentas.</p>
        </header>

        <c:if test="${not empty mensaje}">
            <div class="alert ${error ? 'alert-error' : 'alert-success'}" role="${error ? 'alert' : 'status'}"><c:out value="${mensaje}" /></div>
        </c:if>
        <c:if test="${param.resultado eq 'registrado'}">
            <div class="alert alert-success" role="status">Operación registrada exitosamente.</div>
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
                        <c:if test="${not empty cuentas}">
                            <button class="text-button balance-toggle" type="button" data-balance-toggle hidden>
                                <svg class="icon" aria-hidden="true"><use href="${icons}#ojo" /></svg>
                                <span class="sr-only">Ocultar saldos</span>
                            </button>
                            <span class="sr-only" role="status" data-balance-status></span>
                        </c:if>
                    </div>
                    <span class="muted"><c:out value="${cuentas.size()}" /> activas</span>
                </header>
                <c:choose>
                    <c:when test="${empty cuentas}">
                        <p class="empty-state">Todavía no tienes cuentas activas asociadas a tu perfil.</p>
                    </c:when>
                    <c:otherwise>
                        <div class="account-grid" role="group" aria-label="Cuentas bancarias">
                            <c:forEach var="c" items="${cuentas}">
                                <article class="account-card ${c.numero() eq cuenta ? 'selected' : ''}"
                                         data-account="<c:out value='${c.numero()}'/>"
                                         data-currency="<c:out value='${c.moneda()}'/>"
                                         data-name="<c:out value='${c.nombreMoneda()}'/>"
                                         data-symbol="<c:out value='${c.simbolo()}'/>"
                                         data-balance="<c:out value='${c.saldoFormateado()}'/>"
                                         role="button"
                                         tabindex="0">
                                    <div class="account-top">
                                        <span class="icon-tile" aria-hidden="true"><svg class="icon"><use href="${icons}#cuentas" /></svg></span>
                                        <span class="badge badge-neutral"><c:out value="${c.nombreMoneda()}" /></span>
                                    </div>
                                    <h3>Cuenta <c:out value="${c.nombreMoneda()}" /></h3>
                                    <p class="account-number"><c:out value="${c.numero()}" /></p>
                                    <div class="account-balance">
                                        <span class="muted">Saldo disponible</span>
                                        <strong class="account-amount">
                                            <span data-balance><c:out value="${c.simbolo()}" /> <c:out value="${c.saldoFormateado()}" /></span>
                                            <span data-masked hidden>•••• <span class="sr-only">Saldo oculto</span></span>
                                        </strong>
                                    </div>
                                    <span class="account-link">
                                        <span class="select-pill"><c:out value="${c.numero() eq cuenta ? '✓ Seleccionada' : 'Seleccionar para operar'}" /></span>
                                        <svg class="icon" aria-hidden="true"><use href="${icons}#flecha" /></svg>
                                    </span>
                                </article>
                            </c:forEach>
                        </div>
                    </c:otherwise>
                </c:choose>
            </section>

            <section aria-labelledby="tituloAccesos">
                <header class="section-heading"><h2 id="tituloAccesos">Accesos rápidos</h2></header>
                <div class="quick-links">
                    <a href="#movimientos">
                        <span class="icon-tile" aria-hidden="true"><svg class="icon"><use href="${icons}#movimientos" /></svg></span>
                        <span><strong>Movimientos</strong><small>Consulta la actividad de tu cuenta</small></span>
                        <svg class="icon quick-arrow" aria-hidden="true"><use href="${icons}#diagonal" /></svg>
                    </a>
                    <a href="${base}/conversion">
                        <span class="icon-tile" aria-hidden="true"><svg class="icon"><use href="${icons}#conversion" /></svg></span>
                        <span><strong>Convertir moneda</strong><small>Consulta el tipo de cambio</small></span>
                        <svg class="icon quick-arrow" aria-hidden="true"><use href="${icons}#diagonal" /></svg>
                    </a>
                    <a href="${base}/agencias">
                        <span class="icon-tile" aria-hidden="true"><svg class="icon"><use href="${icons}#agencias" /></svg></span>
                        <span><strong>Agencias y rutas</strong><small>Encuentra la agencia más cercana</small></span>
                        <svg class="icon quick-arrow" aria-hidden="true"><use href="${icons}#diagonal" /></svg>
                    </a>
                </div>
            </section>
        </div>

        <div id="empty-selection-card" class="empty-state" style="${not empty cuenta ? 'display:none;' : ''}">
            Selecciona una de tus cuentas para ver sus movimientos o realizar depósitos, retiros y transferencias.
        </div>

        <section id="operations-container" aria-labelledby="tituloOperaciones" style="${empty cuenta ? 'display:none;' : ''}">
            <header class="section-heading">
                <h2 id="tituloOperaciones">Operar con tu cuenta</h2>
            </header>
            <div class="active-account-banner">
                <span>Operando sobre la cuenta: <strong id="banner-active-account-text"><c:out value="${cuenta}" /></strong></span>
                <span class="muted">Selecciona otra tarjeta para cambiar de cuenta.</span>
            </div>

            <div class="content-grid operaciones-grid">
                <section class="card" aria-labelledby="deposito-titulo">
                    <span class="icon-tile qr-method-icon" aria-hidden="true"><svg class="icon"><use href="${icons}#flecha" /></svg></span>
                    <h2 id="deposito-titulo">Registrar depósito</h2>
                    <form action="${base}/depositos" method="post">
                        <input type="hidden" name="_csrf" value="<c:out value='${csrf}'/>">
                        <input type="hidden" name="cuenta" class="input-active-account" value="<c:out value='${cuenta}'/>">
                        <div class="active-account-banner" style="margin: 0 0 14px;">
                            <span>Cuenta destino: <strong class="chip-value-account"><c:out value="${cuenta}" /></strong></span>
                            <span class="chip-currency-account muted"></span>
                        </div>
                        <label for="importe">Importe en la moneda de la cuenta</label>
                        <input id="importe" name="importe" inputmode="decimal" type="number" min="0.01" max="9999999999.99" step="0.01" required placeholder="0.00">
                        <button type="submit">Confirmar depósito</button>
                    </form>
                </section>

                <section class="card" aria-labelledby="retiro-titulo">
                    <span class="icon-tile qr-method-icon" aria-hidden="true"><svg class="icon"><use href="${icons}#salir" /></svg></span>
                    <h2 id="retiro-titulo">Registrar retiro</h2>
                    <form action="${base}/retiros" method="post">
                        <input type="hidden" name="_csrf" value="<c:out value='${csrf}'/>">
                        <input type="hidden" name="cuenta" class="input-active-account" value="<c:out value='${cuenta}'/>">
                        <div class="active-account-banner" style="margin: 0 0 14px;">
                            <span>Cuenta origen: <strong class="chip-value-account"><c:out value="${cuenta}" /></strong></span>
                            <span class="chip-currency-account muted"></span>
                        </div>
                        <label for="importe-retiro">Importe en la moneda de la cuenta</label>
                        <input id="importe-retiro" name="importe" inputmode="decimal" type="number" min="0.01" max="9999999999.99" step="0.01" required placeholder="0.00">
                        <button type="submit">Confirmar retiro</button>
                    </form>
                </section>

                <section class="card" aria-labelledby="transferencia-titulo">
                    <span class="icon-tile qr-method-icon" aria-hidden="true"><svg class="icon"><use href="${icons}#conversion" /></svg></span>
                    <h2 id="transferencia-titulo">Transferir</h2>
                    <form action="${base}/transferencias" method="post">
                        <input type="hidden" name="_csrf" value="<c:out value='${csrf}'/>">
                        <input type="hidden" name="claveOperacion" value="<c:out value='${claveOperacion}'/>">
                        <input type="hidden" name="cuentaOrigen" class="input-active-account-origen" id="cuenta-origen" value="<c:out value='${cuenta}'/>">
                        <div class="active-account-banner" style="margin: 0 0 14px;">
                            <span>Cuenta origen: <strong class="chip-value-account"><c:out value="${cuenta}" /></strong></span>
                            <span class="chip-currency-account muted"></span>
                        </div>
                        <label for="cuenta-destino">Cuenta de destino · 8 dígitos, misma moneda</label>
                        <input id="cuenta-destino" name="cuentaDestino" list="cuentas-sugeridas" inputmode="numeric" pattern="[0-9]{8}" maxlength="8" autocomplete="off" placeholder="Ej. 00100003" title="Número de cuenta de 8 dígitos" value="<c:out value='${cuentaDestino}'/>" required>
                        <datalist id="cuentas-sugeridas"></datalist>
                        <p id="resumen-transferencia" class="muted" role="status">Elige una cuenta de destino compatible para continuar.</p>
                        <label for="importe-transferencia">Importe a transferir</label>
                        <input id="importe-transferencia" name="importe" inputmode="decimal" type="number" min="0.01" max="9999999999.99" step="0.01" required placeholder="0.00">
                        <button type="submit">Confirmar transferencia</button>
                    </form>
                </section>
            </div>

            <section id="movimientos" class="card" aria-labelledby="movimientos-titulo" style="margin-top:22px;">
                <header class="section-heading">
                    <h2 id="movimientos-titulo">Movimientos de la cuenta <span id="lbl-cuenta-movimientos"><c:out value="${cuenta}" /></span></h2>
                    <button type="button" id="btn-refrescar-movimientos" class="btn-secondary">Actualizar movimientos</button>
                </header>
                <div class="table-scroll" tabindex="0" role="region" aria-labelledby="movimientos-titulo">
                    <table>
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
                        <tbody id="cuerpo-movimientos">
                            <c:choose>
                                <c:when test="${not empty movimientos}">
                                    <c:forEach var="m" items="${movimientos}">
                                        <tr>
                                            <td><c:out value="${m.numero()}" /></td>
                                            <td><c:out value="${m.fecha()}" /></td>
                                            <td><c:out value="${m.tipo()}" /></td>
                                            <td><span class="badge ${m.accion() eq 'INGRESO' ? 'badge-ok' : 'badge-warn'}"><c:out value="${m.accion()}" /></span></td>
                                            <td><c:out value="${m.importe()}" /></td>
                                            <td><c:out value="${empty m.cuentaReferencia() ? '—' : m.cuentaReferencia()}" /></td>
                                        </tr>
                                    </c:forEach>
                                </c:when>
                                <c:otherwise>
                                    <tr class="empty-row"><td colspan="6" class="muted">No hay movimientos registrados para esta cuenta.</td></tr>
                                </c:otherwise>
                            </c:choose>
                        </tbody>
                    </table>
                </div>
                <p id="estado-movimientos" class="muted"><c:out value="${not empty movimientos ? movimientos.size() : 0}" /> movimientos registrados.</p>
            </section>
        </section>

        <script src="${base}/assets/eureka.js" defer></script>
    </main>
</div>
</body>
</html>
