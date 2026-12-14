package ec.edu.monster.service;

import ec.edu.monster.BuildConfig;
import ec.edu.monster.modelo.Agencia;
import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.modelo.Establecimiento;
import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.PagoQr;
import ec.edu.monster.modelo.TasaCambio;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

public final class EurekaService {
    private static final String NS = "http://ws.monster.edu.ec/";
    private static final String SERVIDOR_FALLO = "El servidor de EurekaBank tuvo un problema y no completó la operación. Inténtelo en unos minutos.";

    public static final String EMULATOR_URL = "http://10.0.2.2:8080/eurekabank-soap-java-servidor/WSEureka";
    public static final String HOTSPOT_URL = "http://192.168.137.1:8080/eurekabank-soap-java-servidor/WSEureka";
    public static final String LOCAL_WIFI_URL = "http://192.168.9.200:8080/eurekabank-soap-java-servidor/WSEureka";
    public static final String ADB_REVERSE_URL = "http://127.0.0.1:8080/eurekabank-soap-java-servidor/WSEureka";

    private volatile String endpoint;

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

    public static List<String> getCandidateEndpoints(String preferredUrl) {
        List<String> list = new ArrayList<>();
        boolean isEmu = isEmulator();

        if (preferredUrl != null && !preferredUrl.trim().isEmpty() && !preferredUrl.contains("10.0.2.2")) {
            list.add(preferredUrl.trim());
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

        if (preferredUrl != null && !preferredUrl.trim().isEmpty() && !list.contains(preferredUrl.trim())) {
            list.add(preferredUrl.trim());
        }

        List<String> unique = new ArrayList<>();
        for (String u : list) {
            if (!unique.contains(u)) unique.add(u);
        }
        return unique;
    }

    public EurekaService() {
        this(isEmulator() ? EMULATOR_URL : HOTSPOT_URL);
    }

    public EurekaService(String endpoint) {
        this.endpoint = (endpoint != null && !endpoint.isBlank())
                ? endpoint
                : (isEmulator() ? EMULATOR_URL : HOTSPOT_URL);
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String crearSesion(String usuario, String contrasena) throws IOException {
        List<String> candidates = getCandidateEndpoints(this.endpoint);
        IOException lastError = null;

        for (String candidate : candidates) {
            Document respuesta;
            try {
                respuesta = invocarEn(candidate, "crearSesion", "<usuario>" + xml(usuario) + "</usuario><contrasena>"
                        + xml(contrasena) + "</contrasena>", 6000);
            } catch (java.net.SocketException | java.net.SocketTimeoutException | java.net.UnknownHostException e) {
                // Solo se prueba el siguiente candidato si este no es alcanzable.
                lastError = e;
                continue;
            }
            this.endpoint = candidate;
            // El servidor respondió: sin <token> significa credenciales inválidas.
            NodeList token = respuesta.getElementsByTagNameNS("*", "token");
            return token.getLength() == 0 || token.item(0).getTextContent().isBlank()
                    ? null : token.item(0).getTextContent();
        }
        if (lastError != null) throw lastError;
        return null;
    }

    public boolean transferir(String token, String origen, String destino, BigDecimal importe, UUID clave)
            throws IOException {
        Document respuesta = invocar("transferir", "<token>" + xml(token) + "</token><cuentaOrigen>"
                + xml(origen) + "</cuentaOrigen><cuentaDestino>" + xml(destino) + "</cuentaDestino><importe>"
                + importe.toPlainString() + "</importe><claveOperacion>" + clave + "</claveOperacion>");
        return "1".equals(texto(respuesta, "resultado"));
    }

    public void cerrarSesion(String token) throws IOException {
        invocar("cerrarSesion", "<token>" + xml(token) + "</token>");
    }

    public List<Movimiento> traerMovimientos(String token, String cuenta) throws IOException {
        Document doc = invocar("<traerMovimientos><token>" + xml(token) + "</token><cuenta>" + xml(cuenta)
                + "</cuenta></traerMovimientos>");
        NodeList nodos = doc.getElementsByTagNameNS("*", "movimiento");
        List<Movimiento> resultado = new ArrayList<>(nodos.getLength());
        for (int i = 0; i < nodos.getLength(); i++) {
            Element m = (Element) nodos.item(i);
            resultado.add(new Movimiento(texto(m, "cuenta"),
                    Integer.parseInt(texto(m, "nromov")), texto(m, "fecha"),
                    texto(m, "tipo"), texto(m, "accion"), new BigDecimal(texto(m, "importe")),
                    textoOpcional(m, "cuentaReferencia")));
        }
        return List.copyOf(resultado);
    }

    public List<Cuenta> traerCuentas(String token) throws IOException {
        Document doc = invocar("traerCuentas", "<token>" + xml(token) + "</token>");
        NodeList nodos = doc.getElementsByTagNameNS("*", "cuenta");
        List<Cuenta> resultado = new ArrayList<>(nodos.getLength());
        for (int i = 0; i < nodos.getLength(); i++) {
            Element cuenta = (Element) nodos.item(i);
            if (cuenta.getElementsByTagNameNS("*", "numero").getLength() > 0)
                resultado.add(new Cuenta(texto(cuenta, "numero"), texto(cuenta, "moneda"), new BigDecimal(texto(cuenta, "saldo"))));
        }
        return List.copyOf(resultado);
    }

    public boolean registrarDeposito(String token, String cuenta, BigDecimal importe) throws IOException {
        String body = "<regDeposito><token>" + xml(token) + "</token><cuenta>" + xml(cuenta) + "</cuenta><importe>"
                + importe.toPlainString() + "</importe></regDeposito>";
        return "1".equals(texto(invocar(body), "resultado"));
    }

    public boolean registrarRetiro(String token, String cuenta, BigDecimal importe) throws IOException {
        String body = "<regRetiro><token>" + xml(token) + "</token><cuenta>" + xml(cuenta) + "</cuenta><importe>"
                + importe.toPlainString() + "</importe></regRetiro>";
        return "1".equals(texto(invocar(body), "resultado"));
    }

    public TasaCambio convertirMoneda(String token, String origen, String destino, BigDecimal monto) throws IOException {
        Document doc = invocar("convertirMoneda", "<token>" + xml(token) + "</token><origen>" + xml(origen)
                + "</origen><destino>" + xml(destino) + "</destino><monto>" + monto.toPlainString() + "</monto>");
        NodeList nodos = doc.getElementsByTagNameNS("*", "tasaCambio");
        if (nodos.getLength() == 0) throw new IOException("Respuesta SOAP incompleta: tasaCambio");
        Element el = (Element) nodos.item(0);
        return new TasaCambio(texto(el, "origen"), texto(el, "destino"), new BigDecimal(texto(el, "tasa")),
                texto(el, "fecha"), new BigDecimal(texto(el, "montoOriginal")), new BigDecimal(texto(el, "montoConvertido")));
    }

    public List<Agencia> listarAgencias(String token) throws IOException {
        Document doc = invocar("listarAgencias", "<token>" + xml(token) + "</token>");
        NodeList nodos = doc.getElementsByTagNameNS("*", "agencia");
        List<Agencia> lista = new ArrayList<>(nodos.getLength());
        for (int i = 0; i < nodos.getLength(); i++) {
            Element el = (Element) nodos.item(i);
            lista.add(new Agencia(texto(el, "codigo"), texto(el, "nombre"), texto(el, "direccion"),
                    texto(el, "ciudad"), texto(el, "provincia"), textoOpcional(el, "telefono"),
                    textoOpcional(el, "correo"), new BigDecimal(texto(el, "latitud")),
                    new BigDecimal(texto(el, "longitud")), textoOpcional(el, "horario"),
                    textoOpcional(el, "servicios"), texto(el, "estado")));
        }
        return List.copyOf(lista);
    }

    public List<Establecimiento> listarEstablecimientos(String token) throws IOException {
        Document doc = invocar("listarEstablecimientos", "<token>" + xml(token) + "</token>");
        NodeList nodos = doc.getElementsByTagNameNS("*", "establecimiento");
        List<Establecimiento> lista = new ArrayList<>(nodos.getLength());
        for (int i = 0; i < nodos.getLength(); i++) {
            Element el = (Element) nodos.item(i);
            if (el.getElementsByTagNameNS("*", "idEstablecimiento").getLength() == 0) continue;
            lista.add(new Establecimiento(Integer.parseInt(texto(el, "idEstablecimiento")), texto(el, "nombre"),
                    texto(el, "ruc"), texto(el, "direccion"), textoOpcional(el, "telefono"),
                    textoOpcional(el, "correo"), texto(el, "cuentaReceptora"),
                    textoOpcional(el, "tokenQr"), texto(el, "estado")));
        }
        return List.copyOf(lista);
    }

    public String generarQrBase64(String token, String tokenQr) throws IOException {
        Document doc = invocar("generarQrBase64", "<token>" + xml(token) + "</token><tokenQr>" + xml(tokenQr) + "</tokenQr>");
        return texto(doc, "qrBase64");
    }

    /** Envía la imagen (Base64) para que el servidor decodifique el QR; devuelve el token del comercio. */
    public String leerQr(String token, String imagenBase64) throws IOException {
        Document doc = invocar("leerQr", "<token>" + xml(token) + "</token><imagenBase64>" + xml(imagenBase64) + "</imagenBase64>");
        return texto(doc, "tokenQr").strip();
    }

    public PagoQr pagarConQr(String token, String cuentaOrigen, String tokenQr, BigDecimal importe, String claveIdempotencia)
            throws IOException {
        Document doc = invocar("pagarConQr", "<token>" + xml(token) + "</token><cuentaOrigen>" + xml(cuentaOrigen)
                + "</cuentaOrigen><tokenQr>" + xml(tokenQr) + "</tokenQr><importe>" + importe.toPlainString()
                + "</importe><claveIdempotencia>" + xml(claveIdempotencia) + "</claveIdempotencia>");
        List<PagoQr> lista = parsePagosQr(doc);
        if (lista.isEmpty()) throw new IOException("Respuesta SOAP incompleta: pagoQr");
        return lista.get(0);
    }

    /** Cobro con QR dinámico: comercio, importe fijado por el servidor y vigencia. */
    public java.util.Map<String, String> resolverSolicitudPago(String token, String tokenSolicitud) throws IOException {
        Document doc = invocar("resolverSolicitudPago", "<token>" + xml(token) + "</token><tokenSolicitud>"
                + xml(tokenSolicitud) + "</tokenSolicitud>");
        java.util.Map<String, String> s = new java.util.HashMap<>();
        for (String campo : new String[]{"establecimiento", "importe", "moneda", "expira", "pagada", "vigente"})
            s.put(campo, texto(doc, campo));
        return s;
    }

    public List<PagoQr> listarPagosQr(String token) throws IOException {
        return parsePagosQr(invocar("listarPagosQr", "<token>" + xml(token) + "</token>"));
    }

    public boolean anularPagoQr(String token, String referencia) throws IOException {
        Document doc = invocar("anularPagoQr", "<token>" + xml(token) + "</token><referencia>" + xml(referencia) + "</referencia>");
        return "1".equals(texto(doc, "resultado"));
    }

    private static List<PagoQr> parsePagosQr(Document doc) throws IOException {
        NodeList nodos = doc.getElementsByTagNameNS("*", "pagoQr");
        List<PagoQr> lista = new ArrayList<>(nodos.getLength());
        for (int i = 0; i < nodos.getLength(); i++) {
            Element el = (Element) nodos.item(i);
            if (el.getElementsByTagNameNS("*", "referencia").getLength() == 0) continue;
            lista.add(new PagoQr(texto(el, "referencia"), texto(el, "cuentaOrigen"), texto(el, "establecimiento"),
                    new BigDecimal(texto(el, "importe")), texto(el, "moneda"),
                    texto(el, "estado"), textoOpcional(el, "fecha")));
        }
        return List.copyOf(lista);
    }

    private static String textoOpcional(Element elemento, String nombre) {
        NodeList hijos = elemento.getElementsByTagNameNS("*", nombre);
        return hijos.getLength() == 0 ? "" : hijos.item(0).getTextContent().strip();
    }

    private Document invocar(String operacion) throws IOException {
        String nombre = operacion.substring(1, operacion.indexOf('>'));
        String contenido = operacion.substring(operacion.indexOf('>') + 1, operacion.lastIndexOf("</"));
        return invocar(nombre, contenido);
    }

    private Document invocar(String nombre, String contenido) throws IOException {
        return invocarEn(this.endpoint, nombre, contenido, 5000);
    }

    private Document invocarEn(String urlDestino, String nombre, String contenido, int timeoutMs) throws IOException {
        HttpURLConnection conexion = (HttpURLConnection) new URL(urlDestino).openConnection();
        try {
            conexion.setRequestMethod("POST");
            conexion.setConnectTimeout(timeoutMs);
            conexion.setReadTimeout(15000);
            conexion.setDoOutput(true);
            conexion.setRequestProperty("Content-Type", "text/xml; charset=utf-8");
            conexion.setRequestProperty("SOAPAction", "\"\"");
            conexion.setRequestProperty("Connection", "close");
            String envelope = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><soap:Envelope "
                    + "xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Body>"
                    + "<ns:" + nombre + " xmlns:ns=\"" + NS + "\">"
                    + contenido + "</ns:" + nombre
                    + "></soap:Body></soap:Envelope>";
            try (var salida = conexion.getOutputStream()) {
                salida.write(envelope.getBytes(StandardCharsets.UTF_8));
            }
            int estado = conexion.getResponseCode();
            InputStream stream = estado >= 400 ? conexion.getErrorStream() : conexion.getInputStream();
            if (stream == null) throw new IOException("EurekaBank no devolvió una respuesta.");
            try (stream) {
                DocumentBuilderFactory fabrica = DocumentBuilderFactory.newInstance();
                fabrica.setNamespaceAware(true);
                try {
                    fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
                } catch (Throwable ignored) {
                }
                Document respuesta;
                // Un 5xx sin SOAP Fault suele traer una página HTML de error que no se puede leer como XML.
                try { respuesta = fabrica.newDocumentBuilder().parse(stream); }
                catch (Exception e) { if (estado >= 500) throw new IOException(SERVIDOR_FALLO, e); throw e; }
                if (estado >= 400) {
                    NodeList fallos = respuesta.getElementsByTagNameNS("*", "faultstring");
                    String detalle = fallos.getLength() == 0 ? "" : fallos.item(0).getTextContent().strip();
                    throw new IOException(!detalle.isBlank() ? detalle
                            : estado >= 500 ? SERVIDOR_FALLO : "El servicio EurekaBank rechazó la operación.");
                }
                return respuesta;
            }
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("No se pudo interpretar la respuesta de EurekaBank.", e);
        } finally {
            conexion.disconnect();
        }
    }

    private static String texto(Node raiz, String nombre) throws IOException {
        NodeList hijos = raiz instanceof Document documento
                ? documento.getElementsByTagNameNS("*", nombre)
                : ((Element) raiz).getElementsByTagNameNS("*", nombre);
        if (hijos.getLength() == 0) throw new IOException("Respuesta SOAP incompleta: " + nombre);
        return hijos.item(0).getTextContent();
    }

    private static String xml(String valor) {
        return valor.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;");
    }
}
