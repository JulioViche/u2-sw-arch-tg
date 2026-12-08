package com.eurekabank.integration;

import com.eurekabank.dto.TasaCambioDTO;

/**
 * Contrato polimorfico para proveedores externos de tasas de cambio monetario.
 */
public interface ExchangeRateProvider {

    TasaCambioDTO consultarTasa(String origen, String destino);
}
