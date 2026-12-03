$dir = "$env:TEMP\fwd-src\WEB-INF"
New-Item -ItemType Directory -Force -Path $dir | Out-Null

$webXml = @'
<?xml version="1.0" encoding="UTF-8"?>
<web-app xmlns="https://jakarta.ee/xml/ns/jakartaee" version="6.0">
    <display-name>ClienteWeb Forwarder</display-name>
    <servlet>
        <servlet-name>RedirectServlet</servlet-name>
        <jsp-file>/redirect.jsp</jsp-file>
    </servlet>
    <servlet-mapping>
        <servlet-name>RedirectServlet</servlet-name>
        <url-pattern>/*</url-pattern>
    </servlet-mapping>
</web-app>
'@
Set-Content -Path "$dir\web.xml" -Value $webXml -Encoding UTF8

$redirectJsp = @'
<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    String orig = request.getRequestURI();
    String sub = orig.replaceFirst("^/ClienteWebEurekaBank", "");
    if (sub == null || sub.isEmpty() || sub.equals("/") || sub.contains("redirect.jsp")) {
        sub = "/login";
    }
    String target = "/04.%20CLIWEB" + sub;
    String query = request.getQueryString();
    if (query != null && !query.isEmpty()) {
        target += "?" + query;
    }
    response.sendRedirect(target);
%>
'@
Set-Content -Path "$env:TEMP\fwd-src\redirect.jsp" -Value $redirectJsp -Encoding UTF8
Set-Content -Path "$env:TEMP\fwd-src\index.jsp" -Value $redirectJsp -Encoding UTF8

$warPath = "$env:TEMP\forwarder-clienteweb.war"
if (Test-Path $warPath) { Remove-Item -Force $warPath }
Compress-Archive -Path "$env:TEMP\fwd-src\*" -DestinationPath "$env:TEMP\forwarder-clienteweb.zip"
Move-Item -Force "$env:TEMP\forwarder-clienteweb.zip" $warPath
Write-Host "Created $warPath"
