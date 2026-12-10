using System.ComponentModel.DataAnnotations;

namespace EurekaBank.Api.Modelos;

public sealed class LoginRequest
{
    [Required, StringLength(30, MinimumLength = 1)]
    public string Usuario { get; init; } = string.Empty;

    [Required, StringLength(1024, MinimumLength = 1)]
    public string Contrasena { get; init; } = string.Empty;
}

public sealed class DepositoRequest
{
    [Required, StringLength(8, MinimumLength = 1)]
    public string Cuenta { get; init; } = string.Empty;

    public decimal Importe { get; init; }
}

public sealed record CredencialUsuario(string Hash, string? CodigoCliente, string Rol = "CLIENTE");
public sealed record LoginResponse(bool Autenticado, string? Token);
public sealed record CuentaResponse(string Numero, string Moneda, decimal Saldo);
public sealed record DepositoResponse(bool Registrado);
public sealed class RetiroRequest
{
    [Required, StringLength(8, MinimumLength = 1)]
    public string Cuenta { get; init; } = string.Empty;

    public decimal Importe { get; init; }
}

public sealed record RetiroResponse(bool Registrado);

public sealed record TransferenciaRequest(
    string CuentaOrigen,
    string CuentaDestino,
    decimal Importe,
    Guid ClaveOperacion);
public sealed record TransferenciaResponse(bool Registrada);
public sealed record MovimientoResponse(
    int Numero,
    string Cuenta,
    DateTimeOffset Fecha,
    string Tipo,
    string Accion,
    decimal Importe,
    string? CuentaReferencia = null); // cuenta del otro lado de una transferencia

public sealed record TasaCambioResponse(
    string Origen,
    string Destino,
    decimal Tasa,
    string Fecha,
    decimal MontoOriginal,
    decimal MontoConvertido);

public sealed record AgenciaResponse(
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

public sealed record EstablecimientoResponse(
    int IdEstablecimiento,
    string Nombre,
    string Ruc,
    string Direccion,
    string Telefono,
    string Correo,
    string CuentaReceptora,
    string TokenQr,
    string Estado);

public sealed record PagoQrRequest(
    string CuentaOrigen,
    string TokenQr,
    decimal Importe,
    string? ClaveIdempotencia);

public sealed record PagoQrResponse(
    string Referencia,
    string CuentaOrigen,
    string Establecimiento,
    decimal Importe,
    string Moneda,
    string Estado,
    string Fecha);

public sealed record AnularPagoQrRequest(string Referencia);

public sealed record PerfilResponse(
    string CodigoCliente,
    string Usuario,
    string Nombre,
    string Identificacion,
    string Ciudad,
    string Direccion,
    string Telefono,
    string Correo,
    string Rol);

public sealed record RegistrarEstablecimientoRequest(
    string? Nombre,
    string? Ruc,
    string? Direccion,
    string? Telefono,
    string? Correo,
    string? CuentaReceptora);

public sealed record EmitirQrRequest(int IdEstablecimiento);

public sealed record CodigoQrResponse(
    int IdQr,
    int IdEstablecimiento,
    string Establecimiento,
    string TokenQr,
    string Estado,
    string Creacion,
    string Expiracion);

public sealed record LeerQrRequest(string? ImagenBase64);

public sealed record LecturaQrResponse(string TokenQr, EstablecimientoResponse Establecimiento);

public sealed record ComprobanteQrResponse(
    string Referencia,
    string Fecha,
    string Establecimiento,
    string Ruc,
    string CuentaOrigen,
    string CuentaDestino,
    decimal Importe,
    string Moneda,
    string Estado);

public sealed record ClienteResumenResponse(
    string Codigo, string NombreCompleto, string Dni, string Ciudad, string Telefono, string Correo, string Usuario, int Cuentas);

public sealed record ClienteDetalleResponse(
    string Codigo, string Paterno, string Materno, string Nombre, string Dni, string Ciudad, string Direccion,
    string Telefono, string Correo, string Usuario, string Rol, IReadOnlyList<CuentaResponse> Cuentas);

public sealed record RegistrarClienteRequest(
    string? Paterno, string? Materno, string? Nombre, string? Dni, string? Ciudad, string? Direccion,
    string? Telefono, string? Correo, string? Usuario, string? Contrasena, string? Moneda);

public sealed record ClienteRegistradoResponse(string Codigo, string NombreCompleto, string Cuenta, string Moneda, string Usuario);

public sealed record CrearSolicitudPagoRequest(int IdEstablecimiento, decimal Importe);

/// <summary>QR dinámico: el importe lo fija el servidor; Contenido es el texto que va dentro del QR.</summary>
public sealed record SolicitudPagoResponse(
    string Token, string Contenido, int IdEstablecimiento, string Establecimiento, string Ruc, decimal Importe,
    string Moneda, string Expira, bool Pagada, bool Vigente, string? QrBase64);
