package ec.edu.monster.controlador;

import ec.edu.monster.modelo.Cuenta;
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
import java.util.List;
import java.util.UUID;

@WebServlet("/transferencia")
public class ServletTransferencia extends HttpServlet {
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
        if (sesion == null || sesion.getAttribute("usuario") == null || sesion.getAttribute("token") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        request.setCharacterEncoding("UTF-8");
        String esperado = (String) sesion.getAttribute("csrfToken");
        String recibido = request.getParameter("csrfToken");
        if (esperado == null || recibido == null || !java.security.MessageDigest.isEqual(
                esperado.getBytes(StandardCharsets.UTF_8), recibido.getBytes(StandardCharsets.UTF_8))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Token CSRF inválido");
            return;
        }

        String origen = request.getParameter("cuentaOrigen");
        String destino = request.getParameter("cuentaDestino");
        String clave = request.getParameter("claveOperacion");
        @SuppressWarnings("unchecked")
        List<Cuenta> cuentas = (List<Cuenta>) sesion.getAttribute("cuentas");
        try {
            BigDecimal importe = new BigDecimal(request.getParameter("importe"));
            UUID.fromString(clave);
            Cuenta cuentaOrigen = cuentas == null ? null : cuentas.stream()
                    .filter(c -> c.numero().equals(origen)).findFirst().orElse(null);
            Cuenta cuentaDestino = cuentas == null ? null : cuentas.stream()
                    .filter(c -> c.numero().equals(destino)).findFirst().orElse(null);
            if (cuentaOrigen == null || cuentaDestino == null || origen.equals(destino)
                    || !cuentaOrigen.moneda().equals(cuentaDestino.moneda())
                    || importe.signum() <= 0 || importe.scale() > 2 || importe.precision() > 12) {
                throw new IllegalArgumentException("Use cuentas distintas de la misma moneda e importe positivo de hasta dos decimales.");
            }
            cliente.transferir((String) sesion.getAttribute("token"), origen, destino, importe, clave);
            actualizarCuentas(sesion);
            redirigir(request, response, origen, "exito", "Transferencia registrada: débito y crédito confirmados.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            redirigir(request, response, origen, "error", "No se confirmó el resultado. Reenvíe la misma solicitud para evitar duplicados.");
        } catch (Exception e) {
            if (e.getMessage() != null && e.getMessage().contains("HTTP 401")) {
                sesion.invalidate();
                response.sendRedirect(request.getContextPath() + "/login?expirada=1");
                return;
            }
            redirigir(request, response, origen, "error", e instanceof IllegalArgumentException
                    ? e.getMessage() : "No se confirmó el resultado. Reenvíe la misma solicitud para evitar duplicados.");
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
}
