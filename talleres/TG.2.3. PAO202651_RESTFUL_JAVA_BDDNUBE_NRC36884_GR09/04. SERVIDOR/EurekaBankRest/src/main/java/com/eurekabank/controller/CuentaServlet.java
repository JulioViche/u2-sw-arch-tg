package com.eurekabank.controller;

import com.eurekabank.model.Cuenta;
import com.eurekabank.service.CuentaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * Controlador para consultar, registrar y activar cuentas del titular autenticado.
 */
@WebServlet("/cuentas")
public class CuentaServlet extends HttpServlet {

    private static final String CLAVE_REGISTRO = "claveRegistroCuenta";
    private final CuentaService cuentaService = new CuentaService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
        throws ServletException, IOException {
        Long clienteId = ServletHelper.getClienteId(request);
        List<Cuenta> cuentas = cuentaService.listarPorCliente(clienteId);
        request.setAttribute("cuentas", cuentas);
        request.setAttribute("limiteCuentas", CuentaService.MAX_CUENTAS);
        HttpSession sesion = request.getSession(false);
        synchronized (sesion) {
            if (sesion.getAttribute(CLAVE_REGISTRO) == null) {
                sesion.setAttribute(CLAVE_REGISTRO, UUID.randomUUID().toString());
            }
            request.setAttribute(CLAVE_REGISTRO, sesion.getAttribute(CLAVE_REGISTRO));
        }
        ServletHelper.forward(request, response, "cuentas.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!ServletHelper.verificarCsrf(request, response)) {
            return;
        }
        Long clienteId = ServletHelper.getClienteId(request);
        String ruta = request.getContextPath() + "/cuentas?resultado=";
        String accion = request.getParameter("accion");

        try {
            if ("registrar".equals(accion)) {
                registrar(request, clienteId);
                response.sendRedirect(ruta + "registrada");
            } else if ("activar".equals(accion)) {
                cuentaService.activar(clienteId, Long.valueOf(request.getParameter("idCuenta")));
                response.sendRedirect(ruta + "activada");
            } else if ("cerrar".equals(accion)) {
                cuentaService.cerrar(clienteId, Long.valueOf(request.getParameter("idCuenta")));
                response.sendRedirect(ruta + "cerrada");
            } else {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Acción inválida");
            }
        } catch (SecurityException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        } catch (NumberFormatException e) {
            response.sendRedirect(ruta + "error&mensaje=Identificador+de+cuenta+inv%C3%A1lido");
        } catch (IllegalArgumentException e) {
            response.sendRedirect(ruta + "error&mensaje=" + URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8));
        } catch (RuntimeException e) {
            log("No se pudo procesar la operación de cuenta", e);
            response.sendRedirect(ruta + "error");
        }
    }

    private void registrar(HttpServletRequest request, Long clienteId) {
        HttpSession sesion = request.getSession(false);
        synchronized (sesion) {
            String clave = request.getParameter(CLAVE_REGISTRO);
            if (clave == null || !clave.equals(sesion.getAttribute(CLAVE_REGISTRO))) {
                throw new IllegalArgumentException("El formulario ya no está vigente. Revísalo antes de reenviarlo");
            }
            cuentaService.registrar(clienteId, request.getParameter("tipo"));
            sesion.removeAttribute(CLAVE_REGISTRO);
        }
    }
}
