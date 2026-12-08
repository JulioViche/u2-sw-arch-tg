package ec.edu.monster.servicios;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.Cuenta;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public final class ClienteEurekaRest {
    private static final String URL_PREDETERMINADA = "http://127.0.0.1:10080/EurekaBankRest/api";
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule());
    private final String baseUrl;

    public ClienteEurekaRest() {
        String url = endpointConfigurado().strip();
        URI uri = URI.create(url);
        if (uri.getHost() == null || !("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalArgumentException("EUREKABANK_REST_URL debe ser una URL HTTP o HTTPS.");
        }
        baseUrl = url.replaceAll("/+$", "");
    }

    private static String endpointConfigurado() {
        Properties configuracion = new Properties();
        try (InputStream archivo = ClienteEurekaRest.class.getResourceAsStream("/.env")) {
            if (archivo != null) configuracion.load(archivo);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer la configuración .env.", e);
        }
        String url = System.getenv("EUREKABANK_REST_URL");
        if (url != null && !url.isBlank()) return url;
        String ipHotspot = configuracion.getProperty("HOTSPOT_SERVER_IP");
        if (ipHotspot != null && !ipHotspot.isBlank()) {
            return "http://" + ipHotspot.strip() + ":10080/EurekaBankRest/api";
        }
        return URL_PREDETERMINADA;
    }

    public String iniciarSesion(String usuario, String contrasena) throws IOException, InterruptedException {
        var respuesta = solicitar(null, "POST", "/sesion", Map.of("usuario", usuario, "contrasena", contrasena));
        if (respuesta.statusCode() == 401) return null;
        revisar(respuesta);
        var cookie = respuesta.headers().allValues("Set-Cookie").stream().filter(c -> c.startsWith("JSESSIONID="))
                .map(c -> c.split(";", 2)[0]).findFirst().orElseThrow(() -> new IOException("Falta la sesi\u00f3n REST."));
        var body = json.readTree(respuesta.body());
        String rol = body.path("rol").asText("");
        return body.path("csrfToken").asText() + ";" + cookie + ";" + rol;
    }

    private long idCuenta(String token, String numero) throws IOException, InterruptedException {
        for (var fila : enviar(token, "GET", "/cuentas", null))
            if (fila.path("numeroCuenta").asText().equals(numero)) return fila.path("idCuenta").asLong();
        throw new IOException("Cuenta no disponible.");
    }

    public List<Cuenta> traerCuentas(String token) throws IOException, InterruptedException {
        var filas = json.createArrayNode();
        for (var f : enviar(token, "GET", "/cuentas", null))
            if ("ACTIVA".equals(f.path("estado").asText())) filas.addObject()
                    .put("numero", f.path("numeroCuenta").asText()).put("moneda", f.path("moneda").asText())
                    .put("monedaNombre", f.path("moneda").asText()).put("saldo", f.path("saldo").decimalValue());
        return json.convertValue(filas, new TypeReference<>() {});
    }

    public List<Movimiento> traerMovimientos(String token, String cuenta) throws IOException, InterruptedException {
        var filas = json.createArrayNode();
        for (var f : enviar(token, "GET", "/cuentas/" + idCuenta(token, cuenta) + "/movimientos", null)) {
            String tipo = f.path("tipo").asText();
            String fecha = f.path("fecha").asText();
            filas.addObject().put("numero", f.path("idMovimiento").asInt()).put("cuenta", cuenta)
                .put("fecha", fecha.split("T", 2)[0]).put("tipo", tipo)
                .put("accion", tipo.equals("DEPOSITO") || tipo.equals("TRANSFERENCIA_ENTRADA") ? "INGRESO" : "SALIDA")
                .put("importe", f.path("valor").decimalValue());
        }
        return json.convertValue(filas, new TypeReference<>() {});
    }

    public boolean registrarDeposito(String token, String cuenta, BigDecimal importe) throws IOException, InterruptedException {
        return operacion(token, cuenta, "depositos", Map.of("importe", importe));
    }

    public boolean registrarRetiro(String token, String cuenta, BigDecimal importe) throws IOException, InterruptedException {
        return operacion(token, cuenta, "retiros", Map.of("importe", importe));
    }

    public boolean transferir(String token, String origen, String destino, BigDecimal importe, String claveOperacion)
            throws IOException, InterruptedException {
        return operacion(token, origen, "transferencias", Map.of("cuentaDestino", destino, "importe", importe));
    }

    private boolean operacion(String token, String cuenta, String tipo, Object datos) throws IOException, InterruptedException {
        enviar(token, "POST", "/cuentas/" + idCuenta(token, cuenta) + "/" + tipo, datos);
        return true;
    }

    public void cerrarSesion(String token) throws IOException, InterruptedException {
        enviar(token, "DELETE", "/sesion", null);
    }

    public JsonNode perfil(String token) throws IOException, InterruptedException {
        return enviar(token, "GET", "/perfil", null);
    }

    public JsonNode comercios(String token) throws IOException, InterruptedException {
        return enviar(token, "GET", "/comercios", null);
    }

    public JsonNode codigosQr(String token) throws IOException, InterruptedException {
        return enviar(token, "GET", "/codigos-qr", null);
    }

    public long emitirCodigoQr(String token, long idEstablecimiento) throws IOException, InterruptedException {
        return enviar(token, "POST", "/codigos-qr", Map.of("idEstablecimiento", idEstablecimiento)).path("idQr").asLong();
    }

    public byte[] imagenQr(String token, long idQr) throws IOException, InterruptedException {
        String[] partes = token.split(";", 3);
        var respuesta = http.send(HttpRequest.newBuilder(URI.create(baseUrl + "/codigos-qr/" + idQr + "/imagen")).timeout(Duration.ofSeconds(20))
                .header("X-CSRF-Token", partes[0]).header("Cookie", partes[1]).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
        if (respuesta.statusCode() >= 200 && respuesta.statusCode() < 300) return respuesta.body();
        String mensaje = null;
        try { mensaje = json.readTree(respuesta.body()).path("mensaje").asText(null); } catch (Exception ignorada) {}
        throw new IOException(mensaje != null ? mensaje : "EurekaBank respondi\u00f3 HTTP " + respuesta.statusCode() + ".");
    }

    public static String rolDeToken(String token) {
        if (token == null) return "";
        String[] partes = token.split(";", 3);
        return partes.length >= 3 ? partes[2] : "";
    }

    // ---- Mashup: conversión de divisas, pagos con QR y agencias (API /conversion, /pagos, /agencias) ----
    public static final String PREFIJO_QR = "EUREKABANK|PAY|";

    public JsonNode convertir(String token, BigDecimal importe, String origen, String destino) throws IOException, InterruptedException {
        return enviar(token, "GET", "/conversion?importe=" + importe.toPlainString() + "&origen=" + codificar(origen.strip())
                + "&destino=" + codificar(destino.strip()), null);
    }

    public JsonNode agencias(String token) throws IOException, InterruptedException {
        return enviar(token, "GET", "/agencias", null);
    }

    /** Acepta el contenido del QR ("EUREKABANK|PAY|uuid") o solo el uuid; devuelve comercio y claveIdempotencia. */
    public JsonNode consultarPagoQr(String token, String contenidoQr) throws IOException, InterruptedException {
        return enviar(token, "POST", "/pagos/consulta", Map.of("token", tokenQr(contenidoQr)));
    }

    public String pagarQr(String token, String cuenta, String contenidoQr, BigDecimal importe, String clave)
            throws IOException, InterruptedException {
        return enviar(token, "POST", "/pagos", Map.of("idCuenta", idCuenta(token, cuenta), "token", tokenQr(contenidoQr),
                "importe", importe, "claveIdempotencia", clave)).path("referencia").asText();
    }

    public JsonNode pagos(String token) throws IOException, InterruptedException {
        return enviar(token, "GET", "/pagos", null);
    }

    public void anularPago(String token, String referencia) throws IOException, InterruptedException {
        enviar(token, "POST", "/pagos/" + codificar(referencia) + "/anulacion", null);
    }

    /** El servidor decodifica la imagen PNG/JPG y devuelve el contenido del QR. */
    public String leerQr(String token, byte[] imagen) throws IOException, InterruptedException {
        String[] partes = token.split(";", 3);
        var respuesta = http.send(HttpRequest.newBuilder(URI.create(baseUrl + "/codigos-qr/leer")).timeout(Duration.ofSeconds(20))
                .header("X-CSRF-Token", partes[0]).header("Cookie", partes[1]).header("Content-Type", "application/octet-stream")
                .POST(HttpRequest.BodyPublishers.ofByteArray(imagen)).build(), HttpResponse.BodyHandlers.ofString());
        revisar(respuesta);
        return json.readTree(respuesta.body()).path("contenido").asText();
    }

    public static String tokenQr(String contenido) {
        String valor = contenido.strip();
        if (valor.startsWith(PREFIJO_QR)) valor = valor.substring(PREFIJO_QR.length());
        try {
            return java.util.UUID.fromString(valor).toString();
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("El código QR no es de EurekaBank.");
        }
    }

    /** Distancia en km entre dos coordenadas (fórmula de Haversine). */
    public static double distanciaKm(double lat1, double lon1, double lat2, double lon2) {
        double a = Math.pow(Math.sin(Math.toRadians(lat2 - lat1) / 2), 2) + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(Math.toRadians(lon2 - lon1) / 2), 2);
        return 6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private static String codificar(String valor) {
        return java.net.URLEncoder.encode(valor, java.nio.charset.StandardCharsets.UTF_8);
    }

    private JsonNode enviar(String token, String metodo, String ruta, Object datos) throws IOException, InterruptedException {
        var respuesta = solicitar(token, metodo, ruta, datos);
        revisar(respuesta);
        return json.readTree(respuesta.body());
    }

    private HttpResponse<String> solicitar(String token, String metodo, String ruta, Object datos)
            throws IOException, InterruptedException {
        var builder = HttpRequest.newBuilder(URI.create(baseUrl + ruta)).timeout(Duration.ofSeconds(8));
        if (token != null) {
            String[] partes = token.split(";", 3);
            if (partes.length < 2) throw new IOException("Sesi\u00f3n inv\u00e1lida.");
            builder.header("X-CSRF-Token", partes[0]).header("Cookie", partes[1]);
        }
        if (datos != null) builder.header("Content-Type", "application/json");
        return http.send(builder.method(metodo, datos == null ? HttpRequest.BodyPublishers.noBody() :
                HttpRequest.BodyPublishers.ofString(json.writeValueAsString(datos))).build(), HttpResponse.BodyHandlers.ofString());
    }

    private static void revisar(HttpResponse<String> respuesta) throws IOException {
        if (respuesta.statusCode() >= 200 && respuesta.statusCode() < 300) return;
        String mensaje = null;
        try {
            mensaje = new ObjectMapper().readTree(respuesta.body()).path("mensaje").asText(null);
        } catch (IOException ignorada) {
            // El cuerpo no es JSON: se usa el código HTTP.
        }
        throw new IOException(mensaje != null ? mensaje : "EurekaBank respondió HTTP " + respuesta.statusCode() + ".");
    }
}
