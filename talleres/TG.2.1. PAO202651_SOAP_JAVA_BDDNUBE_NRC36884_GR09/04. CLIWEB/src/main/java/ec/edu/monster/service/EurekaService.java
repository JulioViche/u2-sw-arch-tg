package ec.edu.monster.service;

import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.ws.WSEureka;
import ec.edu.monster.ws.WSEureka_Service;
import com.sun.xml.ws.developer.JAXWSProperties;
import jakarta.xml.ws.BindingProvider;
import jakarta.xml.ws.WebServiceException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URL;
import java.util.List;
import java.util.Map;

public final class EurekaService {
    private static final String ENDPOINT_PREDETERMINADO =
            "http://localhost:8080/eurekabank-soap-java-servidor/WSEureka";
    private final URL wsdl;
    private final String endpoint;
    private final SoapOperacionesSeguras seguras;

    public EurekaService() {
        this(java.util.Optional.ofNullable(System.getenv("EUREKABANK_SOAP_URL")).filter(v -> !v.isBlank()).orElse(ENDPOINT_PREDETERMINADO));
    }

    public EurekaService(String endpoint) {
        URI uri = URI.create(endpoint.strip());
        if (uri.getHost() == null || uri.getUserInfo() != null
                || !("http".equalsIgnoreCase(uri.getScheme())
                || "https".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalArgumentException("EUREKABANK_SOAP_URL debe ser una URL HTTP o HTTPS.");
        }
        wsdl = WSEureka_Service.class.getResource("/META-INF/wsdl/WSEureka.wsdl");
        if (wsdl == null) {
            throw new WebServiceException("No se encontró el WSDL local.");
        }
        this.endpoint = uri.toString();
        seguras = new SoapOperacionesSeguras(this.endpoint);
    }

    private WSEureka nuevoPuerto() {
        WSEureka puerto = new WSEureka_Service(wsdl).getWSEurekaPort();
        BindingProvider binding = (BindingProvider) puerto;
        binding.getRequestContext().put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, endpoint);
        binding.getRequestContext().put(JAXWSProperties.CONNECT_TIMEOUT, 5000);
        binding.getRequestContext().put(JAXWSProperties.REQUEST_TIMEOUT, 15000);
        return puerto;
    }

    public boolean iniciarSesion(String usuario, String contrasena) {
        return nuevoPuerto().login(usuario, contrasena) == 1;
    }

    public String crearSesion(String usuario, String contrasena) throws java.io.IOException {
        return seguras.crearSesion(usuario, contrasena);
    }

    public boolean transferir(String token, String origen, String destino, BigDecimal importe,
                              java.util.UUID clave) throws java.io.IOException {
        return seguras.transferir(token, origen, destino, importe, clave);
    }

    public void cerrarSesion(String token) throws java.io.IOException { seguras.cerrarSesion(token); }

    public List<Movimiento> traerMovimientos(String token, String cuenta) throws java.io.IOException {
        return seguras.traerMovimientos(token, cuenta);
    }

    public List<ec.edu.monster.modelo.Cuenta> traerCuentas(String token) throws java.io.IOException { return seguras.traerCuentas(token); }

    public boolean registrarDeposito(String token, String cuenta, BigDecimal importe) throws java.io.IOException {
        return seguras.regDeposito(token, cuenta, importe) == 1;
    }

    public boolean registrarRetiro(String token, String cuenta, BigDecimal importe) throws java.io.IOException {
        return seguras.regRetiro(token, cuenta, importe) == 1;
    }

    public ec.edu.monster.modelo.TasaCambio convertirMoneda(String token, String origen, String destino, BigDecimal monto)
            throws java.io.IOException {
        return seguras.convertirMoneda(token, origen, destino, monto);
    }

    public List<ec.edu.monster.modelo.Agencia> listarAgencias(String token) throws java.io.IOException {
        return seguras.listarAgencias(token);
    }

    public List<ec.edu.monster.modelo.Establecimiento> listarEstablecimientos(String token) throws java.io.IOException {
        return seguras.listarEstablecimientos(token);
    }

    public ec.edu.monster.modelo.Establecimiento consultarQr(String token, String tokenQr) throws java.io.IOException {
        return seguras.consultarQr(token, tokenQr);
    }

    public String generarQrBase64(String token, String tokenQr) throws java.io.IOException {
        return seguras.generarQrBase64(token, tokenQr);
    }

    public ec.edu.monster.modelo.PagoQr pagarConQr(String token, String cuentaOrigen, String tokenQr,
                                                  BigDecimal importe, String claveIdempotencia) throws java.io.IOException {
        return seguras.pagarConQr(token, cuentaOrigen, tokenQr, importe, claveIdempotencia);
    }

    public List<ec.edu.monster.modelo.PagoQr> listarPagosQr(String token) throws java.io.IOException {
        return seguras.listarPagosQr(token);
    }

    public boolean anularPagoQr(String token, String referencia) throws java.io.IOException {
        return seguras.anularPagoQr(token, referencia);
    }

    // --- Perfil, comprobante y administración (operaciones SOAP con respuesta en mapas campo → valor) ---

    public Map<String, Object> obtenerPerfil(String token) throws java.io.IOException {
        return uno(seguras.registros("obtenerPerfil", Map.of("token", token), "perfil"));
    }

    public Map<String, Object> obtenerComprobante(String token, String referencia) throws java.io.IOException {
        return uno(seguras.registros("obtenerComprobanteQr", Map.of("token", token, "referencia", referencia), "comprobanteQr"));
    }

    public List<Map<String, Object>> listarCodigosQr(String token) throws java.io.IOException {
        return seguras.registros("listarCodigosQr", Map.of("token", token), "codigoQr");
    }

    /** Token de un cobro con QR dinámico (64 hexadecimales); el QR estático usa un UUID. */
    public static boolean esTokenSolicitud(String tokenQr) {
        return tokenQr != null && tokenQr.strip().replaceFirst("^EUREKABANK\\|PAY\\|", "").matches("[0-9A-Fa-f]{64}");
    }

    public Map<String, Object> crearSolicitudPago(String token, int idEstablecimiento, BigDecimal importe) throws java.io.IOException {
        return uno(seguras.registros("crearSolicitudPago", Map.of("token", token,
                "idEstablecimiento", String.valueOf(idEstablecimiento), "importe", importe.toPlainString()), "solicitudPago"));
    }

    public Map<String, Object> resolverSolicitudPago(String token, String tokenSolicitud) throws java.io.IOException {
        return uno(seguras.registros("resolverSolicitudPago", Map.of("token", token, "tokenSolicitud", tokenSolicitud), "solicitudPago"));
    }

    public Map<String, Object> emitirCodigoQr(String token, int idEstablecimiento) throws java.io.IOException {
        return uno(seguras.registros("emitirCodigoQr", Map.of("token", token, "idEstablecimiento", String.valueOf(idEstablecimiento)), "codigoQr"));
    }

    /** datos: nombre, ruc, direccion, telefono, correo, cuentaReceptora. */
    public Map<String, Object> registrarEstablecimiento(String token, Map<String, String> datos) throws java.io.IOException {
        Map<String, String> p = new java.util.LinkedHashMap<>(datos);
        p.put("token", token);
        return uno(seguras.registros("registrarEstablecimiento", p, "establecimiento"));
    }

    public List<Map<String, Object>> listarClientes(String token, String filtro) throws java.io.IOException {
        return seguras.registros("listarClientes", Map.of("token", token, "filtro", filtro == null ? "" : filtro), "cliente");
    }

    public Map<String, Object> obtenerCliente(String token, String codigo) throws java.io.IOException {
        return uno(seguras.registros("obtenerCliente", Map.of("token", token, "codigo", codigo), "cliente"));
    }

    /** datos: paterno, materno, nombre, dni, ciudad, direccion, telefono, correo, usuario, contrasena, moneda. */
    public Map<String, Object> registrarCliente(String token, Map<String, String> datos) throws java.io.IOException {
        Map<String, String> p = new java.util.LinkedHashMap<>(datos);
        p.put("token", token);
        return uno(seguras.registros("registrarCliente", p, "cliente"));
    }

    private static Map<String, Object> uno(List<Map<String, Object>> lista) throws java.io.IOException {
        if (lista.isEmpty()) throw new java.io.IOException("Respuesta SOAP vacía.");
        return lista.get(0);
    }
}
