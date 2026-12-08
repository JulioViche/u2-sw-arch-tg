package com.eurekabank.controller;

import com.eurekabank.model.Cliente;
import com.eurekabank.service.ClienteService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

/**
 * Controlador para consultar el perfil del cliente autenticado (RF02).
 */
@WebServlet("/perfil")
public class PerfilServlet extends HttpServlet {

    private final ClienteService clienteService = new ClienteService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
        throws ServletException, IOException {
        Long clienteId = ServletHelper.getClienteId(request);
        Cliente cliente = clienteService.obtenerPorId(clienteId);
        request.setAttribute("cliente", cliente);
        ServletHelper.forward(request, response, "perfil.jsp");
    }
}
