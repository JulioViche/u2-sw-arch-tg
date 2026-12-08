package com.eurekabank.controller;

import com.eurekabank.model.Cliente;
import com.eurekabank.model.Cuenta;
import com.eurekabank.service.ClienteService;
import com.eurekabank.service.CuentaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;

/**
 * Controlador del panel principal de EurekaBank.
 */
@WebServlet("/dashboard")
public class DashboardServlet extends HttpServlet {

    private final ClienteService clienteService = new ClienteService();
    private final CuentaService cuentaService = new CuentaService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
        throws ServletException, IOException {
        Long clienteId = ServletHelper.getClienteId(request);
        Cliente cliente = clienteService.obtenerPorId(clienteId);
        List<Cuenta> cuentas = cuentaService.listarPorCliente(clienteId);

        request.setAttribute("cliente", cliente);
        request.setAttribute("cuentas", cuentas);
        ServletHelper.forward(request, response, "dashboard.jsp");
    }
}
