package com.eurekabank.controller;

import com.eurekabank.model.Cuenta;
import com.eurekabank.model.Movimiento;
import com.eurekabank.service.CuentaService;
import com.eurekabank.service.MovimientoService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Controlador para consultar movimientos (RF05, RF10) y ejecutar depositos/retiros (RF06, RF07).
 */
@WebServlet("/movimientos")
public class MovimientoServlet extends HttpServlet {

    private final CuentaService cuentaService = new CuentaService();
    private final MovimientoService movimientoService = new MovimientoService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
        throws ServletException, IOException {
        Long clienteId = ServletHelper.getClienteId(request);
        List<Cuenta> cuentas = cuentaService.listarPorCliente(clienteId);
        request.setAttribute("cuentas", cuentas);

        String idCuentaParam = request.getParameter("idCuenta");
        Long idCuentaSeleccionada = null;
        if (idCuentaParam != null && !idCuentaParam.isBlank()) {
            try {
                idCuentaSeleccionada = Long.valueOf(idCuentaParam);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Identificador de cuenta inválido");
                return;
            }
        } else if (!cuentas.isEmpty()) {
            idCuentaSeleccionada = cuentas.get(0).getIdCuenta();
        }

        if (idCuentaSeleccionada != null) {
            try {
                Cuenta cuentaActual = movimientoService.obtenerCuentaAutorizada(idCuentaSeleccionada, clienteId);
                List<Movimiento> movimientos = movimientoService.listarPorCuentaDeCliente(idCuentaSeleccionada, clienteId);
                request.setAttribute("cuentaActual", cuentaActual);
                request.setAttribute("movimientos", movimientos);
            } catch (SecurityException e) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, e.getMessage());
                return;
            } catch (IllegalArgumentException e) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
                return;
            }
        }

        ServletHelper.forward(request, response, "movimientos.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!ServletHelper.verificarCsrf(request, response)) {
            return;
        }
        Long clienteId = ServletHelper.getClienteId(request);
        String idCuentaRaw = request.getParameter("idCuenta");

        try {
            Long idCuenta = Long.valueOf(idCuentaRaw);
            String tipo = request.getParameter("tipo");
            BigDecimal valor = new BigDecimal(request.getParameter("valor"));
            String descripcion = request.getParameter("descripcion");

            if ("DEPOSITO".equals(tipo)) {
                cuentaService.depositar(idCuenta, clienteId, valor, descripcion);
            } else if ("RETIRO".equals(tipo)) {
                cuentaService.retirar(idCuenta, clienteId, valor, descripcion);
            } else if ("TRANSFERENCIA".equals(tipo)) {
                cuentaService.transferir(idCuenta, clienteId, request.getParameter("cuentaDestino"), valor);
            } else {
                throw new IllegalArgumentException("Tipo de movimiento inválido");
            }

            response.sendRedirect(
                request.getContextPath() + "/movimientos?idCuenta=" + idCuenta + "&resultado=exito"
            );
        } catch (SecurityException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            String msg = URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8);
            String cuentaQuery = (idCuentaRaw != null && idCuentaRaw.matches("\\d+"))
                ? "idCuenta=" + idCuentaRaw + "&"
                : "";
            response.sendRedirect(
                request.getContextPath() + "/movimientos?" + cuentaQuery + "resultado=error&mensaje=" + msg
            );
        } catch (Exception e) {
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Error al registrar el movimiento");
        }
    }
}
