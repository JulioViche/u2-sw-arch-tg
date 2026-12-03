namespace ec.edu.monster.Modelos;

public sealed record Cuenta(string Numero, string Moneda, decimal Saldo)
{
    public string NombreMoneda => Moneda == "01" || Moneda.Equals("SOLES", StringComparison.OrdinalIgnoreCase) || Moneda.Equals("PEN", StringComparison.OrdinalIgnoreCase)
        ? "Soles"
        : Moneda == "02" || Moneda.Equals("DOLARES", StringComparison.OrdinalIgnoreCase) || Moneda.Equals("USD", StringComparison.OrdinalIgnoreCase)
            ? "Dólares"
            : Moneda == "03" || Moneda.Equals("EUROS", StringComparison.OrdinalIgnoreCase) || Moneda.Equals("EUR", StringComparison.OrdinalIgnoreCase)
                ? "Euros"
                : $"Moneda {Moneda}";

    public string Simbolo => NombreMoneda == "Soles" ? "S/" : NombreMoneda == "Dólares" ? "$" : NombreMoneda == "Euros" ? "€" : Moneda;
    public string SaldoFormateado => Saldo.ToString("N2");
    public string Etiqueta => $"{Numero} · {NombreMoneda} · {Simbolo} {SaldoFormateado}";
}
