package ec.edu.monster.servicios;

import ec.edu.monster.BuildConfig;
import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.Cuenta;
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
    public static final String EMULATOR_URL = "http://10.0.2.2:8080/WS_EurekaBank_REST_JAVA/api/eureka";
    public static final String HOTSPOT_URL = "http://192.168.137.1:8080/WS_EurekaBank_REST_JAVA/api/eureka";
    public static final String LOCAL_WIFI_URL = "http://192.168.9.200:8080/WS_EurekaBank_REST_JAVA/api/eureka";
    public static final String ADB_REVERSE_URL = "http://127.0.0.1:8080/WS_EurekaBank_REST_JAVA/api/eureka";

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
            try {
                this.baseUrl = candidate;
                JSONObject respuesta = enviarUrl(candidate, null, "POST", "/login", objeto("usuario", usuario, "contrasena", contrasena), 6000);
                String token = respuesta.optString("token", null);
                if (token != null && !token.isBlank()) {
                    return token;
                }
            } catch (IOException e) {
                lastError = e;
            }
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
                        new BigDecimal(fila.get("importe").toString())));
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
            if (estado < 200 || estado >= 300) throw new IOException("El servidor respondió HTTP " + estado + ".");
        } finally { conexion.disconnect(); }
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

    private static String leerRespuesta(HttpURLConnection conexion) throws IOException {
        int estado = conexion.getResponseCode();
        InputStream flujo = estado >= 200 && estado < 300 ? conexion.getInputStream() : conexion.getErrorStream();
        if (flujo == null) throw new IOException("El servidor respondió HTTP " + estado + ".");
        try (BufferedReader lector = new BufferedReader(new InputStreamReader(flujo, StandardCharsets.UTF_8))) {
            StringBuilder texto = new StringBuilder();
            String linea;
            while ((linea = lector.readLine()) != null) texto.append(linea);
            if (estado < 200 || estado >= 300) throw new IOException("El servidor respondió HTTP " + estado + ".");
            return texto.toString();
        }
    }
}
