package ec.edu.monster.modelo;

import java.math.BigDecimal;

public record TasaCambio(
        String origen,
        String destino,
        BigDecimal tasa,
        String fecha,
        BigDecimal montoOriginal,
        BigDecimal montoConvertido) {
}
