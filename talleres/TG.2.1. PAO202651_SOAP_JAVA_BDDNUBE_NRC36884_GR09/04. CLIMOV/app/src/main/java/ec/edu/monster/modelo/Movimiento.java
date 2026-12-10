package ec.edu.monster.modelo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Locale;

public final class Movimiento implements Serializable {
    public final String cuenta;
    public final int numero;
    public final String fecha;
    public final String tipo;
    public final String accion;
    public final BigDecimal importe;
    // Cuenta del otro lado de una transferencia; vacía en otros movimientos.
    public final String cuentaReferencia;

    public Movimiento(String cuenta, int numero, String fecha, String tipo,
                      String accion, BigDecimal importe) {
        this(cuenta, numero, fecha, tipo, accion, importe, "");
    }

    public Movimiento(String cuenta, int numero, String fecha, String tipo,
                      String accion, BigDecimal importe, String cuentaReferencia) {
        this.cuentaReferencia = cuentaReferencia == null ? "" : cuentaReferencia;
        this.cuenta = cuenta;
        this.numero = numero;
        this.fecha = fecha;
        this.tipo = tipo;
        this.accion = accion;
        this.importe = importe;
    }

    public String importeFormateado() {
        return importe != null ? String.format(Locale.US, "%,.2f", importe) : "0.00";
    }

    @Override public String toString() {
        return fecha + "  ·  " + tipo + "  ·  " + accion + "  ·  " + importeFormateado();
    }
}
