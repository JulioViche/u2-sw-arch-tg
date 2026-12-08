<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Mi perfil - EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="/WEB-INF/views/fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading"><h1>Mi perfil</h1></header>

        <section class="card">
            <h2>Datos del titular</h2>
            <dl class="details-list">
                <div><dt>Nombre completo</dt><dd><c:out value="${cliente.nombreCompleto}" /></dd></div>
                <div><dt>Identificación</dt><dd><c:out value="${cliente.identificacion}" /></dd></div>
                <div><dt>Correo electrónico</dt><dd><c:out value="${cliente.correo}" /></dd></div>
                <div><dt>Teléfono</dt><dd><c:out value="${cliente.telefono}" /></dd></div>
                <div><dt>Usuario de acceso</dt><dd><c:out value="${sessionScope.username}" /></dd></div>
                <div><dt>Rol</dt><dd><c:out value="${sessionScope.rol}" /></dd></div>
            </dl>
        </section>
    </main>
</div>
</body>
</html>
