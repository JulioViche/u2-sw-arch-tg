<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Pagos QR - EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
    <script src="https://unpkg.com/html5-qrcode@2.3.8/html5-qrcode.min.js"></script>
</head>
<body>
<div class="app-shell">
    <%@ include file="/WEB-INF/views/fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading">
            <h1>Pagos QR</h1>
            <p>Busca el establecimiento, revisa los datos y confirma el pago.</p>
        </header>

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
            <form id="formManual">
                <label for="tokenManual">Código del establecimiento</label>
                <input type="text" id="tokenManual" aria-describedby="ayudaToken" autocomplete="off" autocapitalize="none" spellcheck="false" required>
                <button type="submit">Buscar establecimiento</button>
            </form>
        </section>
        </div>
        <p id="mensaje" class="alert alert-error" role="alert" hidden></p>

        <c:if test="${sessionScope.rol == 'ADMIN' && not empty establecimientos}">
            <section class="card">
                <h2>Emitir código QR</h2>
                <form class="stack-form" method="post" action="${base}/pago-qr">
                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                    <label for="idEstablecimiento">Establecimiento</label>
                    <select name="idEstablecimiento" id="idEstablecimiento" required>
                        <c:forEach var="comercio" items="${establecimientos}">
                            <option value="${comercio.idEstablecimiento}"><c:out value="${comercio.nombre}" /></option>
                        </c:forEach>
                    </select>
                    <button type="submit">Emitir código</button>
                </form>
            </section>
        </c:if>

        <c:if test="${sessionScope.rol == 'ADMIN' && not empty qrsActivos}">
            <section class="card">
                <h2 id="tituloCodigos">Códigos QR activos</h2>
                <div class="table-scroll" tabindex="0" role="region" aria-labelledby="tituloCodigos">
                <table>
                    <thead>
                    <tr>
                        <th>ID</th>
                        <th>Establecimiento</th>
                        <th>Token</th>
                        <th>Imagen PNG</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="qr" items="${qrsActivos}">
                        <tr>
                            <td><c:out value="${qr.idQR}" /></td>
                            <td><c:out value="${qr.establecimiento.nombre}" /></td>
                            <td><code><c:out value="${qr.token}" /></code></td>
                            <td>
                                <a class="btn btn-secondary" target="_blank" rel="noopener"
                                   href="${pageContext.request.contextPath}/qr/imagen?id=${qr.idQR}">
                                    Ver QR
                                </a>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
                </div>
            </section>
        </c:if>
    </main>
</div>

<script>
const baseUrl = "${pageContext.request.contextPath}";

function mostrarErrorQR(texto) {
    const msg = document.getElementById("mensaje");
    msg.textContent = texto;
    msg.hidden = false;
}

function procesarQR(contenido) {
    const limpio = (contenido || "").trim();
    const partes = limpio.split("|");
    if (partes.length !== 3 || partes[0] !== "EUREKABANK" || partes[1] !== "PAY" || !partes[2].trim()) {
        mostrarErrorQR("Código QR no válido para EurekaBank.");
        return;
    }
    const token = partes[2].trim();
    window.location.href = baseUrl + "/pago/qr?token=" + encodeURIComponent(token);
}

if (typeof Html5QrcodeScanner !== "undefined") {
    const scanner = new Html5QrcodeScanner("reader", {
        fps: 10,
        qrbox: (width, height) => {
            const side = Math.floor(Math.min(width, height, 334) * 0.75);
            return { width: side, height: side };
        }
    });
    scanner.render(
        (decodedText) => {
            procesarQR(decodedText);
        },
        () => {}
    );
} else {
    document.getElementById("mensajeEscaner").textContent = "No se pudo cargar el lector. Ingresa el código para continuar.";
}

document.getElementById("formManual").addEventListener("submit", function (e) {
    e.preventDefault();
    const entrada = document.getElementById("tokenManual").value.trim();
    if (entrada.startsWith("EUREKABANK|PAY|")) {
        procesarQR(entrada);
    } else {
        procesarQR("EUREKABANK|PAY|" + entrada);
    }
});
</script>
</body>
</html>
