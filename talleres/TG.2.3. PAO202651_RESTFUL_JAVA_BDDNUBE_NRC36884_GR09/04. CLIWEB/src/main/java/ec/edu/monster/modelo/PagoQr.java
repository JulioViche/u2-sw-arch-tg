package ec.edu.monster.modelo;

import java.math.BigDecimal;

public record PagoQr(
        String referencia,
        String cuentaOrigen,
        String establecimiento,
        BigDecimal importe,
        String moneda,
        String estado,
        String fecha) {
}
