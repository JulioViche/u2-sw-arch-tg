<%@ tag pageEncoding="UTF-8" import="java.time.format.DateTimeFormatter" %>
<%@ attribute name="fecha" required="true" type="java.time.LocalDateTime" %>
<%!
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss");
%>
<%= fecha == null ? "—" : fecha.format(FORMATO) %>
