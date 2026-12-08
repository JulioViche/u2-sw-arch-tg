package com.eurekabank.soap;

import com.eurekabank.TestDbHelper;
import com.eurekabank.config.JpaUtil;
import com.eurekabank.integration.QRGenerator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.BufferedReader;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EurekaBankRestServletTest {
    private final ObjectMapper json = new ObjectMapper();
    private EurekaBankRestServlet servlet;
    private TestDbHelper.SeedIds datos;
    private HttpSession sesion;
    private Map<String, Object> atributos;

    @BeforeEach
    void preparar() {
        TestDbHelper.initH2Schema();
        datos = TestDbHelper.seedBaseline();
        servlet = new EurekaBankRestServlet();
        sesion = mock(HttpSession.class);
        atributos = new HashMap<>();
        when(sesion.getAttribute(anyString())).thenAnswer(i -> atributos.get(i.getArgument(0)));
        doAnswer(i -> { atributos.put(i.getArgument(0), i.getArgument(1)); return null; })
            .when(sesion).setAttribute(anyString(), any());
        doAnswer(i -> { atributos.remove(i.getArgument(0)); return null; }).when(sesion).removeAttribute(anyString());
    }

    @AfterEach
    void cerrar() { JpaUtil.close(); }

    @Test
    void rechazaLaConsultaSinSesionConJsonY401() throws Exception {
        Resultado r = llamar("GET", "/cuentas", null, false, null);
        assertEquals(401, r.estado());
        assertEquals("NO_AUTENTICADO", r.json().get("codigo").asText());
    }

    @Test
    void rechazaHttpDesdeUnEquipoRemoto() throws Exception {
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse res = mock(HttpServletResponse.class);
        StringWriter salida = new StringWriter();
        when(req.getMethod()).thenReturn("GET");
        when(req.getPathInfo()).thenReturn("/cuentas");
        when(req.getRemoteAddr()).thenReturn("192.0.2.15");
        when(res.getWriter()).thenReturn(new PrintWriter(salida, true));
        servlet.service(req, res);
        verify(res).setStatus(403);
        assertEquals("HTTPS_REQUERIDO", json.readTree(salida.toString()).get("codigo").asText());
    }

    @Test
    void permiteSoloCuentasPropiasYExigeCsrfParaDepositar() throws Exception {
        atributos.put("clienteId", datos.idCliente());
        atributos.put("rol", "CLIENTE");
        atributos.put("csrfToken", "token-seguro");

        Resultado cuentas = llamar("GET", "/cuentas", null, true, null);
        assertEquals(200, cuentas.estado());
        assertEquals(2, cuentas.json().size());

        Resultado ajena = llamar("GET", "/cuentas/" + datos.idCuentaComercio(), null, true, null);
        assertEquals(403, ajena.estado());

        Resultado sinToken = llamar("POST", "/cuentas/" + datos.idCuentaActiva() + "/depositos",
            "{\"importe\":10,\"descripcion\":\"prueba\"}", true, null);
        assertEquals(403, sinToken.estado());

        Resultado saldo = llamar("GET", "/cuentas/" + datos.idCuentaActiva(), null, true, null);
        assertEquals(new BigDecimal("2500.00"), saldo.json().get("saldo").decimalValue().setScale(2));

        Resultado deposito = llamar("POST", "/cuentas/" + datos.idCuentaActiva() + "/depositos",
            "{\"importe\":10,\"descripcion\":\"prueba\"}", true, "token-seguro");
        assertEquals(200, deposito.estado());
        saldo = llamar("GET", "/cuentas/" + datos.idCuentaActiva(), null, true, null);
        assertEquals(new BigDecimal("2510.00"), saldo.json().get("saldo").decimalValue().setScale(2));
    }

    @Test
    void transferenciaRequiereCsrfYActualizaAmbosSaldosUnaVez() throws Exception {
        atributos.put("clienteId", datos.idCliente());
        atributos.put("rol", "CLIENTE");
        atributos.put("csrfToken", "token-seguro");
        String ruta = "/cuentas/" + datos.idCuentaActiva() + "/transferencias";
        String cuerpo = "{\"importe\":25,\"cuentaDestino\":\"99000012345\"}";
        assertEquals(403, llamar("POST", ruta, cuerpo, true, null).estado());
        assertEquals(200, llamar("POST", ruta, cuerpo, true, "token-seguro").estado());
        Resultado saldo = llamar("GET", "/cuentas/" + datos.idCuentaActiva(), null, true, null);
        assertEquals(new BigDecimal("2475.00"), saldo.json().get("saldo").decimalValue().setScale(2));
    }

    @Test
    void rechazaImporteConPrecisionOcultaPorRedondeoBinario() throws Exception {
        atributos.put("clienteId", datos.idCliente());
        atributos.put("rol", "CLIENTE");
        atributos.put("csrfToken", "token-seguro");
        Resultado r = llamar("POST", "/cuentas/" + datos.idCuentaActiva() + "/depositos",
            "{\"importe\":1.000000000000000000000001}", true, "token-seguro");
        assertEquals(400, r.estado());
        Resultado ceros = llamar("POST", "/cuentas/" + datos.idCuentaActiva() + "/depositos",
            "{\"importe\":1.000}", true, "token-seguro");
        assertEquals(400, ceros.estado());
        Resultado saldo = llamar("GET", "/cuentas/" + datos.idCuentaActiva(), null, true, null);
        assertEquals(new BigDecimal("2500.00"), saldo.json().get("saldo").decimalValue().setScale(2));
    }

    @Test
    void creaCuentaSoloUnaVezConClaveEmitidaParaLaSesion() throws Exception {
        atributos.put("clienteId", datos.idCliente());
        atributos.put("rol", "CLIENTE");
        atributos.put("csrfToken", "token-seguro");
        assertEquals(403, llamar("POST", "/cuentas/preparar", "{}", true, null).estado());
        Resultado preparacion = llamar("POST", "/cuentas/preparar", "{}", true, "token-seguro");
        assertEquals(200, preparacion.estado());
        String cuerpo = "{\"tipo\":\"AHORROS\",\"clave\":\"" + preparacion.json().get("clave").asText() + "\"}";
        assertEquals(200, llamar("POST", "/cuentas", cuerpo, true, "token-seguro").estado());
        assertEquals(400, llamar("POST", "/cuentas", cuerpo, true, "token-seguro").estado());
        assertEquals(3, llamar("GET", "/cuentas", null, true, null).json().size());
    }

    @Test
    void confirmaPagoQrSoloUnaVezYExigeCsrf() throws Exception {
        atributos.put("clienteId", datos.idCliente());
        atributos.put("rol", "CLIENTE");
        atributos.put("csrfToken", "token-seguro");
        String consulta = "{\"token\":\"" + datos.tokenActivo() + "\"}";
        assertEquals(403, llamar("POST", "/pagos/consulta", consulta, true, null).estado());
        Resultado pendiente = llamar("POST", "/pagos/consulta", consulta, true, "token-seguro");
        assertEquals(200, pendiente.estado());
        String cuerpo = "{\"idCuenta\":" + datos.idCuentaActiva() + ",\"token\":\"" + datos.tokenActivo()
            + "\",\"importe\":45.50,\"claveIdempotencia\":\"" + pendiente.json().get("claveIdempotencia").asText() + "\"}";
        assertEquals(200, llamar("POST", "/pagos", cuerpo, true, "token-seguro").estado());
        assertEquals(400, llamar("POST", "/pagos", cuerpo, true, "token-seguro").estado());
        Resultado saldo = llamar("GET", "/cuentas/" + datos.idCuentaActiva(), null, true, null);
        assertEquals(new BigDecimal("2454.50"), saldo.json().get("saldo").decimalValue().setScale(2));
    }

    @Test
    void interpretaImagenQrYRechazaImagenInvalida() throws Exception {
        atributos.put("clienteId", datos.idCliente());
        atributos.put("rol", "CLIENTE");
        atributos.put("csrfToken", "token-seguro");
        String contenido = "EUREKABANK|PAY|" + datos.tokenActivo();
        byte[] imagen = new QRGenerator().generarQR(contenido);
        assertEquals(401, llamarImagen(imagen, false, null).estado());
        assertEquals(403, llamarImagen(imagen, true, null).estado());
        Resultado leido = llamarImagen(imagen, true, "token-seguro");
        assertEquals(200, leido.estado());
        assertEquals(contenido, leido.json().get("contenido").asText());
        assertEquals(400, llamarImagen(new byte[] {1, 2, 3}, true, "token-seguro").estado());
    }

    @Test
    void conversionSinParametrosDevuelveErrorDeCliente() throws Exception {
        atributos.put("clienteId", datos.idCliente());
        atributos.put("rol", "CLIENTE");
        assertEquals(400, llamar("GET", "/conversion", null, true, null).estado());
    }

    private Resultado llamar(String metodo, String ruta, String cuerpo, boolean autenticada, String csrf) throws Exception {
        return llamar(metodo, ruta, cuerpo, autenticada, csrf, null);
    }

    private Resultado llamarImagen(byte[] imagen, boolean autenticada, String csrf) throws Exception {
        return llamar("POST", "/codigos-qr/leer", null, autenticada, csrf, imagen);
    }

    private Resultado llamar(String metodo, String ruta, String cuerpo, boolean autenticada, String csrf, byte[] imagen) throws Exception {
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse res = mock(HttpServletResponse.class);
        StringWriter salida = new StringWriter();
        int[] estado = {200};
        when(req.isSecure()).thenReturn(true);
        when(req.getMethod()).thenReturn(metodo);
        when(req.getPathInfo()).thenReturn(ruta);
        when(req.getHeader("X-CSRF-Token")).thenReturn(csrf);
        when(req.getSession(false)).thenReturn(autenticada ? sesion : null);
        when(req.getReader()).thenReturn(new BufferedReader(new StringReader(cuerpo == null ? "" : cuerpo)));
        if (imagen != null) {
            ByteArrayInputStream bytes = new ByteArrayInputStream(imagen);
            when(req.getInputStream()).thenReturn(new ServletInputStream() {
                @Override public int read() { return bytes.read(); }
                @Override public boolean isFinished() { return bytes.available() == 0; }
                @Override public boolean isReady() { return true; }
                @Override public void setReadListener(ReadListener listener) { }
            });
        }
        when(res.getWriter()).thenReturn(new PrintWriter(salida, true));
        doAnswer(i -> { estado[0] = i.getArgument(0); return null; }).when(res).setStatus(anyInt());
        servlet.service(req, res);
        return new Resultado(estado[0], json.readTree(salida.toString()));
    }

    private record Resultado(int estado, JsonNode json) {}
}
