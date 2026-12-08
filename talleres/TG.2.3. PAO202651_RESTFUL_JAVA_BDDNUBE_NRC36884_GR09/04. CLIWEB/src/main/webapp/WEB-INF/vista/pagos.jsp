<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!doctype html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Pagos QR | EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/eureka.css">
</head>
<body>
<%@ include file="encabezado.jspf" %>
<main>
    <c:if test="${not empty mensaje}"><p class="status ${error ? 'error' : ''}" role="status"><c:out value="${mensaje}"/></p></c:if>
    <div class="grid">
        <section aria-labelledby="pagar-titulo">
            <h2 id="pagar-titulo">Pagar con código QR</h2>
            <form action="${pageContext.request.contextPath}/pagos/consultar" method="post" enctype="multipart/form-data">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <div id="lector-qr" style="max-width:340px"></div>
                <button type="button" id="btn-camara" class="button-quiet">Escanear con la cámara</button>
                <label for="contenido">Contenido del QR</label>
                <input id="contenido" name="contenido" placeholder="EUREKABANK|PAY|…" autocomplete="off">
                <label for="imagen">…o suba una imagen del QR</label>
                <input id="imagen" name="imagen" type="file" accept="image/png,image/jpeg">
                <p class="form-hint">El servidor valida el código y muestra el comercio antes de cobrar.</p>
                <button type="submit">Continuar</button>
            </form>
        </section>
        <section aria-labelledby="historial-titulo">
            <h2 id="historial-titulo">Historial de pagos</h2>
            <div class="tabla">
                <table>
                    <thead><tr><th>Fecha</th><th>Comercio</th><th>Cuenta</th><th class="number">Importe</th><th>Estado</th><th></th></tr></thead>
                    <tbody>
                    <c:if test="${empty pagos}"><tr><td colspan="6" class="empty">Sin pagos QR registrados.</td></tr></c:if>
                    <c:forEach var="p" items="${pagos}">
                        <tr>
                            <td><c:out value="${fn:replace(fn:substring(p.fechaPago, 0, 16), 'T', ' ')}"/></td>
                            <td><c:out value="${p.comercio.nombre}"/></td>
                            <td><c:out value="${p.numeroCuenta}"/></td>
                            <td class="number"><fmt:formatNumber value="${p.importe}" minFractionDigits="2" maxFractionDigits="2"/> <c:out value="${p.moneda}"/></td>
                            <td><c:out value="${p.estado}"/></td>
                            <td>
                                <c:if test="${p.estado eq 'CONFIRMADO'}">
                                    <form action="${pageContext.request.contextPath}/pagos/anular" method="post" onsubmit="return confirm('¿Anular este pago?')">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                        <input type="hidden" name="referencia" value="<c:out value='${p.referencia}'/>">
                                        <button type="submit" class="button-quiet" style="margin:0;min-height:34px">Anular</button>
                                    </form>
                                </c:if>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </section>
    </div>
</main>
<script src="https://unpkg.com/html5-qrcode@2.3.8/html5-qrcode.min.js"></script>
<script>
document.getElementById('btn-camara').addEventListener('click', () => {
    const lector = new Html5Qrcode('lector-qr');
    lector.start({ facingMode: 'environment' }, { fps: 10, qrbox: 220 }, texto => {
        document.getElementById('contenido').value = texto;
        lector.stop();
        document.getElementById('contenido').form.submit();
    }).catch(() => alert('No se pudo abrir la cámara. Suba una imagen o escriba el código.'));
});
</script>
</body>
</html>
