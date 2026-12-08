<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Mi perfil — EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading"><h1>Mi perfil</h1></header>

        <section class="card">
            <h2>Datos del titular</h2>
            <dl class="details-list">
                <div><dt>Usuario de acceso</dt><dd><c:out value="${usuario}" /></dd></div>
                <div><dt>Identificación</dt><dd><c:out value="${perfilIdentificacion}" default="-" /></dd></div>
                <div><dt>Nombre</dt><dd><c:out value="${perfilNombre}" default="-" /></dd></div>
                <div><dt>Correo</dt><dd><c:out value="${perfilCorreo}" default="-" /></dd></div>
                <div><dt>Teléfono</dt><dd><c:out value="${perfilTelefono}" default="-" /></dd></div>
                <div><dt>Rol</dt><dd><c:out value="${rol}" default="-" /></dd></div>
                <div><dt>Cuentas activas</dt><dd><c:out value="${empty cuentas ? 0 : cuentas.size()}" /></dd></div>
            </dl>
            <p class="muted">Datos personales consultados en tiempo real desde el servidor central de EurekaBank.</p>
        </section>
    </main>
</div>
</body>
</html>
