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

/** ADMIN: lista comercios y códigos QR, registra comercios (POST /qr/establecimientos) y emite códigos (POST /qr/emitir). */
@WebServlet({"/admin/qr", "/admin/qr/emitir", "/admin/qr/comercio"})
public class ServletAdminQr extends HttpServlet {
    private final ClienteEurekaRest cliente = new ClienteEurekaRest();
    private final ObjectMapper json = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        HttpSession sesion = sesion(req, res);
        if (sesion == null) return;
        if (!"ADMIN".equals(sesion.getAttribute("rol"))) { res.sendError(HttpServletResponse.SC_FORBIDDEN); return; }
        try {
            cargar(req, (String) sesion.getAttribute("token"));
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            req.setAttribute("error", mensaje(e));
        }
        vista(req, res, sesion);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        HttpSession sesion = sesion(req, res);
        if (sesion == null) return;
        if (!"ADMIN".equals(sesion.getAttribute("rol"))) { res.sendError(HttpServletResponse.SC_FORBIDDEN); return; }
        req.setCharacterEncoding("UTF-8");
        if (!csrfValido(sesion, req.getParameter("csrfToken"))) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "Token CSRF inválido");
            return;
        }
        String token = (String) sesion.getAttribute("token");
        try {
            if ("/admin/qr/comercio".equals(req.getServletPath())) {
                Map<String, String> datos = new java.util.LinkedHashMap<>();
                for (String campo : CAMPOS_COMERCIO) datos.put(campo, valor(req, campo));
                req.setAttribute("comercioForm", datos);
                var creado = cliente.registrarEstablecimiento(token, datos);
                res.sendRedirect(req.getContextPath() + "/admin/qr?registrado="
                        + java.net.URLEncoder.encode(creado.path("nombre").asText(""), StandardCharsets.UTF_8));
                return;
            }
            String id = req.getParameter("idEstablecimiento");
            if (id == null || !id.matches("\\d{1,9}")) throw new IllegalArgumentException("Seleccione un comercio.");
            long idQr = cliente.emitirCodigoQr(token, Integer.parseInt(id)).path("idQr").asLong();
            res.sendRedirect(req.getContextPath() + "/admin/qr?emitido=" + idQr);
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            try { cargar(req, token); } catch (Exception ignorada) { if (ignorada instanceof InterruptedException) Thread.currentThread().interrupt(); }
            req.setAttribute("error", mensaje(e));
            vista(req, res, sesion);
        }
    }

    private static final List<String> CAMPOS_COMERCIO = List.of("nombre", "ruc", "direccion", "telefono", "correo", "cuentaReceptora");

    private static String valor(HttpServletRequest req, String campo) {
        String v = req.getParameter(campo);
        return v == null ? "" : v.strip();
    }

    private void cargar(HttpServletRequest req, String token) throws IOException, InterruptedException {
        req.setAttribute("comercios", cliente.listarEstablecimientos(token));
        req.setAttribute("codigosQr", json.convertValue(cliente.listarCodigosQr(token), new TypeReference<List<Map<String, Object>>>() {}));
    }

    private static String mensaje(Exception e) {
        if (e instanceof IllegalArgumentException || e instanceof IOException) {
            String texto = e.getMessage();
            if (texto != null && !texto.isBlank()) return texto;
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
        return sesion;
    }

    private static boolean csrfValido(HttpSession sesion, String recibido) {
        Object esperado = sesion.getAttribute("csrfToken");
        return esperado != null && recibido != null && MessageDigest.isEqual(
                esperado.toString().getBytes(StandardCharsets.UTF_8), recibido.getBytes(StandardCharsets.UTF_8));
    }
}
