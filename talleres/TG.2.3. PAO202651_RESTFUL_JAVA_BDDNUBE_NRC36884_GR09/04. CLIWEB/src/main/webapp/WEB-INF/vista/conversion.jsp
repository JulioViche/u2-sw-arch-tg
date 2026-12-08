<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Conversión monetaria | EurekaBank</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/eureka.css">
</head>
<body>
<header>
    <h1>EUREKABANK</h1>
    <nav style="display:flex;flex-wrap:wrap;gap:10px;align-items:center;">
        <a href="${pageContext.request.contextPath}/inicio" style="color:white;text-decoration:none;font-weight:600;padding:6px 10px;border-radius:6px;">Cuentas</a>
        <a href="${pageContext.request.contextPath}/conversion" style="color:white;text-decoration:none;font-weight:700;padding:6px 10px;border-radius:6px;background:rgba(255,255,255,0.16);">Conversión</a>
        <a href="${pageContext.request.contextPath}/pagos-qr" style="color:white;text-decoration:none;font-weight:600;padding:6px 10px;border-radius:6px;">Pagos QR</a>
        <a href="${pageContext.request.contextPath}/agencias" style="color:white;text-decoration:none;font-weight:600;padding:6px 10px;border-radius:6px;">Agencias</a>
    </nav>
    <span>Sesión de <strong><c:out value="${usuario}"/></strong></span>
    <form action="${pageContext.request.contextPath}/cerrar-sesion" method="post">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <button type="submit">Cerrar sesión</button>
    </form>
</header>
<main>
    <c:if test="${not empty mensaje}"><p class="status ${error ? 'error' : ''}" role="status"><c:out value="${mensaje}"/></p></c:if>

    <section class="panel form-panel">
        <p class="eyebrow">MASHUP REST · FRANKFURTER API</p>
        <h2>Conversión monetaria en tiempo real</h2>
        <p class="muted">Consulta tasas de cambio oficiales en línea y convierte montos entre divisas internacionales.</p>

        <form action="${pageContext.request.contextPath}/conversion" method="post">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <label for="origen">Moneda origen</label>
            <select id="origen" name="origen" style="min-height:45px;padding:10px;border:1px solid #b9cad7;border-radius:8px;font:inherit;">
                <c:forEach var="m" items="USD,EUR,GBP,MXN,COP,PEN,BRL,CHF,JPY">
                    <option value="${m}" ${origen eq m ? 'selected' : ''}>${m}</option>
                </c:forEach>
            </select>

            <label for="destino">Moneda destino</label>
            <select id="destino" name="destino" style="min-height:45px;padding:10px;border:1px solid #b9cad7;border-radius:8px;font:inherit;">
                <c:forEach var="m" items="EUR,USD,GBP,MXN,COP,PEN,BRL,CHF,JPY">
                    <option value="${m}" ${destino eq m ? 'selected' : ''}>${m}</option>
                </c:forEach>
            </select>

            <label for="monto">Monto a convertir</label>
            <input id="monto" name="monto" type="number" step="0.01" min="0.01" required value="<c:out value='${monto}'/>">

            <button type="submit">Convertir divisa</button>
        </form>
    </section>

    <c:if test="${not empty resultadoConversion}">
        <section class="balance-card" aria-live="polite">
            <div>
                <p class="eyebrow">RESULTADO (${resultadoConversion.fecha()})</p>
                <p style="margin:6px 0 0;">Tasa aplicada: 1 <c:out value="${resultadoConversion.origen()}"/> = <strong><c:out value="${resultadoConversion.tasa()}"/></strong> <c:out value="${resultadoConversion.destino()}"/></p>
            </div>
            <div>
                <span><c:out value="${resultadoConversion.montoOriginal()}"/> <c:out value="${resultadoConversion.origen()}"/> =</span>
                <strong><c:out value="${resultadoConversion.montoConvertido()}"/> <c:out value="${resultadoConversion.destino()}"/></strong>
            </div>
        </section>
    </c:if>
</main>
</body>
</html>
