<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Pagos con QR | EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/eureka.css">
    <script src="https://unpkg.com/html5-qrcode@2.3.8/html5-qrcode.min.js"></script>
</head>
<body>
<header>
    <h1>EUREKABANK</h1>
    <nav style="display:flex;flex-wrap:wrap;gap:10px;align-items:center;">
        <a href="${pageContext.request.contextPath}/inicio" style="color:white;text-decoration:none;font-weight:600;padding:6px 10px;border-radius:6px;">Cuentas</a>
        <a href="${pageContext.request.contextPath}/conversion" style="color:white;text-decoration:none;font-weight:600;padding:6px 10px;border-radius:6px;">Conversión</a>
        <a href="${pageContext.request.contextPath}/pagos-qr" style="color:white;text-decoration:none;font-weight:700;padding:6px 10px;border-radius:6px;background:rgba(255,255,255,0.16);">Pagos QR</a>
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

    <div class="grid">
        <section class="panel" style="margin-top:0;">
            <p class="eyebrow">MÓDULO DE PAGOS QR</p>
            <h2>Pagar a establecimiento</h2>
            <form action="${pageContext.request.contextPath}/pagos-qr" method="post">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="claveIdempotencia" value="${claveIdempotencia}">

                <label for="cuentaOrigen">Cuenta origen</label>
                <select id="cuentaOrigen" name="cuentaOrigen" required>
                    <c:forEach var="c" items="${cuentas}">
                        <option value="${c.numero()}">${c.numero()} — ${c.nombreMoneda()} (${c.simbolo()} ${c.saldoFormateado()})</option>
                    </c:forEach>
                </select>

                <label for="tokenQr">Token o contenido QR</label>
                <input id="tokenQr" name="tokenQr" type="text" required placeholder="a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0"
                       value="<c:out value='${not empty establecimientos ? establecimientos[0].tokenQr() : ""}'/>">

                <label for="importe">Importe a pagar</label>
                <input id="importe" name="importe" type="number" step="0.01" min="0.01" required placeholder="25.00">

                <button type="submit">Confirmar pago QR</button>
            </form>

            <div style="margin-top:18px;">
                <button type="button" class="quiet" id="btn-escanear-qr">Escanear QR con cámara</button>
                <div id="qr-reader" style="margin-top:12px;max-width:340px;"></div>
            </div>
        </section>

        <section class="panel" style="margin-top:0;">
            <p class="eyebrow">COMERCIOS AFILIADOS (ZXING)</p>
            <h2>Códigos QR disponibles</h2>
            <c:forEach var="e" items="${establecimientos}">
                <div style="display:flex;gap:16px;align-items:center;padding:12px;border:1px solid var(--line);border-radius:12px;margin-bottom:12px;">
                    <img src="${pageContext.request.contextPath}/qr-imagen?tokenQr=${e.tokenQr()}"
                         alt="QR de ${e.nombre()}" width="120" height="120" style="border-radius:8px;border:1px solid var(--line);">
                    <div>
                        <strong><c:out value="${e.nombre()}"/></strong>
                        <p class="form-hint">RUC: <c:out value="${e.ruc()}"/></p>
                        <p class="form-hint"><c:out value="${e.direccion()}"/></p>
                        <p class="form-hint">Token: <code><c:out value="${e.tokenQr()}"/></code></p>
                        <button type="button" class="quiet" style="margin-top:8px;"
                                onclick="document.getElementById('tokenQr').value='${e.tokenQr()}';">Usar este QR</button>
                    </div>
                </div>
            </c:forEach>
        </section>
    </div>

    <section class="tabla">
        <table>
            <caption>Historial de pagos QR</caption>
            <thead>
                <tr>
                    <th>Referencia</th>
                    <th>Comercio</th>
                    <th>Cuenta origen</th>
                    <th class="number">Importe</th>
                    <th>Estado</th>
                    <th>Fecha</th>
                    <th>Acción</th>
                </tr>
            </thead>
            <tbody>
                <c:forEach var="p" items="${pagos}">
                    <tr>
                        <td><strong><c:out value="${p.referencia()}"/></strong></td>
                        <td><c:out value="${p.establecimiento()}"/></td>
                        <td><c:out value="${p.cuentaOrigen()}"/></td>
                        <td class="number"><c:out value="${p.importe()}"/> <c:out value="${p.moneda()}"/></td>
                        <td><c:out value="${p.estado()}"/></td>
                        <td><c:out value="${p.fecha()}"/></td>
                        <td>
                            <c:if test="${p.estado() eq 'PAGADO'}">
                                <form action="${pageContext.request.contextPath}/pagos-qr" method="post" style="margin:0;">
                                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                                    <input type="hidden" name="accion" value="anular">
                                    <input type="hidden" name="referencia" value="${p.referencia()}">
                                    <button type="submit" class="quiet" style="min-height:34px;padding:0 10px;">Anular</button>
                                </form>
                            </c:if>
                        </td>
                    </tr>
                </c:forEach>
                <c:if test="${empty pagos}">
                    <tr><td colspan="7" class="empty">Aún no registras pagos mediante códigos QR.</td></tr>
                </c:if>
            </tbody>
        </table>
    </section>
</main>
<script>
document.getElementById('btn-escanear-qr')?.addEventListener('click', () => {
    if (typeof Html5Qrcode === 'undefined') return;
    const scanner = new Html5Qrcode('qr-reader');
    scanner.start({ facingMode: 'environment' }, { fps: 10, qrbox: 220 }, (decodedText) => {
        document.getElementById('tokenQr').value = decodedText;
        scanner.stop().catch(() => {});
    }, () => {}).catch(() => {
        document.getElementById('qr-reader').textContent = 'No se detectó cámara disponible. Ingresa el token manualmente.';
    });
});
</script>
</body>
</html>
