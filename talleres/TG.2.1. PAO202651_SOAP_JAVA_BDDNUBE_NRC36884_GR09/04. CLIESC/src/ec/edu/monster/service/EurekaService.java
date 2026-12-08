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

public final class EurekaService {
    private static final String ENDPOINT_PREDETERMINADO =
            "http://127.0.0.1:8080/WS_EurekaBank_SOAP_JAVA_GR09/WSEureka";
    private final WSEureka puerto;
    private final SoapOperacionesSeguras seguras;

    public EurekaService() {
        this(System.getenv().getOrDefault("EUREKABANK_SOAP_URL", ENDPOINT_PREDETERMINADO));
    }

    public EurekaService(String endpoint) {
        URI uri = URI.create(endpoint.strip());
        if (uri.getHost() == null || uri.getUserInfo() != null
                || !("http".equalsIgnoreCase(uri.getScheme())
                || "https".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalArgumentException("EUREKABANK_SOAP_URL debe ser una URL HTTP o HTTPS.");
        }
        URL wsdl = WSEureka_Service.class.getResource("/META-INF/wsdl/WSEureka.wsdl");
        if (wsdl == null) {
            throw new WebServiceException("No se encontró el WSDL local.");
        }

        puerto = new WSEureka_Service(wsdl).getWSEurekaPort();
        ((BindingProvider) puerto).getRequestContext().put(
                BindingProvider.ENDPOINT_ADDRESS_PROPERTY, uri.toString());
        ((BindingProvider) puerto).getRequestContext().put(JAXWSProperties.CONNECT_TIMEOUT, 5000);
        ((BindingProvider) puerto).getRequestContext().put(JAXWSProperties.REQUEST_TIMEOUT, 15000);
        seguras = new SoapOperacionesSeguras(uri.toString());
    }

    public int login(String usuario, String contrasena) {
        return puerto.login(usuario, contrasena);
    }

    public String crearSesion(String usuario, String contrasena) throws java.io.IOException {
        return seguras.crearSesion(usuario, contrasena);
    }

    public boolean transferir(String token, String origen, String destino, BigDecimal importe, java.util.UUID clave)
            throws java.io.IOException {
        return seguras.transferir(token, origen, destino, importe, clave);
    }

    public void cerrarSesion(String token) throws java.io.IOException { seguras.cerrarSesion(token); }

    public List<Movimiento> traerMovimientos(String token, String cuenta) throws java.io.IOException {
        return seguras.traerMovimientos(token, cuenta);
    }

    public List<ec.edu.monster.modelo.Cuenta> traerCuentas(String token) throws java.io.IOException { return seguras.traerCuentas(token); }

    public int regDeposito(String token, String cuenta, BigDecimal importe) throws java.io.IOException {
        return seguras.regDeposito(token, cuenta, importe);
    }

    public int regRetiro(String token, String cuenta, BigDecimal importe) throws java.io.IOException {
        return seguras.regRetiro(token, cuenta, importe);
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
}
