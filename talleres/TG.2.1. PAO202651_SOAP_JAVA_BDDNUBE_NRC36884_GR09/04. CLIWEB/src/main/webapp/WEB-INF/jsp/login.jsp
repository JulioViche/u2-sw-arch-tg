<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Acceso | EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/eureka.css?v=20261103">
    <style>
        *, *::before, *::after {
            box-sizing: border-box;
        }
        html, body {
            margin: 0;
            padding: 0;
            width: 100%;
            height: 100%;
        }
        body {
            min-height: 100vh;
            display: flex;
            align-items: center;
            justify-content: center;
            font-family: "Segoe UI", -apple-system, BlinkMacSystemFont, Roboto, Arial, sans-serif;
            background: radial-gradient(circle at 85% 15%, rgba(255, 255, 255, 0.08) 0%, transparent 45%),
                        linear-gradient(135deg, #091F44 0%, #0D4760 50%, #0F7D91 100%) !important;
            padding: 20px;
        }
        .login-card {
            width: 400px;
            max-width: 100%;
            margin: auto;
            padding: 38px 34px 28px;
            background: #FFFFFF;
            border: 1px solid #DAE4EE;
            border-radius: 18px;
            box-shadow: 0 24px 64px rgba(4, 15, 30, 0.38), 0 4px 16px rgba(4, 15, 30, 0.1);
        }
        .login-brand {
            text-align: center;
            margin-bottom: 24px;
        }
        .login-badge {
            display: inline-flex;
            align-items: center;
            justify-content: center;
            width: 48px;
            height: 48px;
            margin: 0 auto 12px;
            border-radius: 12px;
            background: #143B60;
            color: #FFFFFF;
            font-size: 19px;
            font-weight: 800;
            letter-spacing: -0.05em;
        }
        .login-title {
            margin: 0;
            color: #143B60;
            font-size: 26px;
            font-weight: 800;
            letter-spacing: -0.02em;
            text-align: center;
        }
        .login-subtitle {
            margin: 6px 0 0;
            color: #667B8E;
            font-size: 13px;
            text-align: center;
        }
        .login-form {
            display: grid;
            gap: 16px;
            margin-top: 18px;
        }
        .login-field {
            display: grid;
            gap: 6px;
            text-align: left;
        }
        .login-label {
            color: #17324D;
            font-size: 13px;
            font-weight: 650;
            margin: 0;
            display: block;
            text-align: left;
        }
        .login-input {
            width: 100%;
            height: 44px;
            min-height: 44px;
            padding: 0 14px;
            border: 1px solid #DAE4EE;
            border-radius: 8px;
            font-size: 14px;
            color: #17324D;
            background: #FFFFFF;
            transition: border-color 0.2s, box-shadow 0.2s;
        }
        .login-input:focus {
            outline: none;
            border-color: #087F7B;
            box-shadow: 0 0 0 3px rgba(8, 127, 123, 0.20);
        }
        .login-btn {
            width: 100%;
            height: 46px;
            min-height: 46px;
            margin-top: 6px;
            background: #143B60;
            color: #FFFFFF;
            border: none;
            border-radius: 8px;
            font-size: 14px;
            font-weight: 700;
            cursor: pointer;
            transition: background 0.2s, transform 0.1s;
        }
        .login-btn:hover {
            background: #1E4B73;
        }
        .login-btn:active {
            transform: scale(0.99);
        }
        .login-security {
            margin-top: 22px;
            padding-top: 16px;
            border-top: 1px solid #EEF3F7;
            text-align: center;
            color: #667B8E;
            font-size: 12px;
            letter-spacing: 0.01em;
        }
        .login-hero {
            display: block;
            width: 100%;
            height: 142px;
            margin: 0 0 20px;
            border-radius: 12px;
            object-fit: cover;
            object-position: 72% center;
            box-shadow: 0 10px 24px rgba(16, 47, 79, .14);
        }
        .alert.error {
            margin: 12px 0 0;
            padding: 10px 14px;
            font-size: 13px;
            border-radius: 8px;
            text-align: center;
            color: #842D3C;
            background: #FFF0F1;
            border: 1px solid #F0CBD0;
        }
    </style>
</head>
<body class="login-body">
<div class="login-card">
    <img class="login-hero" src="${pageContext.request.contextPath}/assets/login-hero.png" alt="EurekaBank">
    <div class="login-brand">
        <div class="login-badge" aria-hidden="true">EB</div>
        <h1 class="login-title">EUREKABANK</h1>
        <p class="login-subtitle">Banca personal · acceso seguro</p>
    </div>
    <c:if test="${not empty error}">
        <p class="alert error" role="alert"><c:out value="${error}"/></p>
    </c:if>
    <form action="${pageContext.request.contextPath}/login" method="post" class="login-form">
        <input type="hidden" name="_csrf" value="${csrf}">
        <div class="login-field">
            <label class="login-label" for="usuario">Usuario</label>
            <input id="usuario" name="usuario" class="login-input" autocomplete="username" maxlength="30" required autofocus>
        </div>
        <div class="login-field">
            <label class="login-label" for="contrasena">Contraseña</label>
            <input id="contrasena" name="contrasena" class="login-input" type="password" autocomplete="current-password" required>
        </div>
        <button type="submit" class="login-btn">Iniciar sesión</button>
    </form>
    <div class="login-security">
        🔒 Conexión segura · Cifrado bancario
    </div>
</div>
</body>
</html>
