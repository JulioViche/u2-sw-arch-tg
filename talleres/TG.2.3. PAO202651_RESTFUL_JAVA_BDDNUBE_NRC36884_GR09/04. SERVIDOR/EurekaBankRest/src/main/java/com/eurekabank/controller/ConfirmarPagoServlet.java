package com.eurekabank.controller;

import com.eurekabank.security.CsrfUtil;
import com.eurekabank.service.PagoService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Controlador que valida CSRF/idempotencia y ejecuta el pago QR atomico (RF17, RF18).
 */
@WebServlet("/pago/confirmar")
public class ConfirmarPagoServlet extends HttpServlet {

    private final PagoService pagoService = new PagoService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!ServletHelper.verificarCsrf(request, response)) {
            return;
        }

        HttpSession session = request.getSession(false);
        Long idCliente = ServletHelper.getClienteId(request);

        try {
            Long idCuenta = Long.valueOf(request.getParameter("idCuenta"));
            String token = request.getParameter("token");
            BigDecimal importe = new BigDecimal(request.getParameter("importe"));
            String clave = request.getParameter("claveIdempotencia");

            if (clave == null || !clave.matches("[0-9a-fA-F-]{36}")
                || !CsrfUtil.vincularClaveIdempotencia(session, clave, token, idCliente, idCuenta, importe)) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Clave de idempotencia inválida");
                return;
            }

            String referencia = pagoService.procesarPago(idCliente, idCuenta, token, importe, clave);
            response.sendRedirect(
                request.getContextPath()
                + "/pago/comprobante?referencia="
                + URLEncoder.encode(referencia, StandardCharsets.UTF_8)
            );
        } catch (IllegalStateException e) {
            redirigirError(request, response, "duplicado", e.getMessage());
        } catch (IllegalArgumentException e) {
            redirigirError(request, response, "datos", e.getMessage());
        } catch (SecurityException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        } catch (Exception e) {
            redirigirError(request, response, "procesamiento", "No fue posible procesar el pago QR");
        }
    }

    private void redirigirError(
        HttpServletRequest request,
        HttpServletResponse response,
        String tipo,
        String detalle
    ) throws IOException {
        response.sendRedirect(
            request.getContextPath()
            + "/pago/error?tipo=" + URLEncoder.encode(tipo, StandardCharsets.UTF_8)
            + "&detalle=" + URLEncoder.encode(detalle, StandardCharsets.UTF_8)
        );
    }
}
