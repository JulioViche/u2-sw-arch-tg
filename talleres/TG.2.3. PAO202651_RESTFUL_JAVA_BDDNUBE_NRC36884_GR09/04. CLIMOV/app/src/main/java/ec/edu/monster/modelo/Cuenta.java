package ec.edu.monster.modelo;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public record Cuenta(String numero, String moneda, String monedaNombre, BigDecimal saldo) {
    public String nombreMoneda() {
        if ("01".equals(moneda) || "SOLES".equalsIgnoreCase(monedaNombre) || "PEN".equalsIgnoreCase(monedaNombre)) {
            return "Soles";
        }
        if ("02".equals(moneda) || "DOLARES".equalsIgnoreCase(monedaNombre) || "Dolares".equalsIgnoreCase(monedaNombre) || "USD".equalsIgnoreCase(monedaNombre)) {
            return "Dólares";
        }
        if ("03".equals(moneda) || "EUROS".equalsIgnoreCase(monedaNombre) || "EUR".equalsIgnoreCase(monedaNombre)) {
            return "Euros";
        }
        return monedaNombre == null || monedaNombre.isBlank() ? "Moneda " + moneda : monedaNombre;
    }

    public String simbolo() {
        if ("01".equals(moneda)) return "S/.";
        if ("02".equals(moneda)) return "$";
        if ("03".equals(moneda)) return "€";
        return "$";
    }

    public String saldoFormateado() {
        var formato = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-EC"));
        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);
        return formato.format(saldo);
    }

    @Override public String toString() {
        return numero + "  |  " + nombreMoneda() + "  |  " + simbolo() + " " + saldoFormateado();
    }
}
