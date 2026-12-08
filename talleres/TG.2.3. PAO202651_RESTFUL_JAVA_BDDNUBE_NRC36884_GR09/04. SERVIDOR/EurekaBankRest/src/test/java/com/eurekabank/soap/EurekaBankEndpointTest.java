package com.eurekabank.soap;

import com.eurekabank.TestDbHelper;
import com.eurekabank.config.JpaUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.xml.ws.WebServiceContext;
import jakarta.xml.ws.handler.MessageContext;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EurekaBankEndpointTest {
    private EurekaBankEndpoint endpoint;
    private TestDbHelper.SeedIds datos;
    private HttpServletRequest request;

    @BeforeEach
    void preparar() {
        TestDbHelper.initH2Schema();
        datos = TestDbHelper.seedBaseline();
        request = mock(HttpServletRequest.class);
        when(request.isSecure()).thenReturn(true);
        var contexto = mock(WebServiceContext.class);
        var mensaje = mock(MessageContext.class);
        when(contexto.getMessageContext()).thenReturn(mensaje);
        when(mensaje.get(MessageContext.SERVLET_REQUEST)).thenReturn(request);
        endpoint = new EurekaBankEndpoint();
        endpoint.contexto = contexto;
    }

    @AfterEach
    void cerrar() {
        JpaUtil.close();
    }

    @Test
    void requiereSesionYRespetaPropiedadRolYCsrf() throws Exception {
        assertEquals("NO_AUTENTICADO", assertThrows(EurekaBankFault.class,
            endpoint::listarCuentas).getFaultInfo().codigo);
        autenticarCliente();
        var cuenta = datos.idCuentaActiva();
        assertEquals("NO_AUTORIZADO", assertThrows(EurekaBankFault.class,
            () -> endpoint.consultarCuenta(datos.idCuentaComercio())).getFaultInfo().codigo);
        assertEquals("NO_AUTORIZADO", assertThrows(EurekaBankFault.class,
            () -> endpoint.emitirCodigoQr(datos.idEstablecimiento(), "token")).getFaultInfo().codigo);
        assertEquals("CSRF_INVALIDO", assertThrows(EurekaBankFault.class,
            () -> endpoint.depositar(cuenta, BigDecimal.ONE, "Prueba", "incorrecto")).getFaultInfo().codigo);
        assertEquals(new BigDecimal("2500.00"), endpoint.consultarCuenta(cuenta).saldo);
    }

    @Test
    void confirmaUnPagoUnaVezYPermiteRevertirlo() throws Exception {
        autenticarCliente();
        var cuenta = datos.idCuentaActiva();
        var tokenQr = datos.tokenActivo();
        var importe = new BigDecimal("45.50");
        var pendiente = endpoint.consultarComercioQr(tokenQr);
        var referencia = endpoint.confirmarPagoQr(cuenta, tokenQr, importe, pendiente.claveIdempotencia, "token");
        assertEquals(new BigDecimal("2454.50"), endpoint.consultarCuenta(cuenta).saldo);
        assertEquals(referencia, endpoint.consultarComprobante(referencia).referencia);
        assertThrows(EurekaBankFault.class, () ->
            endpoint.confirmarPagoQr(cuenta, tokenQr, importe, pendiente.claveIdempotencia, "token"));
        endpoint.anularPagoQr(referencia, "token");
        assertEquals("ANULADO", endpoint.consultarComprobante(referencia).estado);
        assertEquals(new BigDecimal("2500.00"), endpoint.consultarCuenta(cuenta).saldo);
    }

    private void autenticarCliente() {
        var session = mock(HttpSession.class);
        Map<String, Object> atributos = new HashMap<>();
        atributos.put("clienteId", datos.idCliente());
        atributos.put("rol", "CLIENTE");
        atributos.put("csrfToken", "token");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(anyString())).thenAnswer(i -> atributos.get(i.getArgument(0)));
        doAnswer(i -> {
            atributos.put(i.getArgument(0), i.getArgument(1));
            return null;
        }).when(session).setAttribute(anyString(), any());
    }
}
