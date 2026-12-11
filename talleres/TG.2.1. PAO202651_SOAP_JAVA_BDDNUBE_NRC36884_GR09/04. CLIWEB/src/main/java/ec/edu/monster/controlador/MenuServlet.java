package ec.edu.monster.controlador;

import ec.edu.monster.service.EurekaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;

@WebServlet({"/inicio", "/menu"})
public final class MenuServlet extends ControladorProtegido {
    private final EurekaService servicio = new EurekaService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (exigirSesion(request, response)) {
            var sesion = request.getSession(false);
            if (sesion != null) {
                String token = (String) sesion.getAttribute("token");
                if (token != null) {
                    try {
                        var cuentasActualizadas = servicio.traerCuentas(token);
                        sesion.setAttribute("cuentas", cuentasActualizadas);
                    } catch (IOException | RuntimeException e) {
                        // Conservar estado previo
                    }
                }
                String clave = (String) sesion.getAttribute("transferencia.clave");
                if (clave == null) {
                    clave = UUID.randomUUID().toString();
                    sesion.setAttribute("transferencia.clave", clave);
                }
                request.setAttribute("claveOperacion", clave);
            }
            request.setAttribute("cuentas", sesion != null ? sesion.getAttribute("cuentas") : null);
            request.setAttribute("csrf", tokenCsrf(request));
            request.getRequestDispatcher("/WEB-INF/jsp/inicio.jsp").forward(request, response);
        }
    }
}
