<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Emisión de QR — EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading">
            <h1>Emisión de códigos QR</h1>
            <p>Solo administradores. Emita códigos QR para comercios y visualice la imagen.</p>
        </header>

        <c:if test="${not empty error}">
            <div class="alert alert-error" role="alert"><c:out value="${error}" /></div>
        </c:if>
        <c:if test="${not empty param.emitido}">
            <div class="alert alert-success" role="status">Código QR emitido correctamente. ID: <c:out value="${param.emitido}" /></div>
        </c:if>

        <section class="card">
            <h2>Comercios activos</h2>
            <c:choose>
                <c:when test="${empty comercios}">
                    <p class="muted">No hay comercios activos.</p>
                </c:when>
                <c:otherwise>
                    <div class="table-scroll" tabindex="0" role="region" aria-label="Comercios">
                    <table>
                        <thead><tr><th>ID</th><th>Nombre</th><th>RUC</th><th>Dirección</th><th>Acción</th></tr></thead>
                        <tbody>
                        <c:forEach var="c" items="${comercios}">
                            <tr>
                                <td><c:out value="${c.idEstablecimiento}" /></td>
                                <td><c:out value="${c.nombre}" /></td>
                                <td><c:out value="${c.ruc}" /></td>
                                <td class="wrap-cell"><c:out value="${c.direccion}" /></td>
                                <td>
                                    <form class="inline-form" method="POST" action="${pageContext.request.contextPath}/admin/qr/emitir">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                        <input type="hidden" name="idEstablecimiento" value="<c:out value='${c.idEstablecimiento}'/>">
                                        <button type="submit">Emitir QR</button>
                                    </form>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                    </div>
                </c:otherwise>
            </c:choose>
        </section>

        <section class="card" style="margin-top:16px;">
            <h2>Códigos QR activos</h2>
            <c:choose>
                <c:when test="${empty codigosQr}">
                    <p class="muted">No hay códigos QR activos.</p>
                </c:when>
                <c:otherwise>
                    <div class="table-scroll" tabindex="0" role="region" aria-label="Códigos QR">
                    <table>
                        <thead><tr><th>ID</th><th>Comercio</th><th>Token</th><th>Expira</th><th>Imagen</th></tr></thead>
                        <tbody>
                        <c:forEach var="q" items="${codigosQr}">
                            <tr>
                                <td><c:out value="${q.idQr}" /></td>
                                <td><c:out value="${q.comercio.nombre}" /></td>
                                <td style="font-size:12px;word-break:break-all;"><c:out value="${q.token}" /></td>
                                <td><c:out value="${q.fechaExpiracion}" /></td>
                                <td>
                                    <details>
                                        <summary>Ver QR</summary>
                                        <img src="${pageContext.request.contextPath}/admin/qr/imagen?idQr=${q.idQr}" alt="QR ${q.idQr}" style="max-width:220px;margin-top:8px;border:1px solid #ddd;border-radius:8px;"/>
                                    </details>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                    </div>
                </c:otherwise>
            </c:choose>
        </section>
    </main>
</div>
</body>
</html>
