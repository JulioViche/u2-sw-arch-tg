package ec.edu.monster.servicios;

import ec.edu.monster.BuildConfig;
import ec.edu.monster.modelo.Agencia;
import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.modelo.Establecimiento;
import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.PagoQr;
import ec.edu.monster.modelo.TasaCambio;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public final class ClienteEurekaRest {
    public static final String EMULATOR_URL = "http://10.0.2.2:8080/eurekabank-rest-java-servidor/api/eureka";
    public static final String HOTSPOT_URL = "http://192.168.137.1:8080/eurekabank-rest-java-servidor/api/eureka";
    public static final String LOCAL_WIFI_URL = "http://192.168.9.200:8080/eurekabank-rest-java-servidor/api/eureka";
    public static final String ADB_REVERSE_URL = "http://127.0.0.1:8080/eurekabank-rest-java-servidor/api/eureka";

    private volatile String baseUrl;

    public static boolean isEmulator() {
        return (android.os.Build.BRAND.startsWith("generic") && android.os.Build.DEVICE.startsWith("generic"))
                || android.os.Build.FINGERPRINT.startsWith("generic")
                || android.os.Build.FINGERPRINT.startsWith("unknown")
                || android.os.Build.HARDWARE.contains("goldfish")
                || android.os.Build.HARDWARE.contains("ranchu")
                || android.os.Build.MODEL.contains("google_sdk")
                || android.os.Build.MODEL.contains("Emulator")
                || android.os.Build.MODEL.contains("Android SDK built for x86")
                || android.os.Build.MANUFACTURER.contains("Genymotion")
                || android.os.Build.PRODUCT.contains("sdk_google")
                || android.os.Build.PRODUCT.contains("google_sdk")
                || android.os.Build.PRODUCT.contains("sdk")
                || android.os.Build.PRODUCT.contains("sdk_x86")
                || android.os.Build.PRODUCT.contains("vbox86p")
                || android.os.Build.PRODUCT.contains("emulator")
                || android.os.Build.PRODUCT.contains("simulator");
    }

    public static List<String> getCandidateUrls(String preferredUrl) {
        List<String> list = new ArrayList<>();
        boolean isEmu = isEmulator();

        if (preferredUrl != null && !preferredUrl.trim().isEmpty() && !preferredUrl.contains("10.0.2.2")) {
            list.add(preferredUrl.trim().replaceAll("/+$", ""));
        }

        if (isEmu) {
            list.add(EMULATOR_URL);
            list.add(HOTSPOT_URL);
            list.add(LOCAL_WIFI_URL);
            list.add(ADB_REVERSE_URL);
        } else {
            list.add(HOTSPOT_URL);
            list.add(LOCAL_WIFI_URL);
            list.add(ADB_REVERSE_URL);
            list.add(EMULATOR_URL);
        }

        if (preferredUrl != null && !preferredUrl.trim().isEmpty()) {
            String norm = preferredUrl.trim().replaceAll("/+$", "");
            if (!list.contains(norm)) list.add(norm);
        }

        List<String> unique = new ArrayList<>();
        for (String url : list) {
            if (!unique.contains(url)) {
                unique.add(url);
            }
        }
        return unique;
    }

    public ClienteEurekaRest() {
        this(isEmulator() ? EMULATOR_URL : HOTSPOT_URL);
    }

    public ClienteEurekaRest(String customUrl) {
        String url = (customUrl != null && !customUrl.trim().isEmpty())
                ? customUrl.trim()
                : (isEmulator() ? EMULATOR_URL : HOTSPOT_URL);
        URI uri = URI.create(url);
        if (uri.getHost() == null || !("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalArgumentException("La URL del servidor debe usar HTTP o HTTPS.");
        }
        this.baseUrl = url.replaceAll("/+$", "");
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        if (baseUrl != null) {
            this.baseUrl = baseUrl.replaceAll("/+$", "");
        }
    }

    public String iniciarSesion(String usuario, String contrasena) throws IOException {
        List<String> candidates = getCandidateUrls(this.baseUrl);
        IOException lastError = null;

        for (String candidate : candidates) {
            JSONObject respuesta;
            try {
                respuesta = enviarUrl(candidate, null, "POST", "/login", objeto("usuario", usuario, "contrasena", contrasena), 6000);
            } catch (java.net.SocketException | java.net.SocketTimeoutException | java.net.UnknownHostException e) {
                // Solo se prueba el siguiente candidato si este no es alcanzable.
                lastError = e;
                continue;
            }
            this.baseUrl = candidate;
            // El servidor respondió: {"autenticado":false} sin token significa credenciales inválidas.
            String token = respuesta.optString("token", "");
            return token.isBlank() ? null : token;
        }
        if (lastError != null) throw lastError;
        return null;
    }

    public List<Movimiento> traerMovimientos(String token, String cuenta) throws IOException {
        String ruta = "/movimientos?cuenta=" + URLEncoder.encode(cuenta, StandardCharsets.UTF_8);
        HttpURLConnection conexion = abrir("GET", ruta, null, token);
        try {
            String cuerpo = leerRespuesta(conexion);
            JSONArray filas = new JSONArray(cuerpo);
            List<Movimiento> movimientos = new ArrayList<>();
            for (int i = 0; i < filas.length(); i++) {
                JSONObject fila = filas.getJSONObject(i);
                movimientos.add(new Movimiento(fila.optInt("numero"), fila.optString("cuenta"),
                        fila.optString("fecha"), fila.optString("tipo"), fila.optString("accion"),
                        new BigDecimal(fila.get("importe").toString()),
                        fila.isNull("cuentaReferencia") ? "" : fila.optString("cuentaReferencia")));
            }
            return movimientos;
        } catch (org.json.JSONException | NumberFormatException e) {
            throw new IOException("El servidor envió movimientos con formato inválido.", e);
        } finally { conexion.disconnect(); }
    }

    public List<Cuenta> traerCuentas(String token) throws IOException {
        HttpURLConnection conexion = abrir("GET", "/cuentas", null, token);
        try {
            JSONArray filas = new JSONArray(leerRespuesta(conexion));
            List<Cuenta> cuentas = new ArrayList<>();
            for (int i = 0; i < filas.length(); i++) {
                JSONObject fila = filas.getJSONObject(i);
                cuentas.add(new Cuenta(fila.getString("numero"), fila.getString("moneda"), fila.optString("monedaNombre", ""), new BigDecimal(fila.get("saldo").toString())));
            }
            return cuentas;
        } catch (org.json.JSONException | NumberFormatException e) {
            throw new IOException("El servidor envió cuentas con formato inválido.", e);
        } finally { conexion.disconnect(); }
    }

    public boolean registrarDeposito(String token, String cuenta, BigDecimal importe) throws IOException {
        JSONObject solicitud = objeto("cuenta", cuenta, "importe", importe);
        return enviar(token, "POST", "/depositos", solicitud).optBoolean("registrado", false);
    }

    public boolean registrarRetiro(String token, String cuenta, BigDecimal importe) throws IOException {
        JSONObject solicitud = objeto("cuenta", cuenta, "importe", importe);
        return enviar(token, "POST", "/retiros", solicitud).optBoolean("registrado", false);
    }

    public boolean transferir(String token, String origen, String destino, BigDecimal importe, String claveOperacion) throws IOException {
        JSONObject solicitud = objeto("cuentaOrigen", origen, "cuentaDestino", destino, "importe", importe,
                "claveOperacion", claveOperacion);
        return enviar(token, "POST", "/transferencias", solicitud).optBoolean("registrada", false);
    }

    public void cerrarSesion(String token) throws IOException {
        HttpURLConnection conexion = abrir("POST", "/logout", new JSONObject(), token);
        try {
            int estado = conexion.getResponseCode();
            if (estado < 200 || estado >= 300) throw new IOException(mensajeError(estado, ""));
        } finally { conexion.disconnect(); }
    }

    public TasaCambio convertirMoneda(String token, String origen, String destino, BigDecimal monto) throws IOException {
        String ruta = "/conversion?origen=" + URLEncoder.encode(origen, StandardCharsets.UTF_8)
                + "&destino=" + URLEncoder.encode(destino, StandardCharsets.UTF_8)
                + "&monto=" + URLEncoder.encode(monto.toPlainString(), StandardCharsets.UTF_8);
        HttpURLConnection conexion = abrir("GET", ruta, null, token);
        try {
            JSONObject obj = new JSONObject(leerRespuesta(conexion));
            return new TasaCambio(obj.getString("origen"), obj.getString("destino"),
                    new BigDecimal(obj.get("tasa").toString()), obj.optString("fecha", ""),
                    new BigDecimal(obj.get("montoOriginal").toString()), new BigDecimal(obj.get("montoConvertido").toString()));
        } catch (org.json.JSONException e) {
            throw new IOException("Respuesta de conversión inválida.", e);
        } finally { conexion.disconnect(); }
    }

    public List<Agencia> listarAgencias(String token) throws IOException {
        HttpURLConnection conexion = abrir("GET", "/agencias", null, token);
        try {
            JSONArray filas = new JSONArray(leerRespuesta(conexion));
            List<Agencia> lista = new ArrayList<>();
            for (int i = 0; i < filas.length(); i++) {
                JSONObject o = filas.getJSONObject(i);
                lista.add(new Agencia(o.getString("codigo"), o.getString("nombre"), o.getString("direccion"),
                        o.getString("ciudad"), o.getString("provincia"), o.optString("telefono", ""),
                        o.optString("correo", ""), new BigDecimal(o.get("latitud").toString()),
                        new BigDecimal(o.get("longitud").toString()), o.optString("horario", ""),
                        o.optString("servicios", ""), o.getString("estado")));
            }
            return lista;
        } catch (org.json.JSONException e) {
            throw new IOException("Respuesta de agencias inválida.", e);
        } finally { conexion.disconnect(); }
    }

    public List<Establecimiento> listarEstablecimientos(String token) throws IOException {
        HttpURLConnection conexion = abrir("GET", "/qr/establecimientos", null, token);
        try {
            JSONArray filas = new JSONArray(leerRespuesta(conexion));
            List<Establecimiento> lista = new ArrayList<>();
            for (int i = 0; i < filas.length(); i++) {
                JSONObject o = filas.getJSONObject(i);
                lista.add(new Establecimiento(o.getInt("idEstablecimiento"), o.getString("nombre"),
                        o.getString("ruc"), o.getString("direccion"), o.optString("telefono", ""),
                        o.optString("correo", ""), o.getString("cuentaReceptora"),
                        o.optString("tokenQr", ""), o.getString("estado")));
            }
            return lista;
        } catch (org.json.JSONException e) {
            throw new IOException("Respuesta de establecimientos inválida.", e);
        } finally { conexion.disconnect(); }
    }

    public String generarQrBase64(String token, String tokenQr) throws IOException {
        String ruta = "/qr/base64?tokenQr=" + URLEncoder.encode(tokenQr, StandardCharsets.UTF_8);
        HttpURLConnection conexion = abrir("GET", ruta, null, token);
        try {
            return new JSONObject(leerRespuesta(conexion)).optString("qrBase64", "");
        } catch (org.json.JSONException e) {
            throw new IOException("Respuesta QR inválida.", e);
        } finally { conexion.disconnect(); }
    }

    public PagoQr pagarConQr(String token, String cuentaOrigen, String tokenQr, BigDecimal importe, String claveIdempotencia)
            throws IOException {
        JSONObject solicitud = objeto("cuentaOrigen", cuentaOrigen, "tokenQr", tokenQr,
                "importe", importe, "claveIdempotencia", claveIdempotencia);
        JSONObject o = enviar(token, "POST", "/qr/pagar", solicitud);
        try {
            return new PagoQr(o.getString("referencia"), o.getString("cuentaOrigen"), o.getString("establecimiento"),
                    new BigDecimal(o.get("importe").toString()), o.getString("moneda"),
                    o.getString("estado"), o.optString("fecha", ""));
        } catch (org.json.JSONException e) {
            throw new IOException("Respuesta de pago QR inválida.", e);
        }
    }

    public List<PagoQr> listarPagosQr(String token) throws IOException {
        HttpURLConnection conexion = abrir("GET", "/qr/pagos", null, token);
        try {
            JSONArray filas = new JSONArray(leerRespuesta(conexion));
            List<PagoQr> lista = new ArrayList<>();
            for (int i = 0; i < filas.length(); i++) {
                JSONObject o = filas.getJSONObject(i);
                lista.add(new PagoQr(o.getString("referencia"), o.getString("cuentaOrigen"), o.getString("establecimiento"),
                        new BigDecimal(o.get("importe").toString()), o.getString("moneda"),
                        o.getString("estado"), o.optString("fecha", "")));
            }
            return lista;
        } catch (org.json.JSONException e) {
            throw new IOException("Respuesta de historial QR inválida.", e);
        } finally { conexion.disconnect(); }
    }

    public boolean anularPagoQr(String token, String referencia) throws IOException {
        try {
            JSONObject req = new JSONObject().put("referencia", referencia);
            return enviar(token, "POST", "/qr/anular", req).optBoolean("anulado", false);
        } catch (org.json.JSONException e) {
            throw new IOException("No se pudo preparar la anulación.", e);
        }
    }

    /** Datos del titular de la sesión, incluido su rol (CLIENTE o ADMIN). */
    public JSONObject perfil(String token) throws IOException {
        HttpURLConnection conexion = abrir("GET", "/perfil", null, token);
        try { return new JSONObject(leerRespuesta(conexion)); }
        catch (org.json.JSONException e) { throw new IOException("Respuesta de perfil inválida.", e); }
        finally { conexion.disconnect(); }
    }

    /** ADMIN: códigos QR emitidos, con su comercio y estado. */
    public JSONArray listarCodigosQr(String token) throws IOException {
        HttpURLConnection conexion = abrir("GET", "/qr/codigos", null, token);
        try { return new JSONArray(leerRespuesta(conexion)); }
        catch (org.json.JSONException e) { throw new IOException("Respuesta de códigos QR inválida.", e); }
        finally { conexion.disconnect(); }
    }

    /** ADMIN: emite un QR nuevo para el comercio; el anterior queda inactivo. */
    public JSONObject emitirCodigoQr(String token, int idEstablecimiento) throws IOException {
        try { return enviar(token, "POST", "/qr/emitir", new JSONObject().put("idEstablecimiento", idEstablecimiento)); }
        catch (org.json.JSONException e) { throw new IOException("No se pudo preparar la emisión.", e); }
    }

    /** ADMIN: registra un comercio (nombre, ruc, direccion, telefono, correo, cuentaReceptora) y su primer QR. */
    public JSONObject registrarEstablecimiento(String token, JSONObject datos) throws IOException {
        return enviar(token, "POST", "/qr/establecimientos", datos);
    }

    /** Envía la foto al servidor, que decodifica el QR y devuelve {tokenQr, establecimiento}. */
    public JSONObject leerQr(String token, String imagenBase64) throws IOException {
        try { return enviarUrl(this.baseUrl, token, "POST", "/qr/leer", new JSONObject().put("imagenBase64", imagenBase64), 5000); }
        catch (org.json.JSONException e) { throw new IOException("No se pudo preparar la imagen.", e); }
    }

    /** Cobro con QR dinámico: {establecimiento, ruc, importe, moneda, expira, pagada, vigente}. */
    public JSONObject resolverSolicitudPago(String token, String tokenSolicitud) throws IOException {
        HttpURLConnection conexion = abrir("GET", "/qr/solicitudes/" + URLEncoder.encode(tokenSolicitud, StandardCharsets.UTF_8), null, token);
        try { return new JSONObject(leerRespuesta(conexion)); }
        catch (org.json.JSONException e) { throw new IOException("Respuesta de cobro inválida.", e); }
        finally { conexion.disconnect(); }
    }

    /** Comprobante de un pago QR del cliente. */
    public JSONObject comprobante(String token, String referencia) throws IOException {
        HttpURLConnection conexion = abrir("GET", "/qr/pagos/" + URLEncoder.encode(referencia, StandardCharsets.UTF_8).replace("+", "%20"), null, token);
        try { return new JSONObject(leerRespuesta(conexion)); }
        catch (org.json.JSONException e) { throw new IOException("Respuesta de comprobante inválida.", e); }
        finally { conexion.disconnect(); }
    }

    private static JSONObject objeto(String campo1, Object valor1, String campo2, Object valor2) throws IOException {
        try { return new JSONObject().put(campo1, valor1).put(campo2, valor2); }
        catch (org.json.JSONException e) { throw new IOException("No se pudo preparar la solicitud.", e); }
    }

    private static JSONObject objeto(String c1, Object v1, String c2, Object v2, String c3, Object v3, String c4, Object v4) throws IOException {
        try { return new JSONObject().put(c1, v1).put(c2, v2).put(c3, v3).put(c4, v4); }
        catch (org.json.JSONException e) { throw new IOException("No se pudo preparar la transferencia.", e); }
    }

    private JSONObject enviar(String metodo, String ruta, JSONObject cuerpo) throws IOException {
        return enviar(null, metodo, ruta, cuerpo);
    }

    private JSONObject enviar(String token, String metodo, String ruta, JSONObject cuerpo) throws IOException {
        return enviarUrl(this.baseUrl, token, metodo, ruta, cuerpo, 3000);
    }

    private JSONObject enviarUrl(String urlBase, String token, String metodo, String ruta, JSONObject cuerpo, int timeoutMs) throws IOException {
        HttpURLConnection conexion = abrirUrl(urlBase, metodo, ruta, cuerpo, token, timeoutMs);
        try { return new JSONObject(leerRespuesta(conexion)); }
        catch (org.json.JSONException e) { throw new IOException("El servidor envió una respuesta inválida.", e); }
        finally { conexion.disconnect(); }
    }

    private HttpURLConnection abrir(String metodo, String ruta, JSONObject cuerpo) throws IOException {
        return abrir(metodo, ruta, cuerpo, null);
    }

    private HttpURLConnection abrir(String metodo, String ruta, JSONObject cuerpo, String token) throws IOException {
        return abrirUrl(this.baseUrl, metodo, ruta, cuerpo, token, 3000);
    }

    private HttpURLConnection abrirUrl(String urlBase, String metodo, String ruta, JSONObject cuerpo, String token, int timeoutMs) throws IOException {
        URL url = URI.create(urlBase + ruta).toURL();
        HttpURLConnection conexion = (HttpURLConnection) url.openConnection();
        conexion.setRequestMethod(metodo);
        conexion.setConnectTimeout(timeoutMs);
        conexion.setReadTimeout(8000);
        conexion.setRequestProperty("Accept", "application/json");
        if (token != null && !token.isBlank()) conexion.setRequestProperty("Authorization", "Bearer " + token);
        if (cuerpo != null) {
            conexion.setDoOutput(true);
            conexion.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            try (var salida = conexion.getOutputStream()) { salida.write(cuerpo.toString().getBytes(StandardCharsets.UTF_8)); }
            catch (IOException e) { conexion.disconnect(); throw e; }
        }
        return conexion;
    }

    /** Usa el mensaje {"error": ...} del servidor; los 401 conservan "HTTP 401" para cerrar la sesión local. */
    private static String mensajeError(int estado, String cuerpo) {
        if (estado == 401) return "Sesión caducada o no iniciada (HTTP 401).";
        String detalle = "";
        try { detalle = new JSONObject(cuerpo).optString("error", ""); } catch (org.json.JSONException ignorada) { }
        if (!detalle.isBlank()) return detalle;
        if (estado == 403) return "No tiene permiso para esta operación (HTTP 403).";
        return estado >= 500 ? "El servidor de EurekaBank tuvo un problema y no completó la operación. Inténtelo en unos minutos." : "El servidor rechazó la solicitud (HTTP " + estado + ").";
    }

    private static String leerRespuesta(HttpURLConnection conexion) throws IOException {
        int estado = conexion.getResponseCode();
        InputStream flujo = estado >= 200 && estado < 300 ? conexion.getInputStream() : conexion.getErrorStream();
        if (flujo == null) throw new IOException(mensajeError(estado, ""));
        try (BufferedReader lector = new BufferedReader(new InputStreamReader(flujo, StandardCharsets.UTF_8))) {
            StringBuilder texto = new StringBuilder();
            String linea;
            while ((linea = lector.readLine()) != null) texto.append(linea);
            if (estado < 200 || estado >= 300) throw new IOException(mensajeError(estado, texto.toString()));
            return texto.toString();
        }
    }
}
