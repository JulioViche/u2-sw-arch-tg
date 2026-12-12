<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Administración QR · EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading">
            <h1>Administración de comercios y códigos QR</h1>
            <p>Solo administradores. Registre comercios y emita códigos QR nuevos; el código anterior del comercio queda inactivo.</p>
        </header>

        <c:if test="${not empty error}">
            <div class="alert alert-error" role="alert"><c:out value="${error}" /></div>
        </c:if>
        <c:if test="${not empty param.emitido}">
            <div class="alert alert-success" role="status">Código QR emitido correctamente. ID: <c:out value="${param.emitido}" /></div>
        </c:if>

        <c:if test="${not empty param.registrado}">
            <div class="alert alert-success" role="status">Comercio «<c:out value="${param.registrado}" />» registrado con su primer código QR activo.</div>
        </c:if>

        <section class="card" aria-labelledby="tituloNuevoComercio">
            <h2 id="tituloNuevoComercio">Registrar comercio</h2>
            <p class="muted">La cuenta receptora debe existir y estar ACTIVA. Al registrarlo se emite su primer código QR.</p>
            <form method="POST" action="${base}/admin/qr/comercio">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <div class="form-grid">
                    <div>
                        <label for="nombre">Nombre comercial</label>
                        <input type="text" id="nombre" name="nombre" maxlength="120" required value="<c:out value='${comercioForm.nombre}'/>">
                    </div>
                    <div>
                        <label for="ruc">RUC (13 dígitos)</label>
                        <input type="text" id="ruc" name="ruc" inputmode="numeric" pattern="\d{13}" maxlength="13" required
                               title="El RUC debe tener 13 dígitos" value="<c:out value='${comercioForm.ruc}'/>">
                    </div>
                    <div>
                        <label for="cuentaReceptora">Cuenta receptora</label>
                        <input type="text" id="cuentaReceptora" name="cuentaReceptora" inputmode="numeric" pattern="\d{8}" maxlength="8" required
                               title="La cuenta tiene 8 dígitos" placeholder="00200001" value="<c:out value='${comercioForm.cuentaReceptora}'/>">
                    </div>
                    <div>
                        <label for="direccion">Dirección</label>
                        <input type="text" id="direccion" name="direccion" maxlength="200" required value="<c:out value='${comercioForm.direccion}'/>">
                    </div>
                    <div>
                        <label for="telefono">Teléfono</label>
                        <input type="tel" id="telefono" name="telefono" maxlength="20" value="<c:out value='${comercioForm.telefono}'/>">
                    </div>
                    <div>
                        <label for="correo">Correo</label>
                        <input type="email" id="correo" name="correo" maxlength="120" value="<c:out value='${comercioForm.correo}'/>">
                    </div>
                </div>
                <div class="form-actions">
                    <button type="submit">Registrar comercio y emitir QR</button>
                </div>
            </form>
        </section>

        <section class="card" aria-labelledby="tituloCobro">
            <h2 id="tituloCobro">Cobro con importe (QR dinámico)</h2>
            <p class="muted">El importe queda fijado en el servidor; el código vence a los 10 minutos y solo se puede pagar una vez.</p>
            <form method="POST" action="${base}/admin/qr/cobro">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <div class="form-grid">
                    <div>
                        <label for="cobroComercio">Comercio</label>
                        <select id="cobroComercio" name="idEstablecimiento" required>
                            <c:forEach var="e" items="${comercios}">
                                <option value="<c:out value='${e.idEstablecimiento()}'/>"><c:out value="${e.nombre()}" /></option>
                            </c:forEach>
                        </select>
                    </div>
                    <div>
                        <label for="cobroImporte">Importe</label>
                        <input type="number" id="cobroImporte" name="importe" min="0.01" step="0.01" inputmode="decimal" required placeholder="12.50">
                    </div>
                </div>
                <div class="form-actions"><button type="submit">Generar QR de cobro</button></div>
            </form>
            <c:if test="${not empty solicitud}">
                <div class="alert alert-success" role="status" style="margin-top:16px;">
                    <strong><c:out value="${solicitud.establecimiento}" /></strong> cobra
                    <strong><c:out value="${solicitud.moneda}" /> <c:out value="${solicitud.importe}" /></strong>.
                    Estado: <c:out value="${solicitud.pagada eq 'true' ? 'PAGADO' : (solicitud.vigente eq 'true' ? 'VIGENTE' : 'VENCIDO')}" />.
                </div>
                <img src="${base}/qr-imagen?tokenQr=<c:out value='${solicitud.token}'/>" alt="QR de cobro de <c:out value='${solicitud.establecimiento}'/>"
                     width="220" height="220" style="border:1px solid var(--line);border-radius:8px;">
                <p class="muted"><code><c:out value="${solicitud.contenido}" /></code></p>
            </c:if>
        </section>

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
                        <c:forEach var="e" items="${comercios}">
                            <tr>
                                <td><c:out value="${e.idEstablecimiento()}" /></td>
                                <td><c:out value="${e.nombre()}" /></td>
                                <td><c:out value="${e.ruc()}" /></td>
                                <td class="wrap-cell"><c:out value="${e.direccion()}" /></td>
                                <td>
                                    <form class="inline-form" method="POST" action="${base}/admin/qr/emitir">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                        <input type="hidden" name="idEstablecimiento" value="<c:out value='${e.idEstablecimiento()}'/>">
                                        <button type="submit" onclick="return confirm('El código QR actual de este comercio quedará inactivo. ¿Emitir uno nuevo?');">Emitir QR</button>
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

        <section class="card">
            <h2>Códigos QR emitidos</h2>
            <c:choose>
                <c:when test="${empty codigosQr}">
                    <p class="muted">No hay códigos QR emitidos.</p>
                </c:when>
                <c:otherwise>
                    <div class="table-scroll" tabindex="0" role="region" aria-label="Códigos QR">
                    <table>
                        <thead><tr><th>ID</th><th>Comercio</th><th>Token</th><th>Estado</th><th>Creación</th><th>Imagen</th></tr></thead>
                        <tbody>
                        <c:forEach var="q" items="${codigosQr}">
                            <tr>
                                <td><c:out value="${q.idQr}" /></td>
                                <td class="wrap-cell"><c:out value="${q.establecimiento}" /></td>
                                <td class="wrap-cell"><code><c:out value="${q.tokenQr}" /></code></td>
                                <td><span class="badge ${q.estado eq 'ACTIVO' ? 'badge-ok' : 'badge-warn'}"><c:out value="${q.estado}" /></span></td>
                                <td><c:out value="${q.creacion}" /></td>
                                <td>
                                    <details>
                                        <summary>Ver QR</summary>
                                        <img src="${base}/qr-imagen?tokenQr=<c:out value='${q.tokenQr}'/>" alt="QR <c:out value='${q.idQr}'/>"
                                             width="200" height="200" style="margin-top:8px;border:1px solid var(--line);border-radius:8px;">
                                        <c:url var="urlDescarga" value="/qr-imagen"><c:param name="tokenQr" value="${q.tokenQr}"/><c:param name="nombre" value="${q.establecimiento}"/><c:param name="descargar" value="1"/></c:url>
                                        <p><a class="btn btn-secondary" href="${urlDescarga}" download>Descargar QR</a></p>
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
