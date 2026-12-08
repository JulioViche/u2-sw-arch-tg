package ec.edu.monster.controlador;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ec.edu.monster.servicios.ClienteEurekaRest;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;

/** Bloques del Mashup en la web: conversión de divisas, pagos con código QR y localizador de agencias. */
@WebServlet({"/conversion", "/pago-qr", "/pagos", "/pagos/consultar", "/pagos/confirmar", "/pagos/anular",
        "/pagos/historial", "/pago/comprobante", "/agencias"})
@MultipartConfig(maxFileSize = 12 * 1024 * 1024)
public class ServletMashup extends HttpServlet {
    private final ClienteEurekaRest cliente = new ClienteEurekaRest();
    private final ObjectMapper json = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        HttpSession sesion = sesion(req, res);
        if (sesion == null) return;
        String ruta = req.getServletPath();
        try {
            switch (ruta) {
                case "/conversion" -> vista(req, res, sesion, "conversion.jsp");
                case "/pago-qr" -> vista(req, res, sesion, "pago-qr.jsp");
                case "/pagos" -> res.sendRedirect(req.getContextPath() + "/pagos/historial");
                case "/pagos/historial" -> mostrarPagos(req, res, sesion);
                case "/pago/comprobante" -> mostrarComprobante(req, res, sesion);
                case "/agencias" -> {
                    // Se escapa "<" para que ningún dato pueda cerrar la etiqueta <script> donde se incrusta.
                    req.setAttribute("agenciasJson", json.writeValueAsString(cliente.agencias((String) sesion.getAttribute("token")))
                            .replace("<", "\\u003c"));
                    vista(req, res, sesion, "agencias.jsp");
                }
                default -> res.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fallo(req, res, sesion, e);
        } catch (Exception e) {
            fallo(req, res, sesion, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        HttpSession sesion = sesion(req, res);
        if (sesion == null) return;
        req.setCharacterEncoding("UTF-8");
        if (!csrfValido(sesion, req.getParameter("csrfToken"))) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "Token CSRF inválido");
            return;
        }
        String token = (String) sesion.getAttribute("token");
        switch (req.getServletPath()) {
            case "/conversion" -> {
                try {
                    BigDecimal importe = new BigDecimal(req.getParameter("importe"));
                    String origen = req.getParameter("origen");
                    String destino = req.getParameter("destino");
                    JsonNode resultado = cliente.convertir(token, importe, origen, destino);
                    req.setAttribute("importe", importe.toPlainString());
                    req.setAttribute("origen", origen);
                    req.setAttribute("destino", destino);
                    req.setAttribute("conversion", json.convertValue(resultado, new TypeReference<Map<String, Object>>() {}));
                    req.setAttribute("cuentas", sesion.getAttribute("cuentas"));
                    vista(req, res, sesion, "conversion.jsp");
                } catch (NumberFormatException e) {
                    req.setAttribute("importe", req.getParameter("importe"));
                    req.setAttribute("origen", req.getParameter("origen"));
                    req.setAttribute("destino", req.getParameter("destino"));
                    req.setAttribute("error", "Ingrese un importe decimal válido.");
                    vista(req, res, sesion, "conversion.jsp");
                } catch (Exception e) {
                    fallo(req, res, sesion, e);
                }
            }
            case "/pagos/consultar" -> {
                try {
                    String contenido = req.getParameter("contenido");
                    Part imagen = req.getPart("imagen");
                    if (imagen != null && imagen.getSize() > 0) {
                        try (var flujo = imagen.getInputStream()) {
                            contenido = cliente.leerQr(token, flujo.readAllBytes());
                        }
                    }
                    if (contenido == null || contenido.isBlank()) {
                        throw new IllegalArgumentException("Escanee, suba o escriba un código QR.");
                    }
                    JsonNode pendiente = cliente.consultarPagoQr(token, contenido);
                    req.setAttribute("establecimiento", json.convertValue(pendiente.path("comercio"), Map.class));
                    req.setAttribute("clave", pendiente.path("claveIdempotencia").asText());
                    req.setAttribute("contenido", ClienteEurekaRest.tokenQr(contenido));
                    req.setAttribute("cuentas", cliente.traerCuentas(token));
                    vista(req, res, sesion, "confirmar-pago.jsp");
                } catch (Exception e) {
                    req.setAttribute("error", mensaje(e));
                    req.setAttribute("cuentas", sesion.getAttribute("cuentas"));
                    vista(req, res, sesion, "pago-qr.jsp");
                }
            }
            case "/pagos/confirmar" -> {
                try {
                    BigDecimal importe = new BigDecimal(req.getParameter("importe"));
                    if (importe.signum() <= 0 || importe.scale() > 2) {
                        throw new IllegalArgumentException("Use un importe positivo de hasta dos decimales.");
                    }
                    String referencia = cliente.pagarQr(token, req.getParameter("cuenta"), req.getParameter("contenido"),
                            importe, req.getParameter("clave"));
                    res.sendRedirect(req.getContextPath() + "/pago/comprobante?referencia=" + codificar(referencia));
                } catch (NumberFormatException e) {
                    req.setAttribute("mensajeError", "Ingrese un importe decimal válido.");
                    vista(req, res, sesion, "pago-error.jsp");
                } catch (Exception e) {
                    req.setAttribute("mensajeError", mensaje(e));
                    vista(req, res, sesion, "pago-error.jsp");
                }
            }
            case "/pagos/anular" -> {
                try {
                    cliente.anularPago(token, req.getParameter("referencia"));
                    res.sendRedirect(req.getContextPath() + "/pagos/historial?anulacion=exito");
                } catch (Exception e) {
                    res.sendRedirect(req.getContextPath() + "/pagos/historial?anulacion=error&mensaje=" + codificar(mensaje(e)));
                }
            }
            default -> res.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void mostrarPagos(HttpServletRequest req, HttpServletResponse res, HttpSession sesion)
            throws ServletException, IOException, InterruptedException {
        List<Map<String, Object>> pagos = json.convertValue(cliente.pagos((String) sesion.getAttribute("token")),
                new TypeReference<List<Map<String, Object>>>() {});
        pagos.forEach(ServletMashup::formatearPago);
        req.setAttribute("pagos", pagos);
        vista(req, res, sesion, "historial-pagos.jsp");
    }

    private void mostrarComprobante(HttpServletRequest req, HttpServletResponse res, HttpSession sesion)
            throws ServletException, IOException, InterruptedException {
        String referencia = req.getParameter("referencia");
        JsonNode pagos = cliente.pagos((String) sesion.getAttribute("token"));
        for (JsonNode pago : pagos) {
            if (pago.path("referencia").asText().equals(referencia)) {
                @SuppressWarnings("unchecked")
                Map<String, Object> datos = json.convertValue(pago, Map.class);
                formatearPago(datos);
                req.setAttribute("pago", datos);
                vista(req, res, sesion, "comprobante.jsp");
                return;
            }
        }
        req.setAttribute("mensajeError", "No se encontró el comprobante solicitado.");
        vista(req, res, sesion, "pago-error.jsp");
    }

    /** La versión de JSTL incluida en Payara no formatea números: se preparan los textos en el servidor. */
    private static void formatearPago(Map<String, Object> pago) {
        Object importe = pago.get("importe");
        BigDecimal valor = BigDecimal.ZERO;
        if (importe instanceof Number numero) {
            valor = new BigDecimal(numero.toString());
        } else if (importe != null) {
            try {
                valor = new BigDecimal(importe.toString());
            } catch (NumberFormatException ignorado) {
                // Se conserva cero si el API envía un valor no numérico.
            }
        }
        var formato = java.text.NumberFormat.getNumberInstance(java.util.Locale.forLanguageTag("es-EC"));
        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);
        pago.put("importeTexto", formato.format(valor));

        Object fecha = pago.get("fechaPago");
        if (fecha != null) {
            String texto = fecha.toString();
            if (texto.length() > 16) texto = texto.substring(0, 16);
            pago.put("fechaTexto", texto.replace('T', ' '));
        }
    }

    private void fallo(HttpServletRequest req, HttpServletResponse res, HttpSession sesion, Exception e)
            throws ServletException, IOException {
        if (e instanceof InterruptedException) Thread.currentThread().interrupt();
        if (e.getMessage() != null && (e.getMessage().contains("HTTP 401") || e.getMessage().contains("Inicie sesión"))) {
            sesion.invalidate();
            res.sendRedirect(req.getContextPath() + "/login?expirada=1");
            return;
        }
        String mensaje = mensaje(e);
        switch (req.getServletPath()) {
            case "/conversion" -> {
                req.setAttribute("importe", req.getParameter("importe"));
                req.setAttribute("origen", req.getParameter("origen"));
                req.setAttribute("destino", req.getParameter("destino"));
                req.setAttribute("error", mensaje);
                vista(req, res, sesion, "conversion.jsp");
            }
            case "/pagos/consultar" -> {
                req.setAttribute("error", mensaje);
                req.setAttribute("cuentas", sesion.getAttribute("cuentas"));
                vista(req, res, sesion, "pago-qr.jsp");
            }
            default -> {
                req.setAttribute("mensajeError", mensaje);
                vista(req, res, sesion, "pago-error.jsp");
            }
        }
    }

    private static String mensaje(Exception e) {
        if (e instanceof IllegalArgumentException || e instanceof IOException) {
            String texto = e.getMessage();
            if (texto != null && !texto.isBlank()) return texto;
        }
        return "No se pudo comunicar con EurekaBank.";
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor == null ? "" : valor, StandardCharsets.UTF_8);
    }

    private static void vista(HttpServletRequest req, HttpServletResponse res, HttpSession sesion, String jsp)
            throws ServletException, IOException {
        req.setAttribute("usuario", sesion.getAttribute("usuario"));
        req.setAttribute("csrfToken", sesion.getAttribute("csrfToken"));
        req.getRequestDispatcher("/WEB-INF/vista/" + jsp).forward(req, res);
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
