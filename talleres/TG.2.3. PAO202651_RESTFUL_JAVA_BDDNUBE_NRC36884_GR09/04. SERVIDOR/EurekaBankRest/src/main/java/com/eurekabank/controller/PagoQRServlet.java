package com.eurekabank.controller;

import com.eurekabank.model.CodigoQR;
import com.eurekabank.model.Cuenta;
import com.eurekabank.security.CsrfUtil;
import com.eurekabank.service.CuentaService;
import com.eurekabank.service.QRService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * Controlador que identifica el comercio a partir del token QR y prepara la confirmacion (RF14-RF16).
 */
@WebServlet("/pago/qr")
public class PagoQRServlet extends HttpServlet {

    private final QRService qrService = new QRService();
    private final CuentaService cuentaService = new CuentaService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
        throws ServletException, IOException {
        String token = request.getParameter("token");
        CodigoQR qr;
        try {
            qr = qrService.validarCodigoParaPago(token);
        } catch (IllegalArgumentException e) {
            request.setAttribute("mensajeError", e.getMessage());
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            ServletHelper.forward(request, response, "pago-error.jsp");
            return;
        }

        Long clienteId = ServletHelper.getClienteId(request);
        List<Cuenta> cuentas = cuentaService.listarActivasPorCliente(clienteId);
        String claveIdempotencia = UUID.randomUUID().toString();
        CsrfUtil.registrarClaveIdempotencia(request.getSession(false), claveIdempotencia, token);

        request.setAttribute("establecimiento", qr.getEstablecimiento());
        request.setAttribute("token", token);
        request.setAttribute("cuentas", cuentas);
        request.setAttribute("claveIdempotencia", claveIdempotencia);
        ServletHelper.forward(request, response, "confirmar-pago.jsp");
    }
}
