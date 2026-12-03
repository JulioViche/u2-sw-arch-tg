package ec.edu.monster.modelo;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public record Cuenta(String numero, String moneda, BigDecimal saldo) {
    public String nombreMoneda() {
        return "01".equals(moneda) ? "Soles" : "02".equals(moneda) ? "Dólares" : "03".equals(moneda) ? "Euros" : "Moneda " + moneda;
    }

    public String simbolo() {
        return "01".equals(moneda) ? "S/" : "02".equals(moneda) ? "$" : "03".equals(moneda) ? "€" : moneda;
    }

    public String saldoFormateado() {
        if (saldo == null) return "0.00";
        var formato = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-EC"));
        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);
        return formato.format(saldo);
    }

    @Override
    public String toString() {
        return numero + "  |  " + nombreMoneda() + "  |  " + simbolo() + " " + saldoFormateado();
    }
}
