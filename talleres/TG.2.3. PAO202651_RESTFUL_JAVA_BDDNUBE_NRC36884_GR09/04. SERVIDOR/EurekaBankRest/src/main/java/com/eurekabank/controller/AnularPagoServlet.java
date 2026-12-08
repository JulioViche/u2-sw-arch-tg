package com.eurekabank.controller;

import com.eurekabank.service.PagoService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Controlador para anular/revertir un pago QR confirmado (RF21).
 */
@WebServlet("/pago/anular")
public class AnularPagoServlet extends HttpServlet {

    private final PagoService pagoService = new PagoService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!ServletHelper.verificarCsrf(request, response)) {
            return;
        }
        Long idCliente = ServletHelper.getClienteId(request);
        String referencia = request.getParameter("referencia");

        try {
            pagoService.anularPago(referencia, idCliente);
            response.sendRedirect(request.getContextPath() + "/pagos/historial?anulacion=exito");
        } catch (SecurityException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException | IllegalStateException e) {
            String msg = URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8);
            response.sendRedirect(request.getContextPath() + "/pagos/historial?anulacion=error&mensaje=" + msg);
        } catch (Exception e) {
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Error al anular el pago");
        }
    }
}
