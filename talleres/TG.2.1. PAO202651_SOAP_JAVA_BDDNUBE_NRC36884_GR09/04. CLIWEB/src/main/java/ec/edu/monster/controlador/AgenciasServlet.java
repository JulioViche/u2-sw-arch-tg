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
            request.setAttribute("agencias", servicio.listarAgencias(token));
        } catch (Exception e) {
            request.setAttribute("error", true);
            request.setAttribute("mensaje", "No se pudieron cargar las agencias: " + e.getMessage());
        }
        request.getRequestDispatcher("/WEB-INF/jsp/agencias.jsp").forward(request, response);
    }
}
