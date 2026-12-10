package ec.edu.monster.controlador;

import ec.edu.monster.servicios.ClienteEurekaRest;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Mi perfil: datos del titular consultados en GET /perfil del API REST. */
@WebServlet("/perfil")
public class ServletPerfil extends HttpServlet {
    private final ClienteEurekaRest cliente = new ClienteEurekaRest();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        var sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute("usuario") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        request.setAttribute("usuario", sesion.getAttribute("usuario"));
        request.setAttribute("csrfToken", sesion.getAttribute("csrfToken"));
        request.setAttribute("cuentas", sesion.getAttribute("cuentas"));
        try {
            var p = cliente.perfil((String) sesion.getAttribute("token"));
            for (String campo : new String[]{"identificacion", "nombre", "correo", "telefono", "ciudad", "direccion", "rol"}) {
                request.setAttribute("perfil_" + campo, p.path(campo).asText(""));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            request.setAttribute("mensaje", "La solicitud fue interrumpida.");
        } catch (Exception e) {
            if (e.getMessage() != null && e.getMessage().contains("HTTP 401")) {
                sesion.invalidate();
                response.sendRedirect(request.getContextPath() + "/login?expirada=1");
                return;
            }
            request.setAttribute("mensaje", "No se pudo consultar el perfil.");
        }
        request.getRequestDispatcher("/WEB-INF/vista/perfil.jsp").forward(request, response);
    }
}
