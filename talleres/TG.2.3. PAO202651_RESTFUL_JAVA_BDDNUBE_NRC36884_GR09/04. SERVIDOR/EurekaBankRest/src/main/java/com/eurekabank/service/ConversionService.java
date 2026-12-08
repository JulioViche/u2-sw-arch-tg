package com.eurekabank.service;

import com.eurekabank.dto.TasaCambioDTO;
import com.eurekabank.integration.ExchangeRateProvider;
import com.eurekabank.integration.FrankfurterClient;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Currency;
import java.util.Locale;

/**
 * Servicio de conversion monetaria que integra datos externos via ExchangeRateProvider.
 */
public class ConversionService {

    private final ExchangeRateProvider provider;

    public ConversionService() {
        this(new FrankfurterClient());
    }

    public ConversionService(ExchangeRateProvider provider) {
        this.provider = provider;
    }

    public TasaCambioDTO convertir(BigDecimal importe, String origen, String destino) {
        if (importe == null || importe.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Importe inválido");
        }
        String monOrigen = normalizarMoneda(origen);
        String monDestino = normalizarMoneda(destino);

        if (monOrigen.equals(monDestino)) {
            return new TasaCambioDTO(
                monOrigen,
                monDestino,
                BigDecimal.ONE,
                LocalDate.now().toString(),
                importe.setScale(2, RoundingMode.HALF_UP),
                importe.setScale(2, RoundingMode.HALF_UP),
                true
            );
        }

        TasaCambioDTO tasaExterna = provider.consultarTasa(monOrigen, monDestino);
        BigDecimal convertido = importe.multiply(tasaExterna.tasa())
            .setScale(2, RoundingMode.HALF_UP);

        return new TasaCambioDTO(
            monOrigen,
            monDestino,
            tasaExterna.tasa(),
            tasaExterna.fechaReferencia(),
            importe.setScale(2, RoundingMode.HALF_UP),
            convertido,
            false
        );
    }

    private String normalizarMoneda(String codigo) {
        if (codigo == null) {
            throw new IllegalArgumentException("Código de moneda inválido");
        }
        String normalizado = codigo.trim().toUpperCase(Locale.ROOT);
        if (!normalizado.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("Código de moneda inválido: " + codigo);
        }
        Currency.getInstance(normalizado);
        return normalizado;
    }
}
