<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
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
            <p>Consulta tus cuentas, paga con QR, convierte divisas y encuentra agencias.</p>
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
        <c:if test="${param.expirada == '1'}">
            <div class="alert alert-info" role="status">Tu sesión expiró. Vuelve a iniciar sesión.</div>
        </c:if>
        <c:if test="${param.logout == '1'}">
            <div class="alert alert-info" role="status">Sesión cerrada correctamente.</div>
        </c:if>

        <form method="POST" action="${pageContext.request.contextPath}/login">
            <div class="field">
                <label for="usuario">Usuario</label>
                <input type="text" id="usuario" name="usuario" required autocomplete="username" autocapitalize="none" spellcheck="false" maxlength="30" autofocus>
            </div>
            <div class="field">
                <label for="contrasena">Contraseña</label>
                <div class="password-field">
                    <input type="password" id="contrasena" name="contrasena" required autocomplete="current-password">
                    <button class="icon-button" type="button" data-password-toggle aria-controls="contrasena" aria-label="Mostrar contraseña" hidden>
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
