package ec.edu.monster.service;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import ec.edu.monster.modelo.Agencia;
import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.modelo.Establecimiento;
import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.PagoQr;
import ec.edu.monster.modelo.TasaCambio;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamWriter;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

final class SoapOperacionesSeguras {
    private static final String SOAP = "http://schemas.xmlsoap.org/soap/envelope/";
    private static final String NS = "http://ws.monster.edu.ec/";
    private final URI endpoint;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    SoapOperacionesSeguras(String endpoint) { this.endpoint = URI.create(endpoint); }

    String crearSesion(String usuario, String contrasena) throws IOException {
        // Credenciales inválidas: el servidor responde sin <token>.
        String token = textoOpcional(invocar("crearSesion", Map.of("usuario", usuario, "contrasena", contrasena)), "token");
        return token.isBlank() ? null : token;
    }

    boolean transferir(String token, String origen, String destino, BigDecimal importe, UUID clave) throws IOException {
        String resultado = texto(invocar("transferir", Map.of("token", token, "cuentaOrigen", origen,
                "cuentaDestino", destino, "importe", importe.toPlainString(), "claveOperacion", clave.toString())), "resultado");
        return "1".equals(resultado);
    }

    java.util.List<Movimiento> traerMovimientos(String token, String cuenta) throws IOException {
        Document documento = invocar("traerMovimientos", Map.of("token", token, "cuenta", cuenta));
        NodeList nodos = documento.getElementsByTagNameNS("*", "movimiento");
        java.util.List<Movimiento> movimientos = new java.util.ArrayList<>(nodos.getLength());
        for (int i = 0; i < nodos.getLength(); i++) {
            var fila = (org.w3c.dom.Element) nodos.item(i);
            var fecha = fecha(fila);
            movimientos.add(new Movimiento(texto(fila, "cuenta"), Integer.parseInt(texto(fila, "nromov")), fecha,
                    texto(fila, "tipo"), texto(fila, "accion"), new BigDecimal(texto(fila, "importe")),
                    textoOpcional(fila, "cuentaReferencia")));
        }
        return java.util.List.copyOf(movimientos);
    }

    java.util.List<Cuenta> traerCuentas(String token) throws IOException {
        Document documento = invocar("traerCuentas", Map.of("token", token));
        NodeList nodos = documento.getElementsByTagNameNS("*", "cuenta");
        java.util.List<Cuenta> cuentas = new java.util.ArrayList<>(nodos.getLength());
        for (int i = 0; i < nodos.getLength(); i++) {
            var fila = (org.w3c.dom.Element) nodos.item(i);
            if (fila.getElementsByTagNameNS("*", "numero").getLength() > 0)
                cuentas.add(new Cuenta(texto(fila, "numero"), texto(fila, "moneda"), new BigDecimal(texto(fila, "saldo"))));
        }
        return java.util.List.copyOf(cuentas);
    }

    int regDeposito(String token, String cuenta, BigDecimal importe) throws IOException {
        String resultado = texto(invocar("regDeposito", Map.of("token", token, "cuenta", cuenta,
                "importe", importe.toPlainString())), "resultado");
        return Integer.parseInt(resultado);
    }

    int regRetiro(String token, String cuenta, BigDecimal importe) throws IOException {
        String resultado = texto(invocar("regRetiro", Map.of("token", token, "cuenta", cuenta,
                "importe", importe.toPlainString())), "resultado");
        return Integer.parseInt(resultado);
    }

    void cerrarSesion(String token) throws IOException {
        invocar("cerrarSesion", Map.of("token", token));
    }

    TasaCambio convertirMoneda(String token, String origen, String destino, BigDecimal monto) throws IOException {
        Document doc = invocar("convertirMoneda", Map.of(
                "token", token, "origen", origen, "destino", destino, "monto", monto.toPlainString()));
        NodeList nodos = doc.getElementsByTagNameNS("*", "tasaCambio");
        if (nodos.getLength() == 0) throw new IOException("Respuesta SOAP incompleta: tasaCambio");
        var el = (org.w3c.dom.Element) nodos.item(0);
        return new TasaCambio(
                texto(el, "origen"),
                texto(el, "destino"),
                new BigDecimal(texto(el, "tasa")),
                texto(el, "fecha"),
                new BigDecimal(texto(el, "montoOriginal")),
                new BigDecimal(texto(el, "montoConvertido")));
    }

    java.util.List<Agencia> listarAgencias(String token) throws IOException {
        Document doc = invocar("listarAgencias", Map.of("token", token));
        NodeList nodos = doc.getElementsByTagNameNS("*", "agencia");
        java.util.List<Agencia> lista = new java.util.ArrayList<>(nodos.getLength());
        for (int i = 0; i < nodos.getLength(); i++) {
            var el = (org.w3c.dom.Element) nodos.item(i);
            lista.add(new Agencia(
                    texto(el, "codigo"),
                    texto(el, "nombre"),
                    texto(el, "direccion"),
                    texto(el, "ciudad"),
                    texto(el, "provincia"),
                    textoOpcional(el, "telefono"),
                    textoOpcional(el, "correo"),
                    new BigDecimal(texto(el, "latitud")),
                    new BigDecimal(texto(el, "longitud")),
                    textoOpcional(el, "horario"),
                    textoOpcional(el, "servicios"),
                    texto(el, "estado")));
        }
        return java.util.List.copyOf(lista);
    }

    java.util.List<Establecimiento> listarEstablecimientos(String token) throws IOException {
        Document doc = invocar("listarEstablecimientos", Map.of("token", token));
        return parseEstablecimientos(doc);
    }

    Establecimiento consultarQr(String token, String tokenQr) throws IOException {
        Document doc = invocar("consultarQr", Map.of("token", token, "tokenQr", tokenQr));
        var lista = parseEstablecimientos(doc);
        return lista.isEmpty() ? null : lista.get(0);
    }

    String generarQrBase64(String token, String tokenQr) throws IOException {
        return texto(invocar("generarQrBase64", Map.of("token", token, "tokenQr", tokenQr)), "qrBase64");
    }

    PagoQr pagarConQr(String token, String cuentaOrigen, String tokenQr, BigDecimal importe, String claveIdempotencia)
            throws IOException {
        Document doc = invocar("pagarConQr", Map.of(
                "token", token,
                "cuentaOrigen", cuentaOrigen,
                "tokenQr", tokenQr,
                "importe", importe.toPlainString(),
                "claveIdempotencia", claveIdempotencia));
        var lista = parsePagosQr(doc);
        if (lista.isEmpty()) throw new IOException("Respuesta SOAP incompleta: pagoQr");
        return lista.get(0);
    }

    java.util.List<PagoQr> listarPagosQr(String token) throws IOException {
        Document doc = invocar("listarPagosQr", Map.of("token", token));
        return parsePagosQr(doc);
    }

    boolean anularPagoQr(String token, String referencia) throws IOException {
        String resultado = texto(invocar("anularPagoQr", Map.of("token", token, "referencia", referencia)), "resultado");
        return "1".equals(resultado);
    }

    private static java.util.List<Establecimiento> parseEstablecimientos(Document doc) throws IOException {
        NodeList nodos = doc.getElementsByTagNameNS("*", "establecimiento");
        java.util.List<Establecimiento> lista = new java.util.ArrayList<>(nodos.getLength());
        for (int i = 0; i < nodos.getLength(); i++) {
            var el = (org.w3c.dom.Element) nodos.item(i);
            if (el.getElementsByTagNameNS("*", "idEstablecimiento").getLength() == 0) continue;
            lista.add(new Establecimiento(
                    Integer.parseInt(texto(el, "idEstablecimiento")),
                    texto(el, "nombre"),
                    texto(el, "ruc"),
                    texto(el, "direccion"),
                    textoOpcional(el, "telefono"),
                    textoOpcional(el, "correo"),
                    texto(el, "cuentaReceptora"),
                    textoOpcional(el, "tokenQr"),
                    texto(el, "estado")));
        }
        return java.util.List.copyOf(lista);
    }

    private static java.util.List<PagoQr> parsePagosQr(Document doc) throws IOException {
        NodeList nodos = doc.getElementsByTagNameNS("*", "pagoQr");
        java.util.List<PagoQr> lista = new java.util.ArrayList<>(nodos.getLength());
        for (int i = 0; i < nodos.getLength(); i++) {
            var el = (org.w3c.dom.Element) nodos.item(i);
            if (el.getElementsByTagNameNS("*", "referencia").getLength() == 0) continue;
            lista.add(new PagoQr(
                    texto(el, "referencia"),
                    texto(el, "cuentaOrigen"),
                    texto(el, "establecimiento"),
                    new BigDecimal(texto(el, "importe")),
                    texto(el, "moneda"),
                    texto(el, "estado"),
                    textoOpcional(el, "fecha")));
        }
        return java.util.List.copyOf(lista);
    }

    /**
     * Operación SOAP de perfil/administración: devuelve cada elemento {@code elemento} de la respuesta como mapa
     * campo → texto; las listas anidadas de cuentas quedan en "cuentas" como lista de mapas.
     */
    java.util.List<Map<String, Object>> registros(String operacion, Map<String, String> parametros, String elemento) throws IOException {
        NodeList nodos = invocar(operacion, parametros).getElementsByTagNameNS("*", elemento);
        java.util.List<Map<String, Object>> lista = new java.util.ArrayList<>();
        for (int i = 0; i < nodos.getLength(); i++) {
            Map<String, Object> fila = new java.util.LinkedHashMap<>();
            java.util.List<Map<String, Object>> cuentas = new java.util.ArrayList<>();
            for (org.w3c.dom.Node h = nodos.item(i).getFirstChild(); h != null; h = h.getNextSibling()) {
                if (!(h instanceof org.w3c.dom.Element campo)) continue;
                if ("cuentas".equals(campo.getLocalName()) && campo.getElementsByTagNameNS("*", "numero").getLength() > 0) {
                    cuentas.add(Map.of("numero", texto(campo, "numero"), "moneda", texto(campo, "moneda"), "saldo", texto(campo, "saldo")));
                } else {
                    fila.put(campo.getLocalName(), campo.getTextContent().strip());
                }
            }
            if (!cuentas.isEmpty() || "clienteDetalle".equals(elemento)) fila.put("cuentas", cuentas);
            lista.add(fila);
        }
        return lista;
    }

    private static String textoOpcional(org.w3c.dom.Element elemento, String nombre) {
        NodeList hijos = elemento.getElementsByTagNameNS("*", nombre);
        return hijos.getLength() == 0 ? "" : hijos.item(0).getTextContent().strip();
    }

    private Document invocar(String operacion, Map<String, String> parametros) throws IOException {
        try {
            StringWriter contenido = new StringWriter();
            XMLStreamWriter xml = XMLOutputFactory.newFactory().createXMLStreamWriter(contenido);
            xml.writeStartDocument("UTF-8", "1.0");
            xml.writeStartElement("soap", "Envelope", SOAP);
            xml.writeNamespace("soap", SOAP);
            xml.writeStartElement("soap", "Body", SOAP);
            xml.writeStartElement("ns", operacion, NS);
            xml.writeNamespace("ns", NS);
            for (var parametro : parametros.entrySet()) {
                xml.writeStartElement(parametro.getKey());
                xml.writeCharacters(parametro.getValue());
                xml.writeEndElement();
            }
            xml.writeEndElement(); xml.writeEndElement(); xml.writeEndElement(); xml.writeEndDocument(); xml.close();

            HttpRequest solicitud = HttpRequest.newBuilder(endpoint).timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "text/xml; charset=utf-8").header("SOAPAction", "\"\"")
                    .POST(HttpRequest.BodyPublishers.ofString(contenido.toString())).build();
            HttpResponse<String> respuesta = http.send(solicitud, HttpResponse.BodyHandlers.ofString());
            DocumentBuilderFactory fabrica = DocumentBuilderFactory.newInstance();
            fabrica.setNamespaceAware(true);
            fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            fabrica.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            fabrica.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            fabrica.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            Document documento = fabrica.newDocumentBuilder().parse(new InputSource(new StringReader(respuesta.body())));
            String fallo = textoOpcional(documento, "Fault");
            if (!fallo.isBlank()) {
                String mensaje = textoOpcional(documento, "faultstring");
                throw new IOException(mensaje.isBlank() ? "EurekaBank rechazó la operación SOAP." : mensaje);
            }
            if (respuesta.statusCode() < 200 || respuesta.statusCode() >= 300)
                throw new IOException("El servicio SOAP respondió HTTP " + respuesta.statusCode() + ".");
            return documento;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("La solicitud SOAP fue interrumpida.", e);
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("No se pudo interpretar la respuesta SOAP.", e);
        }
    }

    private static String texto(Document documento, String nombre) throws IOException {
        String valor = textoOpcional(documento, nombre);
        if (valor.isBlank()) throw new IOException("Respuesta SOAP incompleta: " + nombre);
        return valor;
    }

    private static String texto(org.w3c.dom.Element elemento, String nombre) throws IOException {
        NodeList hijos = elemento.getElementsByTagNameNS("*", nombre);
        if (hijos.getLength() == 0) throw new IOException("Respuesta SOAP incompleta: " + nombre);
        return hijos.item(0).getTextContent().strip();
    }

    private static java.time.LocalDateTime fecha(org.w3c.dom.Element elemento) throws IOException {
        try {
            return javax.xml.datatype.DatatypeFactory.newInstance().newXMLGregorianCalendar(texto(elemento, "fecha"))
                    .toGregorianCalendar().toZonedDateTime().toLocalDateTime();
        } catch (Exception e) { throw new IOException("Fecha de movimiento SOAP inválida.", e); }
    }

    private static String textoOpcional(Document documento, String nombre) {
        NodeList elementos = documento.getElementsByTagNameNS("*", nombre);
        return elementos.getLength() == 0 ? "" : elementos.item(0).getTextContent().strip();
    }
}
