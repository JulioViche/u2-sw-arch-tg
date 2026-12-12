package ec.edu.monster.controlador;

import ec.edu.monster.service.EurekaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Mi perfil, comprobante de pago QR y, para ADMIN, comercios/códigos QR y clientes (operaciones SOAP del servidor). */
@WebServlet({"/perfil", "/comprobante", "/admin/qr", "/admin/qr/comercio", "/admin/qr/emitir", "/admin/qr/cobro", "/admin/clientes"})
public final class AdministracionServlet extends ControladorProtegido {
    private static final List<String> CAMPOS_COMERCIO = List.of("nombre", "ruc", "direccion", "telefono", "correo", "cuentaReceptora");
    private static final List<String> CAMPOS_CLIENTE = List.of("nombre", "paterno", "materno", "dni", "ciudad", "direccion",
            "telefono", "correo", "usuario", "contrasena", "moneda");
    private final EurekaService servicio = new EurekaService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        if (!exigirSesion(req, res)) return;
        String ruta = req.getServletPath();
        if (ruta.startsWith("/admin") && !esAdmin(req)) { res.sendError(HttpServletResponse.SC_FORBIDDEN); return; }
        String token = token(req);
        try {
            switch (ruta) {
                case "/perfil" -> {
                    Map<String, Object> p = servicio.obtenerPerfil(token);
                    p.forEach((k, v) -> req.setAttribute("perfil_" + k, v));
                    req.setAttribute("cuentas", req.getSession().getAttribute("cuentas"));
                }
                case "/comprobante" -> req.setAttribute("pago", servicio.obtenerComprobante(token, String.valueOf(req.getParameter("ref"))));
                case "/admin/qr" -> {
                    cargarAdminQr(req, token);
                    String cobro = req.getParameter("cobro");
                    if (EurekaService.esTokenSolicitud(cobro)) req.setAttribute("solicitud", servicio.resolverSolicitudPago(token, cobro));
                }
                case "/admin/clientes" -> {
                    String codigo = req.getParameter("codigo");
                    if (codigo != null && codigo.matches("\\d{5}")) req.setAttribute("detalle", servicio.obtenerCliente(token, codigo));
                    if (req.getParameter("registrado") != null) req.setAttribute("exito", "Cliente registrado: " + req.getParameter("registrado") + ".");
                }
                default -> { res.sendError(HttpServletResponse.SC_NOT_FOUND); return; }
            }
        } catch (IOException | RuntimeException e) {
            if (cerrarSesionExpirada(req, res, e)) return;
            req.setAttribute("error", mensaje(e));
            req.setAttribute("mensaje", mensaje(e));
        }
        vista(req, res, ruta);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        if (!exigirSesion(req, res) || !validarCsrf(req, res)) return;
        if (!esAdmin(req)) { res.sendError(HttpServletResponse.SC_FORBIDDEN); return; }
        String ruta = req.getServletPath();
        String token = token(req);
        try {
            switch (ruta) {
                case "/admin/qr/comercio" -> {
                    Map<String, String> datos = campos(req, CAMPOS_COMERCIO);
                    req.setAttribute("comercioForm", datos);
                    Map<String, Object> r = servicio.registrarEstablecimiento(token, datos);
                    res.sendRedirect(req.getContextPath() + "/admin/qr?registrado=" + url(String.valueOf(r.get("nombre"))));
                }
                case "/admin/qr/emitir" -> {
                    String id = req.getParameter("idEstablecimiento");
                    if (id == null || !id.matches("\\d{1,9}")) throw new IllegalArgumentException("Seleccione un comercio.");
                    res.sendRedirect(req.getContextPath() + "/admin/qr?emitido=" + servicio.emitirCodigoQr(token, Integer.parseInt(id)).get("idQr"));
                }
                case "/admin/qr/cobro" -> {
                    String id = req.getParameter("idEstablecimiento");
                    String importe = req.getParameter("importe");
                    if (id == null || !id.matches("\\d{1,9}")) throw new IllegalArgumentException("Seleccione un comercio.");
                    if (importe == null || !importe.strip().replace(',', '.').matches("\\d{1,10}(\\.\\d{1,2})?"))
                        throw new IllegalArgumentException("Ingrese un importe válido, con hasta dos decimales.");
                    Map<String, Object> s = servicio.crearSolicitudPago(token, Integer.parseInt(id),
                            new java.math.BigDecimal(importe.strip().replace(',', '.')));
                    res.sendRedirect(req.getContextPath() + "/admin/qr?cobro=" + url(String.valueOf(s.get("token"))));
                }
                case "/admin/clientes" -> {
                    Map<String, String> datos = campos(req, CAMPOS_CLIENTE);
                    Map<String, Object> r;
                    try {
                        r = servicio.registrarCliente(token, datos);
                    } finally {
                        datos.remove("contrasena");
                        req.setAttribute("form", datos);
                    }
                    String resumen = r.get("codigo") + " (" + r.get("nombreCompleto") + ") con la cuenta " + r.get("cuenta")
                            + " y el usuario " + r.get("usuario");
                    res.sendRedirect(req.getContextPath() + "/admin/clientes?codigo=" + r.get("codigo") + "&registrado=" + url(resumen));
                }
                default -> res.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (IOException | RuntimeException e) {
            if (cerrarSesionExpirada(req, res, e)) return;
            req.setAttribute("error", mensaje(e));
            String vistaRuta = ruta.startsWith("/admin/qr") ? "/admin/qr" : ruta;
            try { if (vistaRuta.equals("/admin/qr")) cargarAdminQr(req, token); } catch (IOException ignorada) { e.addSuppressed(ignorada); }
            vista(req, res, vistaRuta);
        }
    }

    private void cargarAdminQr(HttpServletRequest req, String token) throws IOException {
        req.setAttribute("comercios", servicio.listarEstablecimientos(token));
        req.setAttribute("codigosQr", servicio.listarCodigosQr(token));
    }

    private void vista(HttpServletRequest req, HttpServletResponse res, String ruta) throws ServletException, IOException {
        if (ruta.equals("/admin/clientes")) {
            try {
                req.setAttribute("clientes", servicio.listarClientes(token(req), req.getParameter("filtro")));
            } catch (IOException | RuntimeException e) {
                req.setAttribute("clientes", List.of());
                if (req.getAttribute("error") == null) req.setAttribute("error", mensaje(e));
            }
            req.setAttribute("filtro", req.getParameter("filtro"));
        }
        req.setAttribute("usuario", req.getSession().getAttribute("usuario"));
        String jsp = switch (ruta) {
            case "/perfil" -> "perfil";
            case "/comprobante" -> "comprobante";
            case "/admin/clientes" -> "clientes";
            default -> "admin-qr";
        };
        req.getRequestDispatcher("/WEB-INF/jsp/" + jsp + ".jsp").forward(req, res);
    }

    private static Map<String, String> campos(HttpServletRequest req, List<String> nombres) {
        Map<String, String> datos = new LinkedHashMap<>();
        for (String n : nombres) datos.put(n, req.getParameter(n) == null ? "" : req.getParameter(n).strip());
        return datos;
    }

    private static boolean esAdmin(HttpServletRequest req) { return "ADMIN".equals(req.getSession().getAttribute("rol")); }
    private static String token(HttpServletRequest req) { return (String) req.getSession().getAttribute("token"); }
    private static String url(String texto) { return URLEncoder.encode(texto, StandardCharsets.UTF_8); }

    private static String mensaje(Exception e) {
        String m = e.getMessage();
        return m == null || m.isBlank() ? "No se pudo comunicar con EurekaBank." : m;
    }
}
