package ec.edu.monster.servicios;

import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.modelo.Movimiento;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLPeerUnverifiedException;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Cliente de la API REST de TG.2.3 (EurekaBankRest/api): sesión con cookie y token CSRF,
 * operaciones bancarias y bloques del Mashup (conversión, pagos QR y agencias).
 */
public final class ClienteEurekaRest {
    public static final String PREFIJO_QR = "EUREKABANK|PAY|";

    private final SSLSocketFactory tls;
    private final X509Certificate certificadoServidor;
    private volatile String baseUrl;

    /**
     * @param certificadoPem certificado autofirmado de Payara (res/raw). Se confía solo en él, además de las CA del sistema;
     *                       como su CN es "localhost", se acepta la IP del servidor únicamente si presenta ese mismo certificado.
     */
    public ClienteEurekaRest(String url, InputStream certificadoPem) {
        setBaseUrl(url);
        try (InputStream pem = certificadoPem) {
            certificadoServidor = (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(pem);
            KeyStore almacen = KeyStore.getInstance(KeyStore.getDefaultType());
            almacen.load(null, null);
            almacen.setCertificateEntry("payara-eureka", certificadoServidor);
            TrustManagerFactory confianza = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            confianza.init(almacen);
            SSLContext contexto = SSLContext.getInstance("TLS");
            contexto.init(null, confianza.getTrustManagers(), null);
            tls = contexto.getSocketFactory();
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo cargar el certificado del servidor.", e);
        }
    }

    public String getBaseUrl() { return baseUrl; }

    public void setBaseUrl(String url) {
        String limpia = url == null ? "" : url.trim().replaceAll("/+$", "");
        URI uri = URI.create(limpia);
        if (uri.getHost() == null || !("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme())))
            throw new IllegalArgumentException("La URL del servidor debe usar HTTP o HTTPS.");
        baseUrl = limpia;
    }

    /** Devuelve "csrf;JSESSIONID=..." o null si las credenciales son incorrectas. */
    public String iniciarSesion(String usuario, String contrasena) throws IOException {
        HttpURLConnection c = abrir(null, "POST", "/sesion", objeto("usuario", usuario, "contrasena", contrasena).toString().getBytes(StandardCharsets.UTF_8), "application/json");
        try {
            if (c.getResponseCode() == 401) return null;
            JSONObject r = new JSONObject(leer(c));
            String cookie = null;
            List<String> cabeceras = c.getHeaderFields().get("Set-Cookie");
            if (cabeceras != null) for (String h : cabeceras) if (h.startsWith("JSESSIONID=")) cookie = h.split(";", 2)[0];
            if (cookie == null) throw new IOException("Falta la sesi\u00f3n REST.");
            return r.getString("csrfToken") + ";" + cookie + ";" + r.optString("rol", "");
        } catch (JSONException e) {
            throw new IOException("Respuesta de inicio de sesión inválida.", e);
        } finally { c.disconnect(); }
    }

    public List<Cuenta> traerCuentas(String token) throws IOException {
        JSONArray filas = arreglo(token, "GET", "/cuentas", null);
        List<Cuenta> cuentas = new ArrayList<>();
        for (int i = 0; i < filas.length(); i++) {
            JSONObject f = filas.optJSONObject(i);
            if (f != null && "ACTIVA".equals(f.optString("estado")))
                cuentas.add(new Cuenta(f.optString("numeroCuenta"), f.optString("moneda"), f.optString("moneda"),
                        new BigDecimal(f.optString("saldo", "0"))));
        }
        return cuentas;
    }

    public List<Movimiento> traerMovimientos(String token, String cuenta) throws IOException {
        JSONArray filas = arreglo(token, "GET", "/cuentas/" + idCuenta(token, cuenta) + "/movimientos", null);
        List<Movimiento> movimientos = new ArrayList<>();
        for (int i = 0; i < filas.length(); i++) {
            JSONObject f = filas.optJSONObject(i);
            if (f == null) continue;
            String tipo = f.optString("tipo");
            movimientos.add(new Movimiento(f.optInt("idMovimiento"), cuenta, f.optString("fecha").split("T", 2)[0], tipo,
                    tipo.equals("DEPOSITO") || tipo.equals("TRANSFERENCIA_ENTRADA") ? "INGRESO" : "SALIDA",
                    new BigDecimal(f.optString("valor", "0"))));
        }
        return movimientos;
    }

    public boolean registrarDeposito(String token, String cuenta, BigDecimal importe) throws IOException {
        objetoJson(token, "POST", "/cuentas/" + idCuenta(token, cuenta) + "/depositos", objeto("importe", importe));
        return true;
    }

    public boolean registrarRetiro(String token, String cuenta, BigDecimal importe) throws IOException {
        objetoJson(token, "POST", "/cuentas/" + idCuenta(token, cuenta) + "/retiros", objeto("importe", importe));
        return true;
    }

    public boolean transferir(String token, String origen, String destino, BigDecimal importe, String claveOperacion) throws IOException {
        objetoJson(token, "POST", "/cuentas/" + idCuenta(token, origen) + "/transferencias",
                objeto("cuentaDestino", destino, "importe", importe));
        return true;
    }

    public void cerrarSesion(String token) throws IOException {
        HttpURLConnection c = abrir(token, "DELETE", "/sesion", null, null);
        try { leer(c); } finally { c.disconnect(); }
    }

    // ---- Mashup ----

    public JSONObject convertir(String token, BigDecimal importe, String origen, String destino) throws IOException {
        return objetoJson(token, "GET", "/conversion?importe=" + importe.toPlainString() + "&origen=" + codificar(origen.trim())
                + "&destino=" + codificar(destino.trim()), null);
    }

    public JSONArray agencias(String token) throws IOException { return arreglo(token, "GET", "/agencias", null); }

    /** Acepta "EUREKABANK|PAY|uuid" o solo el uuid; devuelve comercio y claveIdempotencia. */
    public JSONObject consultarPagoQr(String token, String contenidoQr) throws IOException {
        return objetoJson(token, "POST", "/pagos/consulta", objeto("token", tokenQr(contenidoQr)));
    }

    public String pagarQr(String token, String cuenta, String contenidoQr, BigDecimal importe, String clave) throws IOException {
        JSONObject datos = objeto("idCuenta", idCuenta(token, cuenta), "token", tokenQr(contenidoQr));
        try { datos.put("importe", importe).put("claveIdempotencia", clave); }
        catch (JSONException e) { throw new IOException("No se pudo preparar el pago.", e); }
        return objetoJson(token, "POST", "/pagos", datos).optString("referencia");
    }

    public JSONArray pagos(String token) throws IOException { return arreglo(token, "GET", "/pagos", null); }

    public void anularPago(String token, String referencia) throws IOException {
        objetoJson(token, "POST", "/pagos/" + codificar(referencia) + "/anulacion", null);
    }

    /** El servidor decodifica la imagen PNG/JPG y devuelve el contenido del QR. */
    public String leerQr(String token, byte[] imagen) throws IOException {
        HttpURLConnection c = abrir(token, "POST", "/codigos-qr/leer", imagen, "application/octet-stream");
        try { return new JSONObject(leer(c)).optString("contenido"); }
        catch (JSONException e) { throw new IOException("Respuesta inválida al leer el QR.", e); }
        finally { c.disconnect(); }
    }

    public static String tokenQr(String contenido) {
        String valor = contenido == null ? "" : contenido.trim();
        if (valor.startsWith(PREFIJO_QR)) valor = valor.substring(PREFIJO_QR.length());
        try { return UUID.fromString(valor).toString(); }
        catch (IllegalArgumentException e) { throw new IllegalArgumentException("El código QR no es de EurekaBank."); }
    }

    /** Distancia en km entre dos coordenadas (fórmula de Haversine). */
    public static double distanciaKm(double lat1, double lon1, double lat2, double lon2) {
        double a = Math.pow(Math.sin(Math.toRadians(lat2 - lat1) / 2), 2) + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(Math.toRadians(lon2 - lon1) / 2), 2);
        return 6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    public JSONObject perfil(String token) throws IOException { return objetoJson(token, "GET", "/perfil", null); }

    public JSONArray comercios(String token) throws IOException { return arreglo(token, "GET", "/comercios", null); }

    public JSONArray codigosQr(String token) throws IOException { return arreglo(token, "GET", "/codigos-qr", null); }

    public long emitirCodigoQr(String token, long idEstablecimiento) throws IOException {
        return objetoJson(token, "POST", "/codigos-qr", objeto("idEstablecimiento", idEstablecimiento)).optLong("idQr");
    }

    public byte[] imagenQr(String token, long idQr) throws IOException {
        HttpURLConnection c = abrir(token, "GET", "/codigos-qr/" + idQr + "/imagen", null, null);
        try {
            int estado = c.getResponseCode();
            InputStream flujo = estado >= 200 && estado < 300 ? c.getInputStream() : c.getErrorStream();
            byte[] bytes = new byte[0];
            if (flujo != null) {
                try (InputStream entrada = flujo; ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
                    byte[] buf = new byte[8192]; int n; while ((n = entrada.read(buf)) > 0) bos.write(buf, 0, n); bytes = bos.toByteArray();
                }
            }
            if (estado < 200 || estado >= 300) {
                String mensaje = null;
                try { mensaje = new JSONObject(new String(bytes, StandardCharsets.UTF_8)).optString("mensaje", null); } catch (Exception ignorada) {}
                throw new IOException(mensaje != null ? mensaje : "El servidor respondi\u00f3 HTTP " + estado + ".");
            }
            return bytes;
        } finally { c.disconnect(); }
    }

    public static String rolDeToken(String token) {
        if (token == null) return "";
        String[] partes = token.split(";", 3);
        return partes.length >= 3 ? partes[2] : "";
    }

    // ---- HTTP ----

    private long idCuenta(String token, String numero) throws IOException {
        JSONArray filas = arreglo(token, "GET", "/cuentas", null);
        for (int i = 0; i < filas.length(); i++) {
            JSONObject f = filas.optJSONObject(i);
            if (f != null && numero.equals(f.optString("numeroCuenta"))) return f.optLong("idCuenta");
        }
        throw new IOException("Cuenta no disponible.");
    }

    private JSONArray arreglo(String token, String metodo, String ruta, JSONObject cuerpo) throws IOException {
        HttpURLConnection c = abrir(token, metodo, ruta, cuerpo == null ? null : cuerpo.toString().getBytes(StandardCharsets.UTF_8), "application/json");
        try { return new JSONArray(leer(c)); }
        catch (JSONException e) { throw new IOException("El servidor envió una respuesta inválida.", e); }
        finally { c.disconnect(); }
    }

    private JSONObject objetoJson(String token, String metodo, String ruta, JSONObject cuerpo) throws IOException {
        HttpURLConnection c = abrir(token, metodo, ruta, cuerpo == null ? null : cuerpo.toString().getBytes(StandardCharsets.UTF_8), "application/json");
        try {
            String texto = leer(c);
            return texto.isBlank() ? new JSONObject() : new JSONObject(texto);
        } catch (JSONException e) {
            throw new IOException("El servidor envió una respuesta inválida.", e);
        } finally { c.disconnect(); }
    }

    private HttpURLConnection abrir(String token, String metodo, String ruta, byte[] cuerpo, String tipo) throws IOException {
        HttpURLConnection c = (HttpURLConnection) URI.create(baseUrl + ruta).toURL().openConnection();
        if (c instanceof HttpsURLConnection https) {
            https.setSSLSocketFactory(tls);
            https.setHostnameVerifier(verificador(https.getHostnameVerifier()));
        }
        c.setRequestMethod(metodo);
        c.setConnectTimeout(8000);
        c.setReadTimeout(20000);
        c.setRequestProperty("Accept", "application/json");
        if (token != null) {
            String[] partes = token.split(";", 3);
            c.setRequestProperty("X-CSRF-Token", partes[0]);
            c.setRequestProperty("Cookie", partes[1]);
        }
        if (cuerpo != null) {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", tipo);
            try (var salida = c.getOutputStream()) { salida.write(cuerpo); }
            catch (IOException e) { c.disconnect(); throw e; }
        }
        return c;
    }

    /** Acepta el nombre de host si lo valida el sistema, o si el servidor presenta exactamente el certificado de Payara incluido. */
    private HostnameVerifier verificador(HostnameVerifier sistema) {
        return (host, sesion) -> {
            if (sistema.verify(host, sesion)) return true;
            try {
                Certificate[] cadena = sesion.getPeerCertificates();
                return cadena.length > 0 && cadena[0].equals(certificadoServidor);
            } catch (SSLPeerUnverifiedException e) {
                return false;
            }
        };
    }

    private static String leer(HttpURLConnection c) throws IOException {
        int estado = c.getResponseCode();
        InputStream flujo = estado >= 200 && estado < 300 ? c.getInputStream() : c.getErrorStream();
        String texto = "";
        if (flujo != null) {
            try (InputStream entrada = flujo; ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192];
                int n;
                while ((n = entrada.read(buffer)) > 0) bytes.write(buffer, 0, n);
                texto = bytes.toString(StandardCharsets.UTF_8.name());
            }
        }
        if (estado < 200 || estado >= 300) {
            String mensaje = null;
            try { mensaje = new JSONObject(texto).optString("mensaje", null); } catch (JSONException ignorada) { /* no es JSON */ }
            throw new IOException(mensaje != null ? mensaje : "El servidor respondió HTTP " + estado + ".");
        }
        return texto;
    }

    private static String codificar(String valor) {
        try { return URLEncoder.encode(valor, StandardCharsets.UTF_8.name()); }
        catch (java.io.UnsupportedEncodingException e) { throw new IllegalStateException(e); }
    }

    private static JSONObject objeto(Object... pares) throws IOException {
        try {
            JSONObject o = new JSONObject();
            for (int i = 0; i < pares.length; i += 2) o.put((String) pares[i], pares[i + 1]);
            return o;
        } catch (JSONException e) {
            throw new IOException("No se pudo preparar la solicitud.", e);
        }
    }
}
