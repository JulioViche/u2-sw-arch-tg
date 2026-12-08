package com.eurekabank.controller;

import com.eurekabank.model.Pago;
import com.eurekabank.repository.PagoRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;

/**
 * Controlador que consulta el historial de pagos QR del cliente autenticado (RF20).
 */
@WebServlet("/pagos/historial")
public class HistorialPagosServlet extends HttpServlet {

    private final PagoRepository pagoRepository = new PagoRepository();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
        throws ServletException, IOException {
        Long clienteId = ServletHelper.getClienteId(request);
        List<Pago> pagos = pagoRepository.listarPorCliente(clienteId);
        request.setAttribute("pagos", pagos);
        ServletHelper.forward(request, response, "historial-pagos.jsp");
    }
}
