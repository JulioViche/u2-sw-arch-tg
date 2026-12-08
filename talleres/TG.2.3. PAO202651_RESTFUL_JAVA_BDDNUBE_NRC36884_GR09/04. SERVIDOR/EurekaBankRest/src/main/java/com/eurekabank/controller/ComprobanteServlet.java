package com.eurekabank.controller;

import com.eurekabank.model.Pago;
import com.eurekabank.repository.PagoRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Optional;

/**
 * Controlador para consultar el comprobante electronico de un pago QR propio (RF19).
 */
@WebServlet("/pago/comprobante")
public class ComprobanteServlet extends HttpServlet {

    private final PagoRepository pagoRepository = new PagoRepository();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
        throws ServletException, IOException {
        Long clienteId = ServletHelper.getClienteId(request);
        String referencia = request.getParameter("referencia");

        if (referencia == null || referencia.isBlank()) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Referencia requerida");
            return;
        }

        Optional<Pago> encontrado = pagoRepository.buscarPorReferenciaYCliente(referencia.trim(), clienteId);
        if (encontrado.isEmpty()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Comprobante no encontrado o acceso denegado");
            return;
        }

        request.setAttribute("pago", encontrado.get());
        ServletHelper.forward(request, response, "comprobante.jsp");
    }
}
