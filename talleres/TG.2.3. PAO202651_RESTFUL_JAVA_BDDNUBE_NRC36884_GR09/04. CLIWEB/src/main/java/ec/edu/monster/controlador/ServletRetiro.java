package ec.edu.monster.controlador;

import ec.edu.monster.servicios.ClienteEurekaRest;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@WebServlet("/retiro")
public class ServletRetiro extends HttpServlet {
    private final ClienteEurekaRest cliente = new ClienteEurekaRest();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.sendRedirect(request.getContextPath() + "/movimientos");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute("usuario") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        request.setCharacterEncoding("UTF-8");
        if (!csrfValido(sesion, request.getParameter("csrfToken"))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Token CSRF inválido");
            return;
        }
        String cuenta = request.getParameter("cuenta");
        try {
            BigDecimal importe = new BigDecimal(request.getParameter("importe"));
            if (cuenta == null || !cuenta.matches("[0-9]{6,20}") || importe.signum() <= 0 || importe.scale() > 2) {
                throw new IllegalArgumentException("La cuenta o el importe no son válidos. Use un importe positivo de hasta dos decimales.");
            }
            cliente.registrarRetiro((String) sesion.getAttribute("token"), cuenta, importe);
            actualizarCuentas(sesion);
            redirigir(request, response, cuenta, "exito", "Retiro registrado exitosamente.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            redirigir(request, response, cuenta, "error", "La solicitud fue interrumpida.");
        } catch (Exception e) {
            if (e.getMessage() != null && e.getMessage().contains("HTTP 401")) {
                sesion.invalidate();
                response.sendRedirect(request.getContextPath() + "/login?expirada=1");
                return;
            }
            redirigir(request, response, cuenta, "error", e instanceof IllegalArgumentException ? e.getMessage()
                    : "No se pudo registrar el retiro. Verifique saldo disponible y estado de la cuenta.");
        }
    }

    private static void actualizarCuentas(HttpSession sesion) {
        try {
            sesion.setAttribute("cuentas", new ClienteEurekaRest().traerCuentas((String) sesion.getAttribute("token")));
        } catch (Exception recarga) {
            // Conservar estado previo
        }
    }

    private static void redirigir(HttpServletRequest request, HttpServletResponse response, String cuenta,
                                   String resultado, String mensaje) throws IOException {
        response.sendRedirect(request.getContextPath() + "/movimientos?cuenta=" + codificar(cuenta)
                + "&resultado=" + resultado + "&mensaje=" + codificar(mensaje));
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor == null ? "" : valor, StandardCharsets.UTF_8);
    }

    private static boolean csrfValido(HttpSession sesion, String recibido) {
        Object esperado = sesion.getAttribute("csrfToken");
        return esperado != null && recibido != null && java.security.MessageDigest.isEqual(
                esperado.toString().getBytes(StandardCharsets.UTF_8), recibido.getBytes(StandardCharsets.UTF_8));
    }
}
