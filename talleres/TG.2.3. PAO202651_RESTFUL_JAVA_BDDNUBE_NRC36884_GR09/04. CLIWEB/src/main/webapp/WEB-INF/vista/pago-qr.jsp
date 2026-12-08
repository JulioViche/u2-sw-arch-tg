<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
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
            <p>Busca el establecimiento, revisa los datos y confirma el pago.</p>
        </header>

        <c:if test="${not empty error}">
            <div class="alert alert-error" role="alert"><c:out value="${error}" /></div>
        </c:if>

        <form id="formQr" method="POST" action="${base}/pagos/consultar" enctype="multipart/form-data">
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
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
                    <h2>Ingresar código</h2>
                    <p class="muted" id="ayudaToken">Puedes pegar un UUID o un código que empiece por EUREKABANK|PAY|.</p>
                    <label for="contenido">Código del establecimiento</label>
                    <input type="text" id="contenido" name="contenido" aria-describedby="ayudaToken" autocomplete="off" autocapitalize="none" spellcheck="false">
                    <label for="imagen">…o sube una imagen del QR</label>
                    <input type="file" id="imagen" name="imagen" accept="image/png,image/jpeg">
                    <div class="form-actions">
                        <button type="submit">Buscar establecimiento</button>
                    </div>
                </section>
            </div>
        </form>

        <section class="card">
            <h2>Historial reciente</h2>
            <p class="muted">Consulta todos tus pagos, comprobantes y anulaciones.</p>
            <a class="btn btn-secondary" href="${base}/pagos/historial">Ver historial de pagos <svg class="icon" aria-hidden="true"><use href="${icons}#flecha" /></svg></a>
        </section>
    </main>
</div>

<script>
const formulario = document.getElementById('formQr');
const campoContenido = document.getElementById('contenido');

function enviarCodigo(texto) {
    campoContenido.value = (texto || '').trim();
    if (!campoContenido.value) return;
    formulario.requestSubmit();
}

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
        enviarCodigo(decodedText);
    }, () => {});
} else {
    document.getElementById('mensajeEscaner').textContent = 'No se pudo cargar el lector. Ingresa el código para continuar.';
}
</script>
</body>
</html>
