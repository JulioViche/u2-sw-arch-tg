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
    private static final String PREFIJO = "EUREKABANK|PAY|";

    /** Token que acepta el servidor a partir del texto leído del QR (misma regla que el servidor). */
    public static String tokenDeQr(String texto) {
        String t = texto == null ? "" : texto.strip();
        return t.startsWith(PREFIJO) ? t.substring(PREFIJO.length()).strip() : t;
    }
}
