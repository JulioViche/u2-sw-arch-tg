package ec.edu.monster;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;

public final class SoapSimulado implements AutoCloseable {
    private final HttpServer servidor;
    private final ExecutorService ejecutor = Executors.newCachedThreadPool();
    public final AtomicInteger llamadas = new AtomicInteger();
    public volatile int resultadoLogin = 1;
    public volatile int resultadoDeposito = 1;
    public volatile int resultadoTransferencia = 1;
    public volatile boolean fallar;
    public volatile long demora;
    public volatile BigDecimal ultimoImporte;
    public volatile String ultimaCuenta;
    public volatile String ultimaCuentaOrigen;
    public volatile String ultimaCuentaDestino;
    public volatile String ultimaClaveOperacion;
    public volatile String ultimaClave;
    public volatile String ultimoTokenRevocado;

    public SoapSimulado() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/banco", this::responder);
        servidor.setExecutor(ejecutor);
        servidor.start();
    }

    public String endpoint() {
        return "http://127.0.0.1:" + servidor.getAddress().getPort() + "/banco";
    }

    private void responder(HttpExchange intercambio) throws IOException {
        llamadas.incrementAndGet();
        try {
            if (demora > 0) {
                Thread.sleep(demora);
            }
            DocumentBuilderFactory fabrica = DocumentBuilderFactory.newInstance();
            fabrica.setNamespaceAware(true);
            fabrica.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            Document documento = fabrica.newDocumentBuilder().parse(
                    new ByteArrayInputStream(intercambio.getRequestBody().readAllBytes()));
            String operacion = documento.getElementsByTagNameNS(
                    "http://schemas.xmlsoap.org/soap/envelope/", "Body")
                    .item(0).getFirstChild().getLocalName();
            if (operacion.equals("transferir")) {
                ultimaCuentaOrigen = texto(documento, "cuentaOrigen");
                ultimaCuentaDestino = texto(documento, "cuentaDestino");
                ultimoImporte = new BigDecimal(texto(documento, "importe"));
                ultimaClaveOperacion = texto(documento, "claveOperacion");
            }
            String contenido;
            int estado = 200;
            if (fallar) {
                estado = 500;
                contenido = "<soap:Fault><faultcode>soap:Server</faultcode>"
                        + "<faultstring>Fallo de prueba</faultstring></soap:Fault>";
            } else {
                contenido = switch (operacion) {
                    case "login" -> {
                        ultimaClave = texto(documento, "contrasena");
                        yield respuesta("login", "<login>" + resultadoLogin + "</login>");
                    }
                    case "crearSesion" -> {
                        ultimaClave = texto(documento, "contrasena");
                        String token = resultadoLogin == 1 ? "token-prueba" : "";
                        yield respuesta("crearSesion", "<token>" + token + "</token>");
                    }
                    case "regDeposito" -> {
                        ultimaCuenta = texto(documento, "cuenta");
                        ultimoImporte = new BigDecimal(texto(documento, "importe"));
                        yield respuesta("regDeposito", "<resultado>" + resultadoDeposito + "</resultado>");
                    }
                    case "transferir" -> {
                        yield respuesta("transferir", "<resultado>" + resultadoTransferencia + "</resultado>");
                    }
                    case "cerrarSesion" -> {
                        ultimoTokenRevocado = texto(documento, "token");
                        yield respuesta("cerrarSesion", "<resultado>1</resultado>");
                    }
                    case "traerMovimientos" -> {
                        ultimaCuenta = texto(documento, "cuenta");
                        yield respuesta("traerMovimientos", "<movimiento><accion>INGRESO</accion>"
                                + "<cuenta>00100001</cuenta><fecha>2026-10-21T10:30:00</fecha>"
                                + "<importe>1234567890.19</importe><nromov>3</nromov>"
                                + "<tipo>DEPOSITO</tipo></movimiento>");
                    }
                    case "listarAgencias" -> respuesta("listarAgencias", "<agencia><codigo>AG01</codigo>"
                            + "<nombre>Matriz &lt;/script&gt;</nombre><direccion>Av. Amazonas</direccion>"
                            + "<ciudad>Quito</ciudad><latitud>-0.180653</latitud><longitud>-78.467834</longitud>"
                            + "</agencia><agencia><codigo>AG02</codigo><nombre>Sur</nombre>"
                            + "<latitud>-0.250000</latitud><longitud>-78.520000</longitud></agencia>");
                    case "traerCuentas" -> respuesta("traerCuentas", "<cuenta><numero>00100001</numero>"
                            + "<moneda>USD</moneda><saldo>50.00</saldo></cuenta><cuenta><numero>00100002</numero>"
                            + "<moneda>USD</moneda><saldo>25.00</saldo></cuenta>");
                    default -> throw new IllegalArgumentException(operacion);
                };
            }
            byte[] cuerpo = ("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\">"
                    + "<soap:Body>" + contenido + "</soap:Body></soap:Envelope>")
                    .getBytes(StandardCharsets.UTF_8);
            intercambio.getResponseHeaders().set("Content-Type", "text/xml; charset=utf-8");
            intercambio.sendResponseHeaders(estado, cuerpo.length);
            intercambio.getResponseBody().write(cuerpo);
        } catch (Exception error) {
            if (error instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            intercambio.close();
        } finally {
            intercambio.close();
        }
    }

    private static String respuesta(String operacion, String contenido) {
        return "<ns:" + operacion + "Response xmlns:ns=\"http://ws.monster.edu.ec/\">"
                + contenido + "</ns:" + operacion + "Response>";
    }

    private static String texto(Document documento, String etiqueta) {
        return documento.getElementsByTagNameNS("*", etiqueta).item(0).getTextContent();
    }

    @Override
    public void close() {
        servidor.stop(0);
        ejecutor.shutdownNow();
    }
}
