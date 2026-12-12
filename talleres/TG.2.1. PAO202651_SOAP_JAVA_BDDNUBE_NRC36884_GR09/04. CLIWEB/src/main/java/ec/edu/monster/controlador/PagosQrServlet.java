package ec.edu.monster.controlador;

import ec.edu.monster.service.EurekaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.UUID;

@WebServlet("/pagos-qr")
public final class PagosQrServlet extends ControladorProtegido {
    private final EurekaService servicio = new EurekaService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!exigirSesion(request, response)) return;
        cargarVista(request);
        cargarSolicitud(request, request.getParameter("tokenQr"));
        request.getRequestDispatcher("/WEB-INF/jsp/pagos-qr.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!exigirSesion(request, response)) return;
        if (!validarCsrf(request, response)) return;

        String accion = request.getParameter("accion");
        String token = (String) request.getSession(false).getAttribute("token");
        try {
            if ("anular".equals(accion)) {
                String referencia = request.getParameter("referencia");
                boolean ok = servicio.anularPagoQr(token, referencia);
                request.setAttribute("error", !ok);
                request.setAttribute("mensaje", ok
                        ? "Pago " + referencia + " anulado y saldo revertido."
                        : "No se pudo anular el pago " + referencia + ".");
            } else {
                String cuentaOrigen = request.getParameter("cuentaOrigen");
                String tokenQr = request.getParameter("tokenQr");
                // Cobro dinámico: el servidor usa el importe de la solicitud e ignora el que llegue aquí.
                String importeTexto = request.getParameter("importe");
                BigDecimal importe = EurekaService.esTokenSolicitud(tokenQr) ? BigDecimal.ZERO
                        : new BigDecimal(importeTexto == null ? "" : importeTexto.trim().replace(',', '.'));
                String idemp = request.getParameter("claveIdempotencia");
                if (idemp == null || idemp.isBlank()) idemp = UUID.randomUUID().toString();
                var pago = servicio.pagarConQr(token, cuentaOrigen, tokenQr, importe, idemp);
                request.setAttribute("pagoConfirmado", pago);
                request.setAttribute("mensaje", "Pago QR registrado con referencia " + pago.referencia() + ".");
                var cuentas = servicio.traerCuentas(token);
                request.getSession(false).setAttribute("cuentas", cuentas);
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
        request.getRequestDispatcher("/WEB-INF/jsp/pagos-qr.jsp").forward(request, response);
    }

    /** Si el código es un cobro dinámico, muestra comercio, importe y vigencia antes de confirmar. */
    private void cargarSolicitud(HttpServletRequest request, String tokenQr) {
        if (!EurekaService.esTokenSolicitud(tokenQr)) return;
        try {
            request.setAttribute("solicitud", servicio.resolverSolicitudPago(
                    (String) request.getSession(false).getAttribute("token"), tokenQr.strip()));
        } catch (Exception e) {
            request.setAttribute("error", true);
            request.setAttribute("mensaje", e.getMessage() == null ? "No se pudo consultar el cobro." : e.getMessage());
        }
    }

    private void cargarVista(HttpServletRequest request) {
        var sesion = request.getSession(false);
        String token = (String) sesion.getAttribute("token");
        request.setAttribute("csrf", tokenCsrf(request));
        request.setAttribute("claveIdempotencia", UUID.randomUUID().toString());
        try {
            request.setAttribute("cuentas", servicio.traerCuentas(token));
            request.setAttribute("establecimientos", servicio.listarEstablecimientos(token));
            request.setAttribute("pagos", servicio.listarPagosQr(token));
        } catch (Exception e) {
            request.setAttribute("error", true);
            request.setAttribute("mensaje", "No se pudieron cargar los datos de Pagos QR: " + e.getMessage());
        }
    }
}
