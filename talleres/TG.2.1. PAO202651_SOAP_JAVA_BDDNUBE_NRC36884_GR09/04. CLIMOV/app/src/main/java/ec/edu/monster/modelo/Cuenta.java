package ec.edu.monster.modelo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Locale;

public record Cuenta(String numero, String moneda, BigDecimal saldo) implements Serializable {
    public String nombreMoneda() {
        if ("01".equals(moneda) || "PEN".equalsIgnoreCase(moneda) || (moneda != null && moneda.toLowerCase().contains("sol"))) {
            return "Soles";
        }
        if ("02".equals(moneda) || "USD".equalsIgnoreCase(moneda) || (moneda != null && moneda.toLowerCase().contains("dol"))) {
            return "Dólares";
        }
        if ("03".equals(moneda) || "EUR".equalsIgnoreCase(moneda) || (moneda != null && moneda.toLowerCase().contains("eur"))) {
            return "Euros";
        }
        return moneda != null ? ("Moneda " + moneda) : "Desconocida";
    }

    public String simbolo() {
        if ("01".equals(moneda) || "PEN".equalsIgnoreCase(moneda) || (moneda != null && moneda.toLowerCase().contains("sol"))) {
            return "S/.";
        }
        if ("02".equals(moneda) || "USD".equalsIgnoreCase(moneda) || (moneda != null && moneda.toLowerCase().contains("dol"))) {
            return "$";
        }
        if ("03".equals(moneda) || "EUR".equalsIgnoreCase(moneda) || (moneda != null && moneda.toLowerCase().contains("eur"))) {
            return "€";
        }
        return "$";
    }

    public String saldoFormateado() {
        return saldo != null ? String.format(Locale.US, "%,.2f", saldo) : "0.00";
    }

    public String etiquetaCompleta() {
        return "Cuenta " + numero + " · " + nombreMoneda() + " · " + simbolo() + " " + saldoFormateado();
    }

    @Override
    public String toString() {
        return etiquetaCompleta();
    }
}
