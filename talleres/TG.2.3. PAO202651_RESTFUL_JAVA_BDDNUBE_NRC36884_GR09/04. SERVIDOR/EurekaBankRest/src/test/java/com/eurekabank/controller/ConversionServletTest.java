package com.eurekabank.controller;

import com.eurekabank.model.Cuenta;
import com.eurekabank.service.ConversionService;
import com.eurekabank.service.CuentaService;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class ConversionServletTest {
    @Test
    void conservaElSaldoYExplicaLaCaidaDelProveedor() throws Exception {
        var request = mock(HttpServletRequest.class);
        var response = mock(HttpServletResponse.class);
        var session = mock(HttpSession.class);
        var dispatcher = mock(RequestDispatcher.class);
        var cuentas = mock(CuentaService.class);
        var cuenta = new Cuenta();
        cuenta.setSaldo(new BigDecimal("2500.00"));
        var saldos = List.of(cuenta);
        var conversion = new ConversionService((origen, destino) -> {
            throw new IllegalStateException("El servicio externo de conversión no está disponible");
        });
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("clienteId")).thenReturn(1L);
        when(session.getAttribute("csrfToken")).thenReturn("token");
        when(request.getParameter("csrfToken")).thenReturn("token");
        when(request.getParameter("importe")).thenReturn("2500.00");
        when(request.getParameter("origen")).thenReturn("USD");
        when(request.getParameter("destino")).thenReturn("EUR");
        when(cuentas.listarPorCliente(1L)).thenReturn(saldos);
        when(request.getRequestDispatcher("/WEB-INF/views/conversion.jsp")).thenReturn(dispatcher);

        new ConversionServlet(conversion, cuentas).doPost(request, response);

        verify(request).setAttribute("cuentas", saldos);
        verify(request).setAttribute("error", "El servicio externo de conversión no está disponible");
        verify(request, never()).setAttribute(eq("conversion"), any());
        verify(dispatcher).forward(request, response);
    }
}
