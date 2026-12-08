package ec.edu.monster.controlador;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import ec.edu.monster.servicios.ClienteEurekaRest;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;

@WebServlet({"/admin/qr", "/admin/qr/emitir", "/admin/qr/imagen"})
public class ServletAdminQr extends HttpServlet {
    private final ClienteEurekaRest cliente = new ClienteEurekaRest();
    private final ObjectMapper json = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        HttpSession sesion = sesion(req, res);
        if (sesion == null) return;
        if (!esAdmin(sesion)) { res.sendError(HttpServletResponse.SC_FORBIDDEN); return; }
        String token = (String) sesion.getAttribute("token");
        try {
            if ("/admin/qr/imagen".equals(req.getServletPath())) {
                String id = req.getParameter("idQr");
                if (id == null || !id.matches("\\d+")) { res.sendError(400); return; }
                byte[] png = cliente.imagenQr(token, Long.parseLong(id));
                res.setContentType("image/png");
                res.setContentLength(png.length);
                res.getOutputStream().write(png);
                return;
            }
            cargar(req, token);
            vista(req, res, sesion);
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            req.setAttribute("error", mensaje(e));
            vista(req, res, sesion);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        HttpSession sesion = sesion(req, res);
        if (sesion == null) return;
        if (!esAdmin(sesion)) { res.sendError(HttpServletResponse.SC_FORBIDDEN); return; }
        req.setCharacterEncoding("UTF-8");
        if (!csrfValido(sesion, req.getParameter("csrfToken"))) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "Token CSRF inválido");
            return;
        }
        String token = (String) sesion.getAttribute("token");
        try {
            String idEst = req.getParameter("idEstablecimiento");
            if (idEst == null || !idEst.matches("\\d+")) throw new IllegalArgumentException("Seleccione un comercio.");
            long idQr = cliente.emitirCodigoQr(token, Long.parseLong(idEst));
            res.sendRedirect(req.getContextPath() + "/admin/qr?emitido=" + idQr);
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            try { cargar(req, token); } catch (Exception ignorada) { if (ignorada instanceof InterruptedException) Thread.currentThread().interrupt(); }
            req.setAttribute("error", mensaje(e));
            vista(req, res, sesion);
        }
    }

    private void cargar(HttpServletRequest req, String token) throws IOException, InterruptedException {
        req.setAttribute("comercios", json.convertValue(cliente.comercios(token), new TypeReference<List<Map<String, Object>>>() {}));
        req.setAttribute("codigosQr", json.convertValue(cliente.codigosQr(token), new TypeReference<List<Map<String, Object>>>() {}));
    }

    private static boolean esAdmin(HttpSession sesion) {
        return "ADMIN".equals(sesion.getAttribute("rol"));
    }

    private static String mensaje(Exception e) {
        if (e instanceof IllegalArgumentException || e instanceof IOException) {
            String t = e.getMessage();
            if (t != null && !t.isBlank()) return t;
        }
        return "No se pudo comunicar con EurekaBank.";
    }

    private static void vista(HttpServletRequest req, HttpServletResponse res, HttpSession sesion) throws ServletException, IOException {
        req.setAttribute("usuario", sesion.getAttribute("usuario"));
        req.setAttribute("csrfToken", sesion.getAttribute("csrfToken"));
        req.getRequestDispatcher("/WEB-INF/vista/admin-qr.jsp").forward(req, res);
    }

    private static HttpSession sesion(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession sesion = req.getSession(false);
        if (sesion == null || sesion.getAttribute("usuario") == null || sesion.getAttribute("token") == null) {
            res.sendRedirect(req.getContextPath() + "/login");
            return null;
        }
        if (sesion.getAttribute("csrfToken") == null) {
            byte[] bytes = new byte[32];
            new java.security.SecureRandom().nextBytes(bytes);
            sesion.setAttribute("csrfToken", java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
        }
        return sesion;
    }

    private static boolean csrfValido(HttpSession sesion, String recibido) {
        Object esperado = sesion.getAttribute("csrfToken");
        return esperado != null && recibido != null && MessageDigest.isEqual(
                esperado.toString().getBytes(StandardCharsets.UTF_8), recibido.getBytes(StandardCharsets.UTF_8));
    }
}
