package com.eurekabank.controller;

import com.eurekabank.dto.TasaCambioDTO;
import com.eurekabank.model.Cuenta;
import com.eurekabank.service.ConversionService;
import com.eurekabank.service.CuentaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

/**
 * Controlador del Mashup de conversion monetaria con Frankfurter API (RF08, RF09).
 */
@WebServlet("/conversion")
public class ConversionServlet extends HttpServlet {

    private final ConversionService conversionService;
    private final CuentaService cuentaService;

    public ConversionServlet() {
        this(new ConversionService(), new CuentaService());
    }

    ConversionServlet(ConversionService conversionService, CuentaService cuentaService) {
        this.conversionService = conversionService;
        this.cuentaService = cuentaService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
        throws ServletException, IOException {
        cargarCuentas(request);
        ServletHelper.forward(request, response, "conversion.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
        throws ServletException, IOException {
        if (!ServletHelper.verificarCsrf(request, response)) {
            return;
        }
        cargarCuentas(request);

        String importeRaw = request.getParameter("importe");
        String origen = request.getParameter("origen");
        String destino = request.getParameter("destino");

        request.setAttribute("importe", importeRaw);
        request.setAttribute("origen", origen);
        request.setAttribute("destino", destino);

        try {
            BigDecimal importe = new BigDecimal(importeRaw);
            TasaCambioDTO conversion = conversionService.convertir(importe, origen, destino);
            request.setAttribute("conversion", conversion);
            request.setAttribute("importe", conversion.importeOriginal());
            request.setAttribute("origen", conversion.monedaOrigen());
            request.setAttribute("destino", conversion.monedaDestino());
            request.setAttribute("resultado", conversion.importeConvertido());
        } catch (IllegalArgumentException e) {
            request.setAttribute("error", "Datos inválidos para la conversión: " + e.getMessage());
        } catch (IllegalStateException e) {
            request.setAttribute("error", e.getMessage());
        } catch (Exception e) {
            request.setAttribute("error", "No fue posible consultar la tasa de cambio en este momento");
        }

        ServletHelper.forward(request, response, "conversion.jsp");
    }

    private void cargarCuentas(HttpServletRequest request) {
        Long clienteId = ServletHelper.getClienteId(request);
        List<Cuenta> cuentas = cuentaService.listarPorCliente(clienteId);
        request.setAttribute("cuentas", cuentas);
    }
}
