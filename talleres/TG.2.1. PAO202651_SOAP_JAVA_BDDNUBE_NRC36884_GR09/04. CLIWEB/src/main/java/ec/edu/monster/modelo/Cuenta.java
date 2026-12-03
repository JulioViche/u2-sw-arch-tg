package ec.edu.monster.modelo;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public record Cuenta(String numero, String moneda, String monedaNombre, BigDecimal saldo) {
    public Cuenta(String numero, String moneda, BigDecimal saldo) {
        this(numero, moneda, "01".equals(moneda) ? "Soles" : "02".equals(moneda) ? "Dólares" : "03".equals(moneda) ? "Euros" : "Moneda " + moneda, saldo);
    }

    public String nombreMoneda() {
        return monedaNombre == null || monedaNombre.isBlank()
                ? ("01".equals(moneda) ? "Soles" : "02".equals(moneda) ? "Dólares" : "03".equals(moneda) ? "Euros" : "Moneda " + moneda)
                : ("Dolares".equalsIgnoreCase(monedaNombre) ? "Dólares" : monedaNombre);
    }

    public String simbolo() {
        return "01".equals(moneda) ? "S/" : "02".equals(moneda) ? "$" : "03".equals(moneda) ? "€" : moneda;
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
