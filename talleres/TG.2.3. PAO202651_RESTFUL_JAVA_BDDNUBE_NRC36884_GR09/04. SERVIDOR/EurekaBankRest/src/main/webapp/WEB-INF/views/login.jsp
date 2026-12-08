<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Iniciar sesión · EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
    <script src="${pageContext.request.contextPath}/js/app.js" defer></script>
</head>
<body class="login-page">
<c:set var="icons" value="${pageContext.request.contextPath}/img/iconos.svg" />
<main class="login-layout">
    <div class="login-art">
        <div class="brand">
            <span class="brand-mark"><svg class="icon" aria-hidden="true"><use href="${icons}#marca" /></svg></span>
            EurekaBank
        </div>
        <div class="login-art-copy">
            <p class="login-display">Tu banca digital</p>
            <p>Consulta tus cuentas, haz pagos QR y revisa tus movimientos.</p>
        </div>
    </div>

    <section class="login-container" aria-labelledby="tituloAcceso">
        <header class="page-heading">
            <h1 id="tituloAcceso">Inicia sesión</h1>
            <p>Ingresa tus credenciales de EurekaBank.</p>
        </header>

        <c:if test="${not empty error}">
            <div class="alert alert-error" role="alert"><c:out value="${error}" /></div>
        </c:if>
        <c:if test="${param.logout == '1'}">
            <div class="alert alert-info" role="status">Sesión cerrada correctamente.</div>
        </c:if>

        <form method="POST" action="${pageContext.request.contextPath}/login">
            <div class="field">
                <label for="username">Usuario</label>
                <input type="text" id="username" name="username" required autocomplete="username" autocapitalize="none" spellcheck="false">
            </div>
            <div class="field">
                <label for="password">Contraseña</label>
                <div class="password-field">
                    <input type="password" id="password" name="password" required autocomplete="current-password">
                    <button class="icon-button" type="button" data-password-toggle aria-controls="password" aria-label="Mostrar contraseña" hidden>
                        <svg class="icon" aria-hidden="true"><use href="${icons}#ojo" /></svg>
                    </button>
                </div>
            </div>
            <button class="login-submit" type="submit">Iniciar sesión <svg class="icon" aria-hidden="true"><use href="${icons}#flecha" /></svg></button>
        </form>
    </section>
</main>
</body>
</html>
