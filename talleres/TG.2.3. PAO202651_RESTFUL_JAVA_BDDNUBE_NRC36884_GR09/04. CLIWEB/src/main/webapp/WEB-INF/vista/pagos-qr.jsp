<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Pagos QR · EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
    <script src="https://unpkg.com/html5-qrcode@2.3.8/html5-qrcode.min.js"></script>
</head>
<body>
<div class="app-shell">
    <%@ include file="fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading">
            <h1>Pagos QR</h1>
            <p>Escanea o elige el código del establecimiento, revisa los datos y confirma el pago.</p>
        </header>

        <c:if test="${not empty mensaje}">
            <div class="alert ${error ? 'alert-error' : 'alert-success'}" role="${error ? 'alert' : 'status'}"><c:out value="${mensaje}" /></div>
        </c:if>

        <div class="content-grid">
            <section class="card">
                <span class="icon-tile qr-method-icon" aria-hidden="true"><svg class="icon"><use href="${icons}#qr" /></svg></span>
                <h2>Escanear código QR</h2>
                <p class="muted">Usa la cámara o selecciona una imagen del código QR.</p>
                <div id="reader" class="qr-reader"></div>
                <p id="mensajeEscaner" class="muted" role="status"></p>
            </section>

            <section class="card">
                <span class="icon-tile qr-method-icon" aria-hidden="true"><svg class="icon"><use href="${icons}#historial" /></svg></span>
                <h2>Confirmar pago</h2>
                <form method="POST" action="${base}/pagos-qr">
                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="claveIdempotencia" value="<c:out value='${claveIdempotencia}'/>">
                    <label for="cuentaOrigen">Cuenta de origen</label>
                    <select id="cuentaOrigen" name="cuentaOrigen" required>
                        <c:forEach var="c" items="${cuentas}">
                            <option value="${c.numero}"><c:out value="${c.numero}" /> · <c:out value="${c.nombreMoneda}" /> · <c:out value="${c.simbolo}" /> <c:out value="${c.saldoFormateado}" /></option>
                        </c:forEach>
                    </select>
                    <label for="tokenQr">Código del establecimiento</label>
                    <input type="text" id="tokenQr" name="tokenQr" required autocomplete="off" autocapitalize="none" spellcheck="false"
                           placeholder="a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0"
                           value="<c:out value='${not empty param.tokenQr ? param.tokenQr : (not empty establecimientos ? establecimientos[0].tokenQr() : "")}'/>">
                    <c:choose>
                    <c:when test="${not empty solicitud}">
                        <%-- Cobro con QR dinámico: el importe lo fija el comercio en el servidor y no se puede cambiar. --%>
                        <div class="alert ${solicitud.vigente eq 'true' ? 'alert-success' : 'alert-error'}" role="status">
                            <strong><c:out value="${solicitud.establecimiento}" /></strong> · RUC <c:out value="${solicitud.ruc}" /><br>
                            Importe: <strong><c:out value="${solicitud.moneda}" /> <c:out value="${solicitud.importe}" /></strong><br>
                            <c:choose>
                                <c:when test="${solicitud.pagada eq 'true'}">Este cobro ya fue pagado.</c:when>
                                <c:when test="${solicitud.vigente ne 'true'}">Este cobro venció; pida al comercio un código nuevo.</c:when>
                                <c:otherwise>Vence: <c:out value="${fn:replace(solicitud.expira, 'T', ' ')}" /></c:otherwise>
                            </c:choose>
                        </div>
                        <label for="importe">Importe a pagar</label>
                        <input type="text" id="importe" name="importe" readonly value="<c:out value='${solicitud.importe}'/>">
                    </c:when>
                    <c:otherwise>
                        <label for="importe">Importe a pagar</label>
                        <input type="number" id="importe" name="importe" min="0.01" step="0.01" inputmode="decimal" required placeholder="25.00">
                    </c:otherwise>
                    </c:choose>
                    <div class="form-actions">
                        <button type="submit">Confirmar pago QR</button>
                    </div>
                </form>
            </section>
        </div>

        <section aria-labelledby="tituloComercios">
            <header class="section-heading"><h2 id="tituloComercios">Establecimientos afiliados</h2></header>
            <div class="account-grid">
                <c:forEach var="e" items="${establecimientos}">
                    <article class="account-card">
                        <div class="account-top">
                            <span class="icon-tile" aria-hidden="true"><svg class="icon"><use href="${icons}#qr" /></svg></span>
                            <span class="badge badge-ok"><c:out value="${e.estado()}" default="ACTIVO" /></span>
                        </div>
                        <h3><c:out value="${e.nombre()}" /></h3>
                        <p class="account-number">RUC <c:out value="${e.ruc()}" /></p>
                        <p class="muted"><c:out value="${e.direccion()}" /></p>
                        <img src="${base}/qr-imagen?tokenQr=<c:out value='${e.tokenQr()}'/>" alt="Código QR de <c:out value='${e.nombre()}'/>"
                             width="140" height="140" style="align-self:center;border-radius:12px;border:1px solid var(--line);margin-bottom:12px;">
                        <button type="button" class="btn-secondary" data-token="<c:out value='${e.tokenQr()}'/>">Usar este QR</button>
                        <c:url var="urlDescarga" value="/qr-imagen"><c:param name="tokenQr" value="${e.tokenQr()}"/><c:param name="nombre" value="${e.nombre()}"/><c:param name="descargar" value="1"/></c:url>
                        <a class="btn btn-secondary" href="${urlDescarga}" download style="margin-top:8px;text-align:center;">Descargar QR</a>
                    </article>
                </c:forEach>
            </div>
        </section>

        <section class="card" id="historial" aria-labelledby="tituloHistorial" style="margin-top:22px;">
            <h2 id="tituloHistorial">Historial de pagos QR</h2>
            <c:choose>
            <c:when test="${empty pagos}">
                <p class="muted">Cuando hagas un pago QR, podrás consultarlo aquí.</p>
            </c:when>
            <c:otherwise>
            <div class="table-scroll" tabindex="0" role="region" aria-labelledby="tituloHistorial">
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
                        <td><code><c:out value="${p.referencia()}" /></code></td>
                        <td class="wrap-cell"><c:out value="${p.establecimiento()}" /></td>
                        <td><c:out value="${p.cuentaOrigen()}" /></td>
                        <td><c:out value="${p.importe()}" /></td>
                        <td><c:out value="${p.moneda()}" /></td>
                        <td><c:out value="${p.fecha()}" /></td>
                        <td><span class="badge ${p.estado() eq 'PAGADO' ? 'badge-ok' : 'badge-warn'}"><c:out value="${p.estado()}" /></span></td>
                        <td>
                            <a class="btn btn-secondary" href="${base}/comprobante?ref=<c:out value='${p.referencia()}'/>">Comprobante</a>
                            <c:if test="${p.estado() eq 'PAGADO'}">
                                <form class="inline-form" method="POST" action="${base}/pagos-qr">
                                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                    <input type="hidden" name="accion" value="anular">
                                    <input type="hidden" name="referencia" value="<c:out value='${p.referencia()}'/>">
                                    <button type="submit" class="btn-danger"
                                            onclick="return confirm('¿Desea anular este pago y revertir el monto?');">Anular</button>
                                </form>
                            </c:if>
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

<script>
const campoToken = document.getElementById('tokenQr');
function usarCodigo(texto) {
    const codigo = (texto || '').trim().replace(/^EUREKABANK\|PAY\|/, '');
    // Cobro dinámico (64 hex): se recarga para que el servidor muestre comercio, importe y vigencia.
    if (/^[0-9a-f]{64}$/i.test(codigo)) { location.search = '?tokenQr=' + encodeURIComponent(codigo); return; }
    campoToken.value = codigo;
    const importe = document.getElementById('importe');
    if (importe.readOnly) { location.search = '?tokenQr=' + encodeURIComponent(codigo); return; }
    importe.focus();
}
campoToken.addEventListener('change', () => usarCodigo(campoToken.value));
document.querySelectorAll('[data-token]').forEach(boton =>
    boton.addEventListener('click', () => usarCodigo(boton.dataset.token)));

if (typeof Html5QrcodeScanner !== 'undefined') {
    const scanner = new Html5QrcodeScanner('reader', {
        fps: 10,
        qrbox: (width, height) => {
            const side = Math.floor(Math.min(width, height, 334) * 0.75);
            return { width: side, height: side };
        }
    });
    scanner.render((decodedText) => {
        scanner.clear().catch(() => {});
        usarCodigo(decodedText);
        document.getElementById('mensajeEscaner').textContent = 'Código leído. Ingresa el importe y confirma el pago.';
    }, () => {});
} else {
    document.getElementById('mensajeEscaner').textContent = 'No se pudo cargar el lector. Elige un establecimiento o ingresa el código.';
}
</script>
</body>
</html>
