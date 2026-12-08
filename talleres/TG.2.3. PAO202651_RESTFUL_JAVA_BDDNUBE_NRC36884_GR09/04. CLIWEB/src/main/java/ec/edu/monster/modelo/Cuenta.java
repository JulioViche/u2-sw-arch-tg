package ec.edu.monster.modelo;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public record Cuenta(String numero, String moneda, String monedaNombre, BigDecimal saldo) {
    public String nombreMoneda() {
        if ("Dolares".equalsIgnoreCase(monedaNombre) || "USD".equalsIgnoreCase(moneda) || "USD".equalsIgnoreCase(monedaNombre)) return "Dólares";
        if ("Euros".equalsIgnoreCase(monedaNombre) || "EUR".equalsIgnoreCase(moneda) || "03".equals(moneda)) return "Euros";
        if ("GBP".equalsIgnoreCase(moneda) || "GBP".equalsIgnoreCase(monedaNombre)) return "Libras";
        return monedaNombre == null || monedaNombre.isBlank() ? ("01".equals(moneda) ? "Soles" : "02".equals(moneda) ? "Dólares" : "Moneda " + moneda) : monedaNombre;
    }

    public String simbolo() {
        return "01".equals(moneda) ? "S/" : "02".equals(moneda) || "USD".equalsIgnoreCase(moneda) ? "$"
                : "03".equals(moneda) || "EUR".equalsIgnoreCase(moneda) ? "€"
                : "GBP".equalsIgnoreCase(moneda) ? "£" : moneda;
    }

    public String saldoFormateado() {
        var formato = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-EC"));
        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);
        return formato.format(saldo == null ? BigDecimal.ZERO : saldo);
    }

    public String getNumero() { return numero; }
    public String getMoneda() { return moneda; }
    public String getNombreMoneda() { return nombreMoneda(); }
    public String getSimbolo() { return simbolo(); }
    public String getSaldoFormateado() { return saldoFormateado(); }
    public BigDecimal getSaldo() { return saldo; }

    @Override
    public String toString() {
        return numero + " · " + nombreMoneda() + " · " + simbolo() + " " + saldoFormateado();
    }
}
