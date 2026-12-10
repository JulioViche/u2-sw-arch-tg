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
    decimal Importe,
    string? CuentaReferencia = null)
{
    // Cuenta del otro lado de una transferencia; "—" en otros movimientos.
    public string CuentaRelacionada => string.IsNullOrWhiteSpace(CuentaReferencia) ? "—" : CuentaReferencia;
    public bool EsIngreso => Accion.Contains("INGRESO", StringComparison.OrdinalIgnoreCase)
        || Accion.Contains("CREDITO", StringComparison.OrdinalIgnoreCase)
        || Accion.Contains("ABONO", StringComparison.OrdinalIgnoreCase)
        || Accion.Contains("DEP", StringComparison.OrdinalIgnoreCase);

    public string Signo => EsIngreso ? "+ " : "- ";
    public string ImporteFormateado => Importe.ToString("N2");
    public string FechaFormateada => Fecha.ToString("yyyy-MM-dd HH:mm");
}

public sealed record TasaCambioDto(
    string Origen,
    string Destino,
    decimal Tasa,
    string Fecha,
    decimal MontoOriginal,
    decimal MontoConvertido);

public sealed record AgenciaDto(
    string Codigo,
    string Nombre,
    string Direccion,
    string Ciudad,
    string Provincia,
    string Telefono,
    string Correo,
    decimal Latitud,
    decimal Longitud,
    string Horario,
    string Servicios,
    string Estado);

public sealed record EstablecimientoDto(
    int IdEstablecimiento,
    string Nombre,
    string Ruc,
    string Direccion,
    string Telefono,
    string Correo,
    string CuentaReceptora,
    string TokenQr,
    string Estado);

public sealed record PagoQrDto(
    string Referencia,
    string CuentaOrigen,
    string Establecimiento,
    decimal Importe,
    string Moneda,
    string Estado,
    string Fecha);

public sealed record PerfilDto(
    string CodigoCliente,
    string Usuario,
    string Nombre,
    string Identificacion,
    string Ciudad,
    string Direccion,
    string Telefono,
    string Correo,
    string Rol)
{
    public bool EsAdmin => Rol == "ADMIN";
}

public sealed record RegistrarEstablecimientoRequest(
    string Nombre,
    string Ruc,
    string Direccion,
    string? Telefono,
    string? Correo,
    string CuentaReceptora);

public sealed record CodigoQrDto(
    int IdQr,
    int IdEstablecimiento,
    string Establecimiento,
    string TokenQr,
    string Estado,
    string Creacion,
    string Expiracion);

public sealed record LecturaQrDto(string TokenQr, EstablecimientoDto Establecimiento);

public sealed record ComprobanteQrDto(
    string Referencia,
    string Fecha,
    string Establecimiento,
    string Ruc,
    string CuentaOrigen,
    string CuentaDestino,
    decimal Importe,
    string Moneda,
    string Estado);

public sealed record ClienteResumenDto(
    string Codigo, string NombreCompleto, string Dni, string Ciudad, string Telefono, string Correo, string Usuario, int Cuentas);

public sealed record ClienteDetalleDto(
    string Codigo, string Paterno, string Materno, string Nombre, string Dni, string Ciudad, string Direccion,
    string Telefono, string Correo, string Usuario, string Rol, IReadOnlyList<CuentaDto> Cuentas);

public sealed record RegistrarClienteRequest(
    string Paterno, string Materno, string Nombre, string Dni, string Ciudad, string Direccion,
    string? Telefono, string? Correo, string Usuario, string Contrasena, string Moneda);

public sealed record ClienteRegistradoDto(string Codigo, string NombreCompleto, string Cuenta, string Moneda, string Usuario);

/// <summary>Cobro QR con importe fijado por el servidor; Contenido es el texto del QR.</summary>
public sealed record SolicitudPagoDto(
    string Token, string Contenido, int IdEstablecimiento, string Establecimiento, string Ruc, decimal Importe,
    string Moneda, string Expira, bool Pagada, bool Vigente, string? QrBase64)
{
    public static bool EsTokenSolicitud(string? texto)
    {
        var t = (texto ?? "").Trim();
        if (t.StartsWith("EUREKABANK|PAY|", StringComparison.Ordinal)) t = t["EUREKABANK|PAY|".Length..];
        return t.Length == 64 && t.All(Uri.IsHexDigit);
    }
}
