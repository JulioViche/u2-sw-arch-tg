package com.eurekabank.controller;

import com.eurekabank.integration.QRGenerator;
import com.eurekabank.model.CodigoQR;
import com.eurekabank.repository.CodigoQRRepository;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Optional;

/**
 * Controlador que genera y entrega la imagen PNG del codigo QR para administradores (RF12).
 */
@WebServlet("/qr/imagen")
public class QRServlet extends HttpServlet {

    private final CodigoQRRepository codigoQRRepository = new CodigoQRRepository();
    private final QRGenerator qrGenerator = new QRGenerator();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        if (session == null || !"ADMIN".equals(session.getAttribute("rol"))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Acceso restringido a administradores");
            return;
        }

        Long idQR;
        try {
            idQR = Long.valueOf(request.getParameter("id"));
        } catch (Exception e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Parámetro id inválido");
            return;
        }

        Optional<CodigoQR> encontrado = codigoQRRepository.buscarPorId(idQR);
        if (encontrado.isEmpty() || !"ACTIVO".equals(encontrado.get().getEstado())) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Código QR no encontrado o inactivo");
            return;
        }

        String contenido = "EUREKABANK|PAY|" + encontrado.get().getToken();
        byte[] imagen = qrGenerator.generarQR(contenido);

        response.setContentType("image/png");
        response.setHeader("Cache-Control", "no-store");
        response.getOutputStream().write(imagen);
    }
}
