package ec.edu.monster.controlador;

import ec.edu.monster.service.EurekaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/agencias")
public final class AgenciasServlet extends ControladorProtegido {
    private final EurekaService servicio = new EurekaService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!exigirSesion(request, response)) return;
        request.setAttribute("csrf", tokenCsrf(request));
        String token = (String) request.getSession(false).getAttribute("token");
        try {
            var agencias = servicio.listarAgencias(token);
            request.setAttribute("agencias", agencias);
            request.setAttribute("agenciasJson", json(agencias));
        } catch (Exception e) {
            request.setAttribute("error", true);
            request.setAttribute("mensaje", "No se pudieron cargar las agencias: " + e.getMessage());
        }
        request.getRequestDispatcher("/WEB-INF/jsp/agencias.jsp").forward(request, response);
    }

    /** Agencias en JSON para el mapa (mapa.js); '<' se escapa para que el texto no pueda cerrar el bloque script. */
    static String json(java.util.List<ec.edu.monster.modelo.Agencia> agencias) {
        StringBuilder b = new StringBuilder("[");
        for (var a : agencias) {
            if (b.length() > 1) b.append(',');
            b.append('{');
            campo(b, "codigo", a.codigo()); campo(b, "nombre", a.nombre()); campo(b, "direccion", a.direccion());
            campo(b, "ciudad", a.ciudad()); campo(b, "provincia", a.provincia()); campo(b, "telefono", a.telefono());
            campo(b, "horario", a.horario()); campo(b, "servicios", a.servicios());
            b.append("\"latitud\":").append(a.latitud().toPlainString()).append(",\"longitud\":").append(a.longitud().toPlainString());
            b.append('}');
        }
        return b.append(']').toString();
    }

    private static void campo(StringBuilder b, String nombre, String valor) {
        b.append('"').append(nombre).append("\":\"");
        for (char c : (valor == null ? "" : valor).toCharArray()) {
            if (c == '"' || c == '\\') b.append('\\').append(c);
            else if (c < 0x20 || c == '<' || c == '>' || c == '&') b.append(String.format("\\u%04x", (int) c));
            else b.append(c);
        }
        b.append("\",");
    }
}
