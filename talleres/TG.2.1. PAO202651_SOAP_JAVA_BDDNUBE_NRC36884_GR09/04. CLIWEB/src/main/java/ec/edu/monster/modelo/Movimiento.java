package ec.edu.monster.modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Movimiento(String cuenta, int numero, LocalDateTime fecha,
                         String tipo, String accion, BigDecimal importe) {
    public String getCuenta() { return cuenta; }
    public int getNumero() { return numero; }
    public LocalDateTime getFecha() { return fecha; }
    public String getTipo() { return tipo; }
    public String getAccion() { return accion; }
    public BigDecimal getImporte() { return importe; }
}
