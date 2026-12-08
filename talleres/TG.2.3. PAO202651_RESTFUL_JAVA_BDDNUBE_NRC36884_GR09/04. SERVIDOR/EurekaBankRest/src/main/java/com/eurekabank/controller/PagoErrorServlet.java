package com.eurekabank.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

/**
 * Controlador de errores controlados del flujo de pagos QR.
 */
@WebServlet("/pago/error")
public class PagoErrorServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
        throws ServletException, IOException {
        String tipo = request.getParameter("tipo");
        String detalle = request.getParameter("detalle");

        String mensaje = switch (tipo == null ? "" : tipo) {
            case "duplicado" -> "Este pago ya fue procesado anteriormente (protección de idempotencia).";
            case "datos" -> "No se pudo validar la operación con los datos proporcionados.";
            default -> "Ocurrió un error al procesar el pago QR. Ningún saldo fue modificado.";
        };

        request.setAttribute("mensajeError", (detalle != null && !detalle.isBlank()) ? detalle : mensaje);
        ServletHelper.forward(request, response, "pago-error.jsp");
    }
}
