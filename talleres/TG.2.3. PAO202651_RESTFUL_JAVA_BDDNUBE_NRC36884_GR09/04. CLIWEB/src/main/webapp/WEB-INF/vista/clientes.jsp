<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Clientes · EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="fragments/nav.jspf" %>

    <main class="app-main" id="contenido" tabindex="-1">
        <header class="page-heading">
            <h1>Clientes</h1>
            <p>Administración: consulte los clientes del banco y registre clientes nuevos con su primera cuenta.</p>
        </header>

        <c:if test="${not empty error}">
            <div class="alert alert-error" role="alert"><c:out value="${error}" /></div>
        </c:if>
        <c:if test="${not empty exito}">
            <div class="alert alert-success" role="status"><c:out value="${exito}" /></div>
        </c:if>

        <c:if test="${not empty detalle}">
            <section class="card" aria-labelledby="tituloDetalle">
                <h2 id="tituloDetalle">Datos del cliente</h2>
                <dl class="details-list">
                    <div><dt>Código</dt><dd><c:out value="${detalle.codigo}" /></dd></div>
                    <div><dt>Nombre</dt><dd><c:out value="${detalle.nombre} ${detalle.paterno} ${detalle.materno}" /></dd></div>
                    <div><dt>Documento</dt><dd><c:out value="${detalle.dni}" /></dd></div>
                    <div><dt>Ciudad</dt><dd><c:out value="${detalle.ciudad}" /></dd></div>
                    <div><dt>Dirección</dt><dd><c:out value="${detalle.direccion}" /></dd></div>
                    <div><dt>Teléfono</dt><dd><c:out value="${empty detalle.telefono ? '—' : detalle.telefono}" /></dd></div>
                    <div><dt>Correo</dt><dd><c:out value="${empty detalle.correo ? '—' : detalle.correo}" /></dd></div>
                    <div><dt>Usuario</dt><dd><c:out value="${empty detalle.usuario ? '—' : detalle.usuario}" />
                        <c:if test="${not empty detalle.rol}">(<c:out value="${detalle.rol}" />)</c:if></dd></div>
                </dl>
                <h3>Cuentas</h3>
                <div class="table-scroll" tabindex="0" role="region" aria-label="Cuentas del cliente">
                <table>
                    <thead><tr><th>Cuenta</th><th>Moneda</th><th>Saldo</th></tr></thead>
                    <tbody>
                    <c:forEach var="k" items="${detalle.cuentas}">
                        <tr>
                            <td><c:out value="${k.numero}" /></td>
                            <td><c:out value="${k.moneda eq '01' ? 'Soles' : k.moneda eq '02' ? 'Dólares' : k.moneda eq '03' ? 'Euros' : k.moneda}" /></td>
                            <td><c:out value="${k.saldo}" /></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
                </div>
            </section>
        </c:if>

        <section class="card" aria-labelledby="tituloRegistro">
            <h2 id="tituloRegistro">Registrar cliente</h2>
            <p class="muted">Se crea su primera cuenta con saldo 0 y su usuario de acceso con rol CLIENTE.</p>
            <form method="POST" action="${base}/admin/clientes">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <div class="form-grid">
                    <div><label for="nombre">Nombres</label>
                        <input id="nombre" name="nombre" maxlength="30" required value="<c:out value='${form.nombre}'/>"></div>
                    <div><label for="dni">Documento (8 dígitos)</label>
                        <input id="dni" name="dni" inputmode="numeric" pattern="\d{8}" maxlength="8" required value="<c:out value='${form.dni}'/>"></div>
                    <div><label for="paterno">Apellido paterno</label>
                        <input id="paterno" name="paterno" maxlength="25" required value="<c:out value='${form.paterno}'/>"></div>
                    <div><label for="materno">Apellido materno</label>
                        <input id="materno" name="materno" maxlength="25" required value="<c:out value='${form.materno}'/>"></div>
                    <div><label for="ciudad">Ciudad</label>
                        <input id="ciudad" name="ciudad" maxlength="30" required value="<c:out value='${form.ciudad}'/>"></div>
                    <div><label for="direccion">Dirección</label>
                        <input id="direccion" name="direccion" maxlength="50" required value="<c:out value='${form.direccion}'/>"></div>
                    <div><label for="telefono">Teléfono</label>
                        <input id="telefono" name="telefono" type="tel" maxlength="20" value="<c:out value='${form.telefono}'/>"></div>
                    <div><label for="correo">Correo</label>
                        <input id="correo" name="correo" type="email" maxlength="50" value="<c:out value='${form.correo}'/>"></div>
                    <div><label for="usuarioNuevo">Usuario de acceso</label>
                        <input id="usuarioNuevo" name="usuario" maxlength="30" pattern="[A-Za-z0-9._-]{3,30}" required autocomplete="off" value="<c:out value='${form.usuario}'/>"></div>
                    <div><label for="contrasena">Contraseña inicial</label>
                        <input id="contrasena" name="contrasena" type="password" minlength="8" maxlength="128" required autocomplete="new-password"></div>
                    <div><label for="moneda">Moneda de la primera cuenta</label>
                        <select id="moneda" name="moneda">
                            <option value="01" ${form.moneda eq '01' ? 'selected' : ''}>Soles</option>
                            <option value="02" ${form.moneda eq '02' ? 'selected' : ''}>Dólares</option>
                            <option value="03" ${form.moneda eq '03' ? 'selected' : ''}>Euros</option>
                        </select></div>
                </div>
                <div class="form-actions"><button type="submit">Registrar cliente</button></div>
            </form>
        </section>

        <section class="card" aria-labelledby="tituloLista">
            <h2 id="tituloLista">Clientes registrados</h2>
            <form method="GET" action="${base}/admin/clientes" class="form-actions">
                <label for="filtro">Buscar cliente</label>
                <input id="filtro" name="filtro" maxlength="40" placeholder="Código, documento, nombre o apellido" value="<c:out value='${filtro}'/>">
                <button type="submit">Buscar</button>
            </form>
            <c:choose>
                <c:when test="${empty clientes}"><p class="muted">No hay clientes que coincidan.</p></c:when>
                <c:otherwise>
                    <div class="table-scroll" tabindex="0" role="region" aria-label="Clientes">
                    <table>
                        <thead><tr><th>Código</th><th>Nombre</th><th>Documento</th><th>Ciudad</th><th>Usuario</th><th>Cuentas</th><th></th></tr></thead>
                        <tbody>
                        <c:forEach var="x" items="${clientes}">
                            <tr>
                                <td><c:out value="${x.codigo}" /></td>
                                <td class="wrap-cell"><c:out value="${x.nombreCompleto}" /></td>
                                <td><c:out value="${x.dni}" /></td>
                                <td><c:out value="${x.ciudad}" /></td>
                                <td><c:out value="${empty x.usuario ? '—' : x.usuario}" /></td>
                                <td><c:out value="${x.cuentas}" /></td>
                                <td><a href="${base}/admin/clientes?codigo=<c:out value='${x.codigo}'/>">Ver</a></td>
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
