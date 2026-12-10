<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Mi perfil · EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading"><h1>Mi perfil</h1></header>

        <c:if test="${not empty mensaje}">
            <div class="alert alert-error" role="alert"><c:out value="${mensaje}" /></div>
        </c:if>

        <section class="card">
            <h2>Datos del titular</h2>
            <dl class="details-list">
                <div><dt>Usuario de acceso</dt><dd><c:out value="${usuario}" /></dd></div>
                <div><dt>Identificación</dt><dd><c:out value="${empty perfil_identificacion ? '-' : perfil_identificacion}" /></dd></div>
                <div><dt>Nombre</dt><dd><c:out value="${empty perfil_nombre ? '-' : perfil_nombre}" /></dd></div>
                <div><dt>Correo</dt><dd><c:out value="${empty perfil_correo ? '-' : perfil_correo}" /></dd></div>
                <div><dt>Teléfono</dt><dd><c:out value="${empty perfil_telefono ? '-' : perfil_telefono}" /></dd></div>
                <div><dt>Ciudad</dt><dd><c:out value="${empty perfil_ciudad ? '-' : perfil_ciudad}" /></dd></div>
                <div><dt>Dirección</dt><dd><c:out value="${empty perfil_direccion ? '-' : perfil_direccion}" /></dd></div>
                <div><dt>Rol</dt><dd><c:out value="${empty perfil_rol ? '-' : perfil_rol}" /></dd></div>
                <div><dt>Cuentas activas</dt><dd><c:out value="${empty cuentas ? 0 : cuentas.size()}" /></dd></div>
            </dl>
            <p class="muted">Datos personales consultados en tiempo real desde el servidor de EurekaBank.</p>
        </section>
    </main>
</div>
</body>
</html>
