package com.eurekabank.soap;

import com.eurekabank.security.CsrfUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.cfg.JsonNodeFeature;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.imageio.stream.ImageInputStream;

@WebServlet("/api/*")
public class EurekaBankRestServlet extends HttpServlet {
    private static final ObjectMapper JSON = new ObjectMapper()
        .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
        .configure(JsonNodeFeature.STRIP_TRAILING_BIGDECIMAL_ZEROES, false);
    private static final int MAX_IMAGE_BYTES = 12 * 1024 * 1024;

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse res) throws IOException {
        res.setCharacterEncoding("UTF-8");
        res.setHeader("Cache-Control", "no-store");
        res.setHeader("X-Content-Type-Options", "nosniff");
        EurekaBankEndpoint banco = new EurekaBankEndpoint(req);
        String metodo = req.getMethod();
        String ruta = req.getPathInfo() == null ? "" : req.getPathInfo();
        String[] partes = ruta.split("/");
        String csrf = req.getHeader("X-CSRF-Token");
        try {
            Object resultado;
            if (metodo.equals("POST") && ruta.equals("/sesion")) {
                JsonNode datos = leerJson(req);
                resultado = banco.iniciarSesion(texto(datos, "usuario"), texto(datos, "contrasena"));
            } else if (metodo.equals("DELETE") && ruta.equals("/sesion")) {
                banco.cerrarSesion(csrf);
                resultado = Map.of("mensaje", "Sesión cerrada");
            } else if (metodo.equals("GET") && ruta.equals("/perfil")) {
                resultado = banco.consultarPerfil();
            } else if (metodo.equals("GET") && ruta.equals("/cuentas")) {
                resultado = banco.listarCuentas();
            } else if (metodo.equals("POST") && ruta.equals("/cuentas/preparar")) {
                resultado = Map.of("clave", banco.prepararRegistroCuenta(csrf));
            } else if (metodo.equals("POST") && ruta.equals("/cuentas")) {
                JsonNode datos = leerJson(req);
                banco.registrarCuenta(texto(datos, "tipo"), texto(datos, "clave"), csrf);
                resultado = Map.of("mensaje", "Cuenta registrada");
            } else if (partes.length >= 3 && partes[1].equals("cuentas")) {
                long id = Long.parseLong(partes[2]);
                if (metodo.equals("GET") && partes.length == 3) {
                    resultado = banco.consultarCuenta(id);
                } else if (metodo.equals("GET") && partes.length == 4 && partes[3].equals("movimientos")) {
                    resultado = banco.consultarMovimientos(id);
                } else if (metodo.equals("POST") && partes.length == 4
                        && (partes[3].equals("depositos") || partes[3].equals("retiros"))) {
                    JsonNode datos = leerJson(req);
                    BigDecimal importe = decimal(datos, "importe");
                    String descripcion = textoOpcional(datos, "descripcion");
                    if (partes[3].equals("depositos")) banco.depositar(id, importe, descripcion, csrf);
                    else banco.retirar(id, importe, descripcion, csrf);
                    resultado = Map.of("mensaje", "Operación registrada");
                } else if (metodo.equals("POST") && partes.length == 4 && partes[3].equals("transferencias")) {
                    JsonNode datos = leerJson(req);
                    banco.transferir(id, texto(datos, "cuentaDestino"), decimal(datos, "importe"), csrf);
                    resultado = Map.of("mensaje", "Transferencia registrada");
                } else if (metodo.equals("POST") && partes.length == 4
                        && (partes[3].equals("activacion") || partes[3].equals("cierre"))) {
                    banco.cambiarEstadoCuenta(id, partes[3].equals("cierre"), csrf);
                    resultado = Map.of("mensaje", "Cuenta actualizada");
                } else throw EurekaBankFault.de("NO_ENCONTRADO", "Recurso no encontrado");
            } else if (metodo.equals("GET") && ruta.equals("/conversion")) {
                String importe = req.getParameter("importe");
                if (importe == null) throw new IllegalArgumentException();
                resultado = banco.convertirMoneda(new BigDecimal(importe),
                    req.getParameter("origen"), req.getParameter("destino"));
            } else if (metodo.equals("GET") && ruta.equals("/agencias")) {
                resultado = banco.listarAgencias();
            } else if (metodo.equals("GET") && ruta.equals("/comercios")) {
                resultado = banco.listarComerciosActivos();
            } else if (metodo.equals("GET") && ruta.equals("/codigos-qr")) {
                resultado = banco.listarCodigosQrActivos();
            } else if (metodo.equals("POST") && ruta.equals("/codigos-qr")) {
                resultado = Map.of("idQr", banco.emitirCodigoQr(entero(leerJson(req), "idEstablecimiento"), csrf));
            } else if (metodo.equals("GET") && partes.length == 4 && partes[1].equals("codigos-qr")
                    && partes[3].equals("imagen")) {
                byte[] imagen = banco.obtenerImagenQr(Long.parseLong(partes[2]));
                res.setContentType("image/png");
                res.getOutputStream().write(imagen);
                return;
            } else if (metodo.equals("POST") && ruta.equals("/codigos-qr/leer")) {
                banco.consultarPerfil();
                if (!CsrfUtil.esTokenValido(req.getSession(false), csrf)) {
                    throw EurekaBankFault.de("CSRF_INVALIDO", "Token CSRF inválido o ausente");
                }
                resultado = Map.of("contenido", leerQr(req));
            } else if (metodo.equals("POST") && ruta.equals("/pagos/consulta")) {
                banco.consultarPerfil();
                if (!CsrfUtil.esTokenValido(req.getSession(false), csrf)) {
                    throw EurekaBankFault.de("CSRF_INVALIDO", "Token CSRF inválido o ausente");
                }
                resultado = banco.consultarComercioQr(texto(leerJson(req), "token"));
            } else if (metodo.equals("POST") && ruta.equals("/pagos")) {
                JsonNode datos = leerJson(req);
                String referencia = banco.confirmarPagoQr(entero(datos, "idCuenta"), texto(datos, "token"),
                    decimal(datos, "importe"), texto(datos, "claveIdempotencia"), csrf);
                resultado = Map.of("referencia", referencia);
            } else if (metodo.equals("GET") && ruta.equals("/pagos")) {
                resultado = banco.listarPagos();
            } else if (partes.length >= 3 && partes[1].equals("pagos")) {
                if (metodo.equals("GET") && partes.length == 3) {
                    resultado = banco.consultarComprobante(partes[2]);
                } else if (metodo.equals("POST") && partes.length == 4 && partes[3].equals("anulacion")) {
                    banco.anularPagoQr(partes[2], csrf);
                    resultado = Map.of("mensaje", "Pago anulado");
                } else throw EurekaBankFault.de("NO_ENCONTRADO", "Recurso no encontrado");
            } else {
                throw EurekaBankFault.de("NO_ENCONTRADO", "Recurso no encontrado");
            }
            responder(res, 200, resultado);
        } catch (EurekaBankFault ex) {
            String codigo = ex.getFaultInfo().codigo;
            int estado = switch (codigo) {
                case "CREDENCIALES_INVALIDAS", "NO_AUTENTICADO" -> 401;
                case "NO_AUTORIZADO", "CSRF_INVALIDO", "HTTPS_REQUERIDO" -> 403;
                case "NO_ENCONTRADO" -> 404;
                case "ERROR_INTERNO" -> 500;
                default -> 400;
            };
            responder(res, estado, ex.getFaultInfo());
        } catch (IllegalArgumentException ex) {
            responder(res, 400, Map.of("codigo", "DATOS_INVALIDOS", "mensaje", "Los datos enviados no son válidos"));
        } catch (RuntimeException ex) {
            System.getLogger(getClass().getName()).log(System.Logger.Level.ERROR, "Error REST", ex);
            responder(res, 500, Map.of("codigo", "ERROR_INTERNO", "mensaje", "No fue posible completar la operación"));
        }
    }

    private static JsonNode leerJson(HttpServletRequest req) throws IOException {
        char[] datos = new char[16385];
        int leidos = 0;
        int n;
        var reader = req.getReader();
        while (leidos < datos.length && (n = reader.read(datos, leidos, datos.length - leidos)) != -1) leidos += n;
        if (leidos == datos.length) throw new IllegalArgumentException();
        try {
            JsonNode json = JSON.readTree(new String(datos, 0, leidos));
            if (json == null || !json.isObject()) throw new IllegalArgumentException();
            return json;
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException();
        }
    }

    private static String texto(JsonNode datos, String campo) {
        JsonNode valor = datos.get(campo);
        if (valor == null || !valor.isTextual() || valor.asText().isBlank()) throw new IllegalArgumentException();
        return valor.asText();
    }

    private static String textoOpcional(JsonNode datos, String campo) {
        JsonNode valor = datos.get(campo);
        if (valor == null || valor.isNull()) return null;
        if (!valor.isTextual()) throw new IllegalArgumentException();
        return valor.asText();
    }

    private static BigDecimal decimal(JsonNode datos, String campo) {
        JsonNode valor = datos.get(campo);
        if (valor == null || !valor.isNumber()) throw new IllegalArgumentException();
        return valor.decimalValue();
    }

    private static long entero(JsonNode datos, String campo) {
        JsonNode valor = datos.get(campo);
        if (valor == null || !valor.isIntegralNumber() || !valor.canConvertToLong()) throw new IllegalArgumentException();
        return valor.longValue();
    }

    private static String leerQr(HttpServletRequest req) throws IOException {
        byte[] bytes = req.getInputStream().readNBytes(MAX_IMAGE_BYTES + 1);
        if (bytes.length == 0 || bytes.length > MAX_IMAGE_BYTES) throw new IllegalArgumentException();
        try (ImageInputStream entrada = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            var lectores = ImageIO.getImageReaders(entrada);
            if (!lectores.hasNext()) throw new IllegalArgumentException();
            var lector = lectores.next();
            try {
                lector.setInput(entrada, true, true);
                int ancho = lector.getWidth(0), alto = lector.getHeight(0);
                if (ancho <= 0 || alto <= 0 || (long) ancho * alto > 40_000_000) throw new IllegalArgumentException();
                var imagen = lector.read(0);
                String contenido = new MultiFormatReader().decode(
                    new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(imagen)))).getText();
                if (!contenido.startsWith("EUREKABANK|PAY|")) throw new IllegalArgumentException();
                return contenido;
            } finally {
                lector.dispose();
            }
        } catch (com.google.zxing.NotFoundException ex) {
            throw new IllegalArgumentException();
        }
    }

    private static void responder(HttpServletResponse res, int estado, Object cuerpo) throws IOException {
        res.setStatus(estado);
        res.setContentType("application/json");
        JSON.writeValue(res.getWriter(), cuerpo);
    }
}
