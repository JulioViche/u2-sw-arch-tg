<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="context-path" content="${pageContext.request.contextPath}">
    <title>Banca personal | EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/eureka.css">
</head>
<body>
<header>
    <h1>EUREKABANK</h1>
    <nav style="display:flex;flex-wrap:wrap;gap:10px;align-items:center;">
        <a href="${pageContext.request.contextPath}/inicio" style="color:white;text-decoration:none;font-weight:700;padding:6px 10px;border-radius:6px;background:rgba(255,255,255,0.16);">Cuentas</a>
        <a href="${pageContext.request.contextPath}/conversion" style="color:white;text-decoration:none;font-weight:600;padding:6px 10px;border-radius:6px;">Conversión</a>
        <a href="${pageContext.request.contextPath}/pagos-qr" style="color:white;text-decoration:none;font-weight:600;padding:6px 10px;border-radius:6px;">Pagos QR</a>
        <a href="${pageContext.request.contextPath}/agencias" style="color:white;text-decoration:none;font-weight:600;padding:6px 10px;border-radius:6px;">Agencias</a>
    </nav>
    <span>Sesión de <strong><c:out value="${usuario}"/></strong></span>
    <form action="${pageContext.request.contextPath}/cerrar-sesion" method="post">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <button type="submit">Cerrar sesión</button>
    </form>
</header>
<main>
    <c:if test="${not empty mensaje}"><p class="status ${error ? 'error' : ''}" role="status"><c:out value="${mensaje}"/></p></c:if>
    <c:if test="${not empty param.resultado and param.resultado eq 'registrado'}"><p class="status" role="status">Operación registrada exitosamente.</p></c:if>

    <section class="accounts" aria-labelledby="cuentas-titulo">
        <div class="section-heading">
            <div>
                <p class="eyebrow">TU DINERO, DE UN VISTAZO</p>
                <h2 id="cuentas-titulo">Mis cuentas</h2>
            </div>
            <span class="account-count"><c:out value="${cuentas.size()}"/> activas</span>
        </div>
        <div class="account-list">
            <c:forEach var="c" items="${cuentas}">
                <article class="account-card ${c.numero() eq cuenta ? 'selected' : ''}"
                         data-account="<c:out value='${c.numero()}'/>"
                         data-currency="<c:out value='${c.moneda()}'/>"
                         data-name="<c:out value='${c.nombreMoneda()}'/>"
                         data-symbol="<c:out value='${c.simbolo()}'/>"
                         data-balance="<c:out value='${c.saldoFormateado()}'/>"
                         role="button"
                         tabindex="0">
                    <span class="account-icon" aria-hidden="true">EB</span>
                    <div class="account-meta">
                        <span class="account-type"><c:out value="${c.nombreMoneda()}"/></span>
                        <strong><c:out value="${c.numero()}"/></strong>
                        <span class="select-pill"><c:out value="${c.numero() eq cuenta ? '✓ Seleccionada' : 'Seleccionar para operar'}"/></span>
                    </div>
                    <div class="account-balance">
                        <span>Saldo disponible</span>
                        <strong><c:out value="${c.simbolo()}"/> <c:out value="${c.saldoFormateado()}"/></strong>
                    </div>
                </article>
            </c:forEach>
        </div>
    </section>

    <div id="empty-selection-card" class="empty-selection-card" style="${not empty cuenta ? 'display:none;' : ''}">
        <span class="icon-pointer" aria-hidden="true">👆</span>
        <h3>Selecciona una cuenta para operar</h3>
        <p>Haz clic en cualquiera de tus cuentas arriba para ver sus movimientos en tiempo real o realizar depósitos, retiros y transferencias.</p>
    </div>

    <div id="operations-container" style="${empty cuenta ? 'display:none;' : ''}">
        <div class="active-account-banner">
            <span>Operando sobre la cuenta: <strong id="banner-active-account-text"><c:out value="${cuenta}"/></strong></span>
            <span class="form-hint">Para operar con otra cuenta, haz clic en ella arriba.</span>
        </div>

        <div class="grid grid-3-cols">
            <section aria-labelledby="deposito-titulo">
                <h2 id="deposito-titulo">Registrar depósito</h2>
                <form action="${pageContext.request.contextPath}/deposito" method="post">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="cuenta" class="input-active-account" value="${cuenta}">
                    <div class="active-account-chip">
                        <span class="chip-label">Cuenta destino:</span>
                        <strong class="chip-value chip-value-account"><c:out value="${cuenta}"/></strong>
                        <span class="chip-currency chip-currency-account"></span>
                    </div>
                    <label for="importe">Importe en la moneda de la cuenta</label>
                    <input id="importe" name="importe" inputmode="decimal" type="number" min="0.01" step="0.01" required placeholder="0.00">
                    <button type="submit">Confirmar depósito</button>
                </form>
            </section>

            <section aria-labelledby="retiro-titulo">
                <h2 id="retiro-titulo">Registrar retiro</h2>
                <form action="${pageContext.request.contextPath}/retiro" method="post">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="cuenta" class="input-active-account" value="${cuenta}">
                    <div class="active-account-chip">
                        <span class="chip-label">Cuenta origen:</span>
                        <strong class="chip-value chip-value-account"><c:out value="${cuenta}"/></strong>
                        <span class="chip-currency chip-currency-account"></span>
                    </div>
                    <label for="importe-retiro">Importe en la moneda de la cuenta</label>
                    <input id="importe-retiro" name="importe" inputmode="decimal" type="number" min="0.01" step="0.01" required placeholder="0.00">
                    <button type="submit">Confirmar retiro</button>
                </form>
            </section>

            <section aria-labelledby="transferencia-titulo">
                <h2 id="transferencia-titulo">Transferir</h2>
                <form action="${pageContext.request.contextPath}/transferencia" method="post">
                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="claveOperacion" value="<c:out value='${claveOperacion}'/>">
                    <input type="hidden" name="cuentaOrigen" class="input-active-account-origen" id="cuenta-origen" value="${cuenta}">
                    <div class="active-account-chip">
                        <span class="chip-label">Cuenta origen:</span>
                        <strong class="chip-value chip-value-account"><c:out value="${cuenta}"/></strong>
                        <span class="chip-currency chip-currency-account"></span>
                    </div>
                    <label for="cuenta-destino">Cuenta de destino · misma divisa</label>
                    <select id="cuenta-destino" name="cuentaDestino" data-selected="<c:out value='${cuentaDestino}'/>" required>
                        <option value="">Seleccione cuenta de destino</option>
                    </select>
                    <p id="resumen-transferencia" class="form-hint" role="status">Elige una cuenta de destino compatible para continuar.</p>
                    <label for="importe-transferencia">Importe a transferir</label>
                    <input id="importe-transferencia" name="importe" inputmode="decimal" type="number" min="0.01" max="9999999999.99" step="0.01" required placeholder="0.00">
                    <p class="form-hint">Verifica origen, destino y saldo antes de confirmar.</p>
                    <button type="submit">Confirmar transferencia</button>
                </form>
            </section>
        </div>

        <section class="section-movimientos" aria-labelledby="movimientos-titulo">
            <div class="movimientos-header">
                <div>
                    <p class="eyebrow">HISTORIAL EN TIEMPO REAL</p>
                    <h2 id="movimientos-titulo">Movimientos de la cuenta <span id="lbl-cuenta-movimientos"><c:out value="${cuenta}"/></span></h2>
                </div>
                <button type="button" id="btn-refrescar-movimientos" class="btn-refresh">↻ Actualizar movimientos</button>
            </div>
            <div class="tabla">
                <table>
                    <thead>
                        <tr>
                            <th scope="col">N.º</th>
                            <th scope="col">Fecha</th>
                            <th scope="col">Tipo</th>
                            <th scope="col">Acción</th>
                            <th scope="col">Importe</th>
                        </tr>
                    </thead>
                    <tbody id="cuerpo-movimientos">
                        <c:choose>
                            <c:when test="${not empty movimientos}">
                                <c:forEach var="m" items="${movimientos}">
                                    <tr>
                                        <td><c:out value="${m.numero}"/></td>
                                        <td><c:out value="${m.fecha}"/></td>
                                        <td><c:out value="${m.tipo}"/></td>
                                        <td><span class="badge ${m.accion eq 'INGRESO' ? 'badge-in' : 'badge-out'}"><c:out value="${m.accion}"/></span></td>
                                        <td><strong><c:out value="${m.importe}"/></strong></td>
                                    </tr>
                                </c:forEach>
                            </c:when>
                            <c:otherwise>
                                <tr class="empty-row"><td colspan="5" style="text-align:center; padding:18px; color:#667b8e;">No hay movimientos registrados para esta cuenta.</td></tr>
                            </c:otherwise>
                        </c:choose>
                    </tbody>
                </table>
            </div>
            <p id="estado-movimientos" class="form-hint"><c:out value="${not empty movimientos ? movimientos.size() : 0}"/> movimientos registrados.</p>
        </section>
    </div>

    <script src="${pageContext.request.contextPath}/assets/eureka.js" defer></script>
</main>
</body>
</html>
