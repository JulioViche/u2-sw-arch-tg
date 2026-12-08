package com.eurekabank.controller;

import com.eurekabank.service.QRService;
import com.eurekabank.repository.EstablecimientoRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

/**
 * Controlador que muestra la interfaz de escaneo y lectura manual de codigos QR (RF13).
 */
@WebServlet("/pago-qr")
public class MostrarPagoQRServlet extends HttpServlet {

    private final QRService qrService = new QRService();
    private final EstablecimientoRepository establecimientos = new EstablecimientoRepository();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
        throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null && "ADMIN".equals(session.getAttribute("rol"))) {
            request.setAttribute("qrsActivos", qrService.listarActivos());
            request.setAttribute("establecimientos", establecimientos.listarActivos());
        }
        ServletHelper.forward(request, response, "pago-qr.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!"ADMIN".equals(request.getSession().getAttribute("rol"))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        if (!ServletHelper.verificarCsrf(request, response)) return;

        try {
            long id = Long.parseLong(request.getParameter("idEstablecimiento"));
            qrService.generarCodigo(id);
            response.sendRedirect(request.getContextPath() + "/pago-qr");
        } catch (IllegalArgumentException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Establecimiento no disponible");
        }
    }
}
