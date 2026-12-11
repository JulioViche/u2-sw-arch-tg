package ec.edu.monster.controlador;

import ec.edu.monster.service.EurekaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/login")
public final class InicioSesionServlet extends ControladorProtegido {
    private final EurekaService servicio = new EurekaService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("csrf".equals(request.getParameter("error"))) {
            request.setAttribute("error", "Su sesión ha expirado o el formulario no es válido. Intente nuevamente.");
        } else if ("1".equals(request.getParameter("expirada"))) {
            request.setAttribute("error", "Su sesión bancaria ha expirado por inactividad.");
        }
        request.setAttribute("csrf", tokenCsrf(request));
        request.getRequestDispatcher("/WEB-INF/jsp/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        var sesionActual = request.getSession(false);
        String esperado = sesionActual == null ? null : (String) sesionActual.getAttribute("csrf");
        String recibido = request.getParameter("_csrf");
        if (esperado != null && recibido != null && !java.security.MessageDigest.isEqual(
                esperado.getBytes(java.nio.charset.StandardCharsets.US_ASCII),
                recibido.getBytes(java.nio.charset.StandardCharsets.US_ASCII))) {
            request.setAttribute("error", "La sesión del formulario expiró. Intente nuevamente.");
            doGet(request, response);
            return;
        }
        String usuario = request.getParameter("usuario");
        String contrasena = request.getParameter("contrasena");
        String token = null;
        try {
            if (usuario == null || usuario.isBlank() || contrasena == null || contrasena.isEmpty()) {
                request.setAttribute("error", "Ingrese usuario y contraseña.");
                doGet(request, response);
                return;
            }
            token = servicio.crearSesion(usuario.strip(), contrasena);
            if (token == null || token.isBlank()) {
                request.setAttribute("error", "Usuario o contraseña incorrectos.");
                doGet(request, response);
                return;
            }
            var cuentas = servicio.traerCuentas(token);
            var sesion = request.getSession(true);
            request.changeSessionId();
            sesion.setAttribute("usuario", usuario.strip());
            sesion.setAttribute("token", token);
            sesion.setAttribute("cuentas", cuentas);
            // Solo decide qué menús se muestran: el servidor SOAP vuelve a exigir el rol en cada operación.
            sesion.setAttribute("rol", String.valueOf(servicio.obtenerPerfil(token).get("rol")));
            response.sendRedirect(request.getContextPath() + "/inicio");
        } catch (RuntimeException | IOException e) {
            if (token != null && !token.isBlank()) {
                try { servicio.cerrarSesion(token); } catch (IOException cierre) { e.addSuppressed(cierre); }
            }
            request.setAttribute("error", "No se pudo conectar con el servidor. Verifique que esté en ejecución.");
            doGet(request, response);
        }
    }
}
