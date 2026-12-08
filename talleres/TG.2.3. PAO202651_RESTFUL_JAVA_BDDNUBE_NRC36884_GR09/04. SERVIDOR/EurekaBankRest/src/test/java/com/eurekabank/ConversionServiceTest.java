package com.eurekabank;

import com.eurekabank.dto.TasaCambioDTO;
import com.eurekabank.integration.ExchangeRateProvider;
import com.eurekabank.service.ConversionService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConversionServiceTest {

    @Test
    void convierteUsdAEurConTasaExternaYFecha() {
        ExchangeRateProvider stub = (origen, destino) -> new TasaCambioDTO(
            origen, destino, new BigDecimal("0.86"), "2026-11-24", null, null, false
        );
        ConversionService service = new ConversionService(stub);

        TasaCambioDTO res = service.convertir(new BigDecimal("2700.00"), "usd", "eur");
        assertEquals("USD", res.monedaOrigen());
        assertEquals("EUR", res.monedaDestino());
        assertEquals(new BigDecimal("0.86"), res.tasa());
        assertEquals("2026-11-24", res.fechaReferencia());
        assertEquals(new BigDecimal("2322.00"), res.importeConvertido());
        assertFalse(res.mismaMoneda());
    }

    @Test
    void devuelveMismoImporteCuandoMonedasSonIgualesSinLlamarProveedor() {
        ExchangeRateProvider failIfCalled = (o, d) -> {
            throw new AssertionError("No debe invocar API externa cuando origen == destino");
        };
        ConversionService service = new ConversionService(failIfCalled);

        TasaCambioDTO res = service.convertir(new BigDecimal("150.5"), "USD", "USD");
        assertEquals(new BigDecimal("150.50"), res.importeConvertido());
        assertTrue(res.mismaMoneda());
    }

    @Test
    void validaMonedasEImportesYPropagaIndisponibilidadDeApi() {
        ConversionService service = new ConversionService((o, d) -> {
            throw new IllegalStateException("Servicio no disponible");
        });

        assertThrows(IllegalArgumentException.class, () -> service.convertir(new BigDecimal("-5"), "USD", "EUR"));
        assertThrows(IllegalArgumentException.class, () -> service.convertir(new BigDecimal("10"), "US", "EUR"));
        assertThrows(IllegalArgumentException.class, () -> service.convertir(new BigDecimal("10"), "ZZZ", "ZZZ"));
        assertThrows(IllegalStateException.class, () -> service.convertir(new BigDecimal("100"), "USD", "EUR"));
    }
}
