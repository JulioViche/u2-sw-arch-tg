package ec.edu.monster.controlador;

import ec.edu.monster.servicios.ClienteEurekaRest;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.UUID;

@WebServlet("/pagos-qr")
public class ServletPagosQr extends HttpServlet {
    private final ClienteEurekaRest cliente = new ClienteEurekaRest();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        var sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute("usuario") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        cargarVista(request);
        cargarSolicitud(request, request.getParameter("tokenQr"));
        request.getRequestDispatcher("/WEB-INF/vista/pagos-qr.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        var sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute("usuario") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        request.setCharacterEncoding("UTF-8");
        String token = (String) sesion.getAttribute("token");
        String accion = request.getParameter("accion");
        try {
            if ("anular".equals(accion)) {
                String ref = request.getParameter("referencia");
                boolean ok = cliente.anularPagoQr(token, ref);
                request.setAttribute("error", !ok);
                request.setAttribute("mensaje", ok ? "Pago " + ref + " anulado." : "No se pudo anular el pago.");
            } else {
                String cuentaOrigen = request.getParameter("cuentaOrigen");
                String tokenQr = request.getParameter("tokenQr");
                // Cobro dinámico: el servidor usa el importe de la solicitud e ignora el que llegue aquí.
                String importeTexto = request.getParameter("importe");
                BigDecimal importe = ClienteEurekaRest.esTokenSolicitud(tokenQr) ? BigDecimal.ZERO
                        : new BigDecimal(importeTexto == null ? "" : importeTexto.trim().replace(',', '.'));
                String idemp = request.getParameter("claveIdempotencia");
                if (idemp == null || idemp.isBlank()) idemp = UUID.randomUUID().toString();
                var pago = cliente.pagarConQr(token, cuentaOrigen, tokenQr, importe, idemp);
                sesion.setAttribute("cuentas", cliente.traerCuentas(token));
                response.sendRedirect(request.getContextPath() + "/comprobante?pagado=1&ref="
                        + java.net.URLEncoder.encode(pago.referencia(), java.nio.charset.StandardCharsets.UTF_8));
                return;
            }
        } catch (Exception e) {
            request.setAttribute("error", true);
            request.setAttribute("mensaje", e.getMessage() == null ? "No se pudo procesar el pago QR." : e.getMessage());
        }
        cargarVista(request);
        cargarSolicitud(request, request.getParameter("tokenQr"));
        request.getRequestDispatcher("/WEB-INF/vista/pagos-qr.jsp").forward(request, response);
    }

    /** Si el código es un cobro dinámico, muestra comercio, importe y vigencia antes de confirmar. */
    private void cargarSolicitud(HttpServletRequest request, String tokenQr) {
        if (!ClienteEurekaRest.esTokenSolicitud(tokenQr)) return;
        try {
            request.setAttribute("solicitud", cliente.resolverSolicitudPago(
                    (String) request.getSession(false).getAttribute("token"), tokenQr));
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            request.setAttribute("error", true);
            request.setAttribute("mensaje", e.getMessage() == null ? "No se pudo consultar el cobro." : e.getMessage());
        }
    }

    private void cargarVista(HttpServletRequest request) {
        var sesion = request.getSession(false);
        String token = (String) sesion.getAttribute("token");
        request.setAttribute("usuario", sesion.getAttribute("usuario"));
        request.setAttribute("csrfToken", sesion.getAttribute("csrfToken"));
        request.setAttribute("claveIdempotencia", UUID.randomUUID().toString());
        try {
            request.setAttribute("cuentas", cliente.traerCuentas(token));
            request.setAttribute("establecimientos", cliente.listarEstablecimientos(token));
            request.setAttribute("pagos", cliente.listarPagosQr(token));
        } catch (Exception e) {
            request.setAttribute("error", true);
            request.setAttribute("mensaje", "No se pudieron cargar los datos de Pagos QR: " + e.getMessage());
        }
    }
}
