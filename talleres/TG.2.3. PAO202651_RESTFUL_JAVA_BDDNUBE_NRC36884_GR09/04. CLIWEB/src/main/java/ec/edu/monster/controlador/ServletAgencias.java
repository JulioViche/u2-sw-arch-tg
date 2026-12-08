package ec.edu.monster.controlador;

import ec.edu.monster.servicios.ClienteEurekaRest;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/agencias")
public class ServletAgencias extends HttpServlet {
    private final ClienteEurekaRest cliente = new ClienteEurekaRest();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        var sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute("usuario") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        request.setAttribute("usuario", sesion.getAttribute("usuario"));
        request.setAttribute("csrfToken", sesion.getAttribute("csrfToken"));
        try {
            request.setAttribute("agencias", cliente.listarAgencias((String) sesion.getAttribute("token")));
        } catch (Exception e) {
            request.setAttribute("error", true);
            request.setAttribute("mensaje", "No se pudieron cargar las agencias: " + e.getMessage());
        }
        request.getRequestDispatcher("/WEB-INF/vista/agencias.jsp").forward(request, response);
    }
}
