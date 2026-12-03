namespace EurekaBank.Cliente.Modelos;

public sealed record LoginRequest(string Usuario, string Contrasena);
public sealed record LoginResponse(bool Autenticado, string? Token);
public sealed record CuentaDto(string Numero, string Moneda, decimal Saldo)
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
public sealed record DepositoRequest(string Cuenta, decimal Importe);
public sealed record DepositoResponse(bool Registrado);
public sealed record RetiroRequest(string Cuenta, decimal Importe);
public sealed record RetiroResponse(bool Registrado);
public sealed record TransferenciaRequest(string CuentaOrigen, string CuentaDestino, decimal Importe, Guid ClaveOperacion);
public sealed record TransferenciaResponse(bool Registrada);
public sealed record MovimientoDto(
    int Numero,
    string Cuenta,
    DateTimeOffset Fecha,
    string Tipo,
    string Accion,
    decimal Importe)
{
    public bool EsIngreso => Accion.Contains("INGRESO", StringComparison.OrdinalIgnoreCase)
        || Accion.Contains("CREDITO", StringComparison.OrdinalIgnoreCase)
        || Accion.Contains("ABONO", StringComparison.OrdinalIgnoreCase)
        || Accion.Contains("DEP", StringComparison.OrdinalIgnoreCase);

    public string Signo => EsIngreso ? "+ " : "- ";
    public string ImporteFormateado => Importe.ToString("N2");
    public string FechaFormateada => Fecha.ToString("yyyy-MM-dd HH:mm");
}
