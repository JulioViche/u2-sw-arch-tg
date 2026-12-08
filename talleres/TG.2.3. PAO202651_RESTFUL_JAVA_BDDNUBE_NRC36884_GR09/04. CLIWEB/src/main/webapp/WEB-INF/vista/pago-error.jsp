<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Error en pago QR · EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading"><h1>No se pudo completar el pago QR</h1></header>

        <section class="card">
            <div class="alert alert-error" role="alert">
                <c:out value="${mensajeError}" default="Ocurrió un error al procesar la operación." />
            </div>
            <div class="form-actions">
                <a class="btn" href="${base}/pago-qr">Volver a pagos QR</a>
                <a class="btn btn-secondary" href="${base}/inicio">Ir a inicio</a>
            </div>
        </section>
    </main>
</div>
</body>
</html>
