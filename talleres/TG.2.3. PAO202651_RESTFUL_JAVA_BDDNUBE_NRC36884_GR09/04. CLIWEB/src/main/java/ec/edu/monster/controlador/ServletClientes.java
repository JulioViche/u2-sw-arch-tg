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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** ADMIN (RF02/RF03): lista y busca clientes, muestra su detalle y registra clientes nuevos con su primera cuenta. */
@WebServlet("/admin/clientes")
public class ServletClientes extends HttpServlet {
    private static final List<String> CAMPOS = List.of("nombre", "paterno", "materno", "dni", "ciudad", "direccion",
            "telefono", "correo", "usuario", "contrasena", "moneda");
    private final ClienteEurekaRest cliente = new ClienteEurekaRest();
    private final ObjectMapper json = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        HttpSession sesion = sesionAdmin(req, res);
        if (sesion == null) return;
        String token = (String) sesion.getAttribute("token");
        try {
            String codigo = req.getParameter("codigo");
            if (codigo != null && codigo.matches("\\d{5}")) req.setAttribute("detalle", mapa(cliente.obtenerCliente(token, codigo)));
            String registrado = req.getParameter("registrado");
            if (registrado != null) req.setAttribute("exito", "Cliente registrado: " + registrado + ".");
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            req.setAttribute("error", mensaje(e));
        }
        vista(req, res, sesion, token);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        HttpSession sesion = sesionAdmin(req, res);
        if (sesion == null) return;
        req.setCharacterEncoding("UTF-8");
        Object esperado = sesion.getAttribute("csrfToken");
        String recibido = req.getParameter("csrfToken");
        if (esperado == null || recibido == null || !MessageDigest.isEqual(
                esperado.toString().getBytes(StandardCharsets.UTF_8), recibido.getBytes(StandardCharsets.UTF_8))) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "Token CSRF inválido");
            return;
        }
        String token = (String) sesion.getAttribute("token");
        Map<String, String> datos = new LinkedHashMap<>();
        for (String campo : CAMPOS) datos.put(campo, req.getParameter(campo) == null ? "" : req.getParameter(campo).strip());
        try {
            var r = cliente.registrarCliente(token, datos);
            String resumen = r.path("codigo").asText() + " (" + r.path("nombreCompleto").asText() + ") con la cuenta "
                    + r.path("cuenta").asText() + " y el usuario " + r.path("usuario").asText();
            res.sendRedirect(req.getContextPath() + "/admin/clientes?codigo=" + r.path("codigo").asText()
                    + "&registrado=" + java.net.URLEncoder.encode(resumen, StandardCharsets.UTF_8));
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            datos.remove("contrasena");
            req.setAttribute("form", datos);
            req.setAttribute("error", mensaje(e));
            vista(req, res, sesion, token);
        }
    }

    private void vista(HttpServletRequest req, HttpServletResponse res, HttpSession sesion, String token)
            throws ServletException, IOException {
        try {
            req.setAttribute("clientes", json.convertValue(cliente.listarClientes(token, req.getParameter("filtro")),
                    new TypeReference<List<Map<String, Object>>>() { }));
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            req.setAttribute("clientes", List.of());
            if (req.getAttribute("error") == null) req.setAttribute("error", mensaje(e));
        }
        req.setAttribute("filtro", req.getParameter("filtro"));
        req.setAttribute("usuario", sesion.getAttribute("usuario"));
        req.setAttribute("csrfToken", sesion.getAttribute("csrfToken"));
        req.getRequestDispatcher("/WEB-INF/vista/clientes.jsp").forward(req, res);
    }

    private Map<String, Object> mapa(com.fasterxml.jackson.databind.JsonNode nodo) {
        return json.convertValue(nodo, new TypeReference<Map<String, Object>>() { });
    }

    private static String mensaje(Exception e) {
        String texto = e.getMessage();
        return e instanceof IOException && texto != null && !texto.isBlank() ? texto : "No se pudo comunicar con EurekaBank.";
    }

    private static HttpSession sesionAdmin(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession sesion = req.getSession(false);
        if (sesion == null || sesion.getAttribute("usuario") == null || sesion.getAttribute("token") == null) {
            res.sendRedirect(req.getContextPath() + "/login");
            return null;
        }
        if (!"ADMIN".equals(sesion.getAttribute("rol"))) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
            return null;
        }
        return sesion;
    }
}
