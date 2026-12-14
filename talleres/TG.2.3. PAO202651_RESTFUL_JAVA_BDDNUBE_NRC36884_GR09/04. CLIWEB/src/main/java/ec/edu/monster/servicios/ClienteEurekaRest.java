package ec.edu.monster.servicios;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import ec.edu.monster.modelo.Agencia;
import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.modelo.Establecimiento;
import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.PagoQr;
import ec.edu.monster.modelo.TasaCambio;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

public final class ClienteEurekaRest {
    private static final String URL_PREDETERMINADA = "http://127.0.0.1:8080/eurekabank-rest-java-servidor/api/eureka";
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule());
    private final String baseUrl;

    public ClienteEurekaRest() {
        String url = java.util.Optional.ofNullable(System.getenv("EUREKABANK_REST_URL")).filter(v -> !v.isBlank()).orElse(URL_PREDETERMINADA).strip();
        URI uri = URI.create(url);
        if (uri.getHost() == null || !("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalArgumentException("EUREKABANK_REST_URL debe ser una URL HTTP o HTTPS.");
        }
        baseUrl = url.replaceAll("/+$", "");
    }

    public String iniciarSesion(String usuario, String contrasena) throws IOException, InterruptedException {
        return enviar("POST", "/login", Map.of("usuario", usuario, "contrasena", contrasena)).path("token").asText(null);
    }

    public List<Movimiento> traerMovimientos(String token, String cuenta) throws IOException, InterruptedException {
        String url = baseUrl + "/movimientos?cuenta=" + URLEncoder.encode(cuenta, StandardCharsets.UTF_8);
        HttpResponse<String> respuesta = http.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8))
                .header("Authorization", "Bearer " + token).GET().build(), HttpResponse.BodyHandlers.ofString());
        revisar(respuesta);
        return json.readValue(respuesta.body(), new TypeReference<>() { });
    }

    public List<Cuenta> traerCuentas(String token) throws IOException, InterruptedException {
        HttpResponse<String> respuesta = http.send(HttpRequest.newBuilder(URI.create(baseUrl + "/cuentas")).timeout(Duration.ofSeconds(8))
                .header("Authorization", "Bearer " + token).GET().build(), HttpResponse.BodyHandlers.ofString());
        revisar(respuesta);
        return json.readValue(respuesta.body(), new TypeReference<>() { });
    }

    public boolean registrarDeposito(String token, String cuenta, BigDecimal importe) throws IOException, InterruptedException {
        return enviar(token, "POST", "/depositos", Map.of("cuenta", cuenta, "importe", importe)).path("registrado").asBoolean(false);
    }

    public boolean registrarRetiro(String token, String cuenta, BigDecimal importe) throws IOException, InterruptedException {
        return enviar(token, "POST", "/retiros", Map.of("cuenta", cuenta, "importe", importe)).path("registrado").asBoolean(false);
    }

    public boolean transferir(String token, String origen, String destino, BigDecimal importe, String claveOperacion) throws IOException, InterruptedException {
        return enviar(token, "POST", "/transferencias", Map.of("cuentaOrigen", origen, "cuentaDestino", destino,
                "importe", importe, "claveOperacion", claveOperacion)).path("registrada").asBoolean(false);
    }

    public void cerrarSesion(String token) throws IOException, InterruptedException { enviar(token, "POST", "/logout", Map.of()); }

    public TasaCambio convertirMoneda(String token, String origen, String destino, BigDecimal monto)
            throws IOException, InterruptedException {
        String url = baseUrl + "/conversion?origen=" + URLEncoder.encode(origen, StandardCharsets.UTF_8)
                + "&destino=" + URLEncoder.encode(destino, StandardCharsets.UTF_8)
                + "&monto=" + URLEncoder.encode(monto.toPlainString(), StandardCharsets.UTF_8);
        return json.readValue(getJson(token, url), TasaCambio.class);
    }

    public List<Agencia> listarAgencias(String token) throws IOException, InterruptedException {
        return json.readValue(getJson(token, baseUrl + "/agencias"), new TypeReference<>() { });
    }

    /** Datos del titular de la sesión, incluido su rol (CLIENTE o ADMIN). */
    public JsonNode perfil(String token) throws IOException, InterruptedException {
        return json.readTree(getJson(token, baseUrl + "/perfil"));
    }

    /** ADMIN: códigos QR emitidos, con su comercio y estado. */
    public JsonNode listarCodigosQr(String token) throws IOException, InterruptedException {
        return json.readTree(getJson(token, baseUrl + "/qr/codigos"));
    }

    /** ADMIN: emite un QR nuevo para el comercio; el anterior queda inactivo. */
    public JsonNode emitirCodigoQr(String token, int idEstablecimiento) throws IOException, InterruptedException {
        return enviar(token, "POST", "/qr/emitir", Map.of("idEstablecimiento", idEstablecimiento));
    }

    /** Token de un cobro con QR dinámico (64 hexadecimales); el QR estático usa un UUID. */
    public static boolean esTokenSolicitud(String tokenQr) {
        return tokenQr != null && tokenQr.strip().replaceFirst("^EUREKABANK\\|PAY\\|", "").matches("[0-9A-Fa-f]{64}");
    }

    /** ADMIN: cobro con QR dinámico; el importe queda fijado en el servidor. */
    public Map<String, Object> crearSolicitudPago(String token, int idEstablecimiento, BigDecimal importe) throws IOException, InterruptedException {
        return json.convertValue(enviar(token, "POST", "/qr/solicitudes", Map.of("idEstablecimiento", idEstablecimiento, "importe", importe)),
                new TypeReference<Map<String, Object>>() { });
    }

    /** Comercio, importe y vigencia de un cobro dinámico. */
    public Map<String, Object> resolverSolicitudPago(String token, String tokenSolicitud) throws IOException, InterruptedException {
        String limpio = tokenSolicitud.strip().replaceFirst("^EUREKABANK\\|PAY\\|", "");
        return json.readValue(getJson(token, baseUrl + "/qr/solicitudes/" + URLEncoder.encode(limpio, StandardCharsets.UTF_8)),
                new TypeReference<Map<String, Object>>() { });
    }

    /** ADMIN: registra un comercio (nombre, ruc, direccion, telefono, correo, cuentaReceptora) y su primer QR. */
    public JsonNode registrarEstablecimiento(String token, Map<String, String> datos) throws IOException, InterruptedException {
        return enviar(token, "POST", "/qr/establecimientos", datos);
    }

    /** ADMIN: clientes del banco (filtro por código, documento o nombre). */
    public JsonNode listarClientes(String token, String filtro) throws IOException, InterruptedException {
        String q = filtro == null || filtro.isBlank() ? "" : "?filtro=" + URLEncoder.encode(filtro.strip(), StandardCharsets.UTF_8);
        return json.readTree(getJson(token, baseUrl + "/admin/clientes" + q));
    }

    /** ADMIN: datos de un cliente con sus cuentas. */
    public JsonNode obtenerCliente(String token, String codigo) throws IOException, InterruptedException {
        return json.readTree(getJson(token, baseUrl + "/admin/clientes/" + URLEncoder.encode(codigo, StandardCharsets.UTF_8)));
    }

    /** ADMIN: registra un cliente con su primera cuenta y su usuario de acceso. */
    public JsonNode registrarCliente(String token, Map<String, String> datos) throws IOException, InterruptedException {
        return enviar(token, "POST", "/admin/clientes", datos);
    }

    /** Comprobante de un pago QR del cliente. */
    public JsonNode comprobante(String token, String referencia) throws IOException, InterruptedException {
        return json.readTree(getJson(token, baseUrl + "/qr/pagos/" + URLEncoder.encode(referencia, StandardCharsets.UTF_8).replace("+", "%20")));
    }

    public List<Establecimiento> listarEstablecimientos(String token) throws IOException, InterruptedException {
        return json.readValue(getJson(token, baseUrl + "/qr/establecimientos"), new TypeReference<>() { });
    }

    public String generarQrBase64(String token, String tokenQr) throws IOException, InterruptedException {
        String url = baseUrl + "/qr/base64?tokenQr=" + URLEncoder.encode(tokenQr, StandardCharsets.UTF_8);
        return json.readTree(getJson(token, url)).path("qrBase64").asText("");
    }

    public PagoQr pagarConQr(String token, String cuentaOrigen, String tokenQr, BigDecimal importe, String claveIdempotencia)
            throws IOException, InterruptedException {
        JsonNode node = enviar(token, "POST", "/qr/pagar", Map.of(
                "cuentaOrigen", cuentaOrigen,
                "tokenQr", tokenQr,
                "importe", importe,
                "claveIdempotencia", claveIdempotencia));
        return json.treeToValue(node, PagoQr.class);
    }

    public List<PagoQr> listarPagosQr(String token) throws IOException, InterruptedException {
        return json.readValue(getJson(token, baseUrl + "/qr/pagos"), new TypeReference<>() { });
    }

    public boolean anularPagoQr(String token, String referencia) throws IOException, InterruptedException {
        return enviar(token, "POST", "/qr/anular", Map.of("referencia", referencia)).path("anulado").asBoolean(false);
    }

    private String getJson(String token, String url) throws IOException, InterruptedException {
        HttpResponse<String> respuesta = http.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
                .header("Authorization", "Bearer " + token).GET().build(), HttpResponse.BodyHandlers.ofString());
        revisar(respuesta);
        return respuesta.body();
    }

    private JsonNode enviar(String metodo, String ruta, Object cuerpo) throws IOException, InterruptedException {
        return enviar(null, metodo, ruta, cuerpo);
    }

    private JsonNode enviar(String token, String metodo, String ruta, Object cuerpo) throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + ruta)).timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/json");
        if (token != null && !token.isBlank()) builder.header("Authorization", "Bearer " + token);
        HttpRequest solicitud = builder
                .method(metodo, HttpRequest.BodyPublishers.ofString(json.writeValueAsString(cuerpo))).build();
        HttpResponse<String> respuesta = http.send(solicitud, HttpResponse.BodyHandlers.ofString());
        revisar(respuesta);
        return json.readTree(respuesta.body());
    }

    /** Si el servidor rechaza la petición, usa su mensaje {"error": ...}; los 401 conservan "HTTP 401" para cerrar la sesión local. */
    private void revisar(HttpResponse<String> respuesta) throws IOException {
        int estado = respuesta.statusCode();
        if (estado >= 200 && estado < 300) return;
        if (estado == 401) throw new IOException("Sesión caducada o no iniciada (HTTP 401).");
        String detalle = "";
        try { detalle = json.readTree(respuesta.body()).path("error").asText(""); } catch (IOException | RuntimeException ignorada) { }
        if (detalle.isBlank()) detalle = estado == 403 ? "No tiene permiso para esta operación (HTTP 403)." : "El servidor respondió HTTP " + estado + ".";
        throw new IOException(detalle);
    }
}
