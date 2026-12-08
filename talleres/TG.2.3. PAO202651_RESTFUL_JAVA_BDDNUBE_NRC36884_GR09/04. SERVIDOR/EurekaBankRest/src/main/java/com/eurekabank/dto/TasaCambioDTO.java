package com.eurekabank.dto;

import java.math.BigDecimal;

/**
 * DTO inmutable con el detalle de la tasa externa y resultado de conversion monetaria.
 */
public record TasaCambioDTO(
    String monedaOrigen,
    String monedaDestino,
    BigDecimal tasa,
    String fechaReferencia,
    BigDecimal importeOriginal,
    BigDecimal importeConvertido,
    boolean mismaMoneda
) {
}
