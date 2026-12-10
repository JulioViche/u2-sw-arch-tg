namespace ec.edu.monster.Modelos;

public sealed record TasaCambio(
    string Origen,
    string Destino,
    decimal Tasa,
    string Fecha,
    decimal MontoOriginal,
    decimal MontoConvertido);

public sealed record Agencia(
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

public sealed record Establecimiento(
    int IdEstablecimiento,
    string Nombre,
    string Ruc,
    string Direccion,
    string Telefono,
    string Correo,
    string CuentaReceptora,
    string TokenQr,
    string Estado);

public sealed record PagoQr(
    string Referencia,
    string CuentaOrigen,
    string Establecimiento,
    decimal Importe,
    string Moneda,
    string Estado,
    string Fecha);

public sealed record Perfil(string CodigoCliente, string Usuario, string Nombre, string Identificacion, string Ciudad,
    string Direccion, string Telefono, string Correo, string Rol)
{
    public bool EsAdmin => Rol == "ADMIN";
}

public sealed record CodigoQrEmitido(int IdQr, int IdEstablecimiento, string Establecimiento, string TokenQr, string Estado,
    string Creacion, string Expiracion);

public sealed record ComprobanteQr(string Referencia, string Fecha, string Establecimiento, string Ruc, string CuentaOrigen,
    string CuentaDestino, decimal Importe, string Moneda, string Estado);

public sealed record ClienteResumen(string Codigo, string NombreCompleto, string Dni, string Ciudad, string Telefono,
    string Correo, string Usuario, int Cuentas);

public sealed record ClienteDetalle(string Codigo, string Paterno, string Materno, string Nombre, string Dni, string Ciudad,
    string Direccion, string Telefono, string Correo, string Usuario, string Rol, IReadOnlyList<Cuenta> Cuentas);

public sealed record NuevoCliente(string Paterno, string Materno, string Nombre, string Dni, string Ciudad, string Direccion,
    string? Telefono, string? Correo, string Usuario, string Contrasena, string Moneda);

public sealed record ClienteRegistrado(string Codigo, string NombreCompleto, string Cuenta, string Moneda, string Usuario);

/// <summary>Cobro QR con importe fijado por el servidor; Contenido es el texto del QR.</summary>
public sealed record SolicitudPago(string Token, string Contenido, int IdEstablecimiento, string Establecimiento, string Ruc,
    decimal Importe, string Moneda, string Expira, bool Pagada, bool Vigente, string QrBase64)
{
    public static bool EsToken(string? texto)
    {
        var t = (texto ?? "").Trim();
        if (t.StartsWith("EUREKABANK|PAY|", StringComparison.Ordinal)) t = t["EUREKABANK|PAY|".Length..];
        return t.Length == 64 && t.All(Uri.IsHexDigit);
    }
}
