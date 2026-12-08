package ec.edu.monster.controlador;

import ec.edu.monster.servicios.ClienteEurekaRest;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/** Vistas de banca: inicio (dashboard), mis cuentas y perfil. */
@WebServlet({"/inicio", "/cuentas", "/perfil"})
public class ServletInicio extends HttpServlet {
    private final ClienteEurekaRest cliente = new ClienteEurekaRest();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute("usuario") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        String token = (String) sesion.getAttribute("token");
        if (token != null) {
            try {
                sesion.setAttribute("cuentas", cliente.traerCuentas(token));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                // Conservar el estado previo si falla la consulta.
            }
        }
        if (sesion.getAttribute("csrfToken") == null) {
            byte[] bytes = new byte[32];
            new java.security.SecureRandom().nextBytes(bytes);
            sesion.setAttribute("csrfToken", java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
        }
        request.setAttribute("usuario", sesion.getAttribute("usuario"));
        request.setAttribute("cuentas", sesion.getAttribute("cuentas"));
        request.setAttribute("csrfToken", sesion.getAttribute("csrfToken"));
        request.setAttribute("rol", sesion.getAttribute("rol"));
        if ("/perfil".equals(request.getServletPath()) && token != null) {
            try {
                var p = cliente.perfil(token);
                request.setAttribute("perfilIdentificacion", p.path("identificacion").asText(""));
                request.setAttribute("perfilNombre", p.path("nombre").asText(""));
                request.setAttribute("perfilCorreo", p.path("correo").asText(""));
                request.setAttribute("perfilTelefono", p.path("telefono").asText(""));
            } catch (Exception e) { /* mantener datos de sesión */ }
        }

        String vista = switch (request.getServletPath()) {
            case "/cuentas" -> "cuentas.jsp";
            case "/perfil" -> "perfil.jsp";
            default -> "dashboard.jsp";
        };
        request.getRequestDispatcher("/WEB-INF/vista/" + vista).forward(request, response);
    }
}
