package ec.edu.monster.controlador;

import ec.edu.monster.servicios.ClienteEurekaRest;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Base64;

@WebServlet("/qr-imagen")
public class ServletQrImagen extends HttpServlet {
    private final ClienteEurekaRest cliente = new ClienteEurekaRest();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        var sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute("usuario") == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        String tokenQr = request.getParameter("tokenQr");
        if (tokenQr == null || tokenQr.isBlank()) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        try {
            String b64 = cliente.generarQrBase64((String) sesion.getAttribute("token"), tokenQr);
            byte[] png = Base64.getDecoder().decode(b64);
            response.setContentType("image/png");
            response.setContentLength(png.length);
            response.getOutputStream().write(png);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }
}
