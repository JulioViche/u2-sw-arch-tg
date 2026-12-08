package ec.edu.monster.controlador;

import ec.edu.monster.service.EurekaService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Base64;

@WebServlet("/qr-imagen")
public final class QrImagenServlet extends ControladorProtegido {
    private final EurekaService servicio = new EurekaService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!exigirSesion(request, response)) return;
        String tokenQr = request.getParameter("tokenQr");
        if (tokenQr == null || tokenQr.isBlank()) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "tokenQr requerido");
            return;
        }
        String token = (String) request.getSession(false).getAttribute("token");
        String b64 = servicio.generarQrBase64(token, tokenQr);
        byte[] png = Base64.getDecoder().decode(b64);
        response.setContentType("image/png");
        response.setContentLength(png.length);
        response.getOutputStream().write(png);
    }
}
