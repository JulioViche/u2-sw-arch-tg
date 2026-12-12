package ec.edu.monster.controlador;

import ec.edu.monster.servicios.ClienteEurekaRest;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.text.Normalizer;
import java.util.Base64;
import java.util.Locale;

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
            if (request.getParameter("descargar") != null) {
                response.setHeader("Content-Disposition",
                        "attachment; filename=\"" + nombreArchivo(request.getParameter("nombre"), tokenQr) + "\"");
            }
            response.getOutputStream().write(png);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    /** qr-<nombre-slug>.png, o qr-<prefijo-token>.png; solo [a-z0-9-] para que la cabecera sea segura. */
    static String nombreArchivo(String nombre, String tokenQr) {
        String slug = nombre == null ? "" : Normalizer.normalize(nombre, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        if (slug.isEmpty()) {
            String t = tokenQr.replaceAll("[^A-Za-z0-9]", "").toLowerCase(Locale.ROOT);
            slug = t.isEmpty() ? "comercio" : t.substring(0, Math.min(8, t.length()));
        }
        return "qr-" + (slug.length() > 60 ? slug.substring(0, 60).replaceAll("-+$", "") : slug) + ".png";
    }
}
