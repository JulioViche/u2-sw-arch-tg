using EurekaBank.Api.Modelos;

namespace EurekaBank.Api.Servicios;

public interface IEurekaBankService
{
    Task<LoginResponse> IniciarSesionAsync(string usuario, string contrasena, CancellationToken cancellationToken);
    Task<IReadOnlyList<CuentaResponse>?> ConsultarCuentasAsync(string? token, CancellationToken cancellationToken);
    Task<IReadOnlyList<MovimientoResponse>?> ConsultarMovimientosAsync(string? token, string cuenta, CancellationToken cancellationToken);
    Task<bool?> RegistrarRetiroAsync(string? token, string cuenta, decimal importe, CancellationToken cancellationToken);
    Task<bool?> RegistrarDepositoAsync(string? token, string cuenta, decimal importe, CancellationToken cancellationToken);
    Task<TransferenciaResponse?> TransferirAsync(string? token, TransferenciaRequest solicitud, CancellationToken cancellationToken);
    void CerrarSesion(string? token);
    Task<TasaCambioResponse?> ConvertirMonedaAsync(string? token, string origen, string destino, decimal monto, CancellationToken cancellationToken);
    Task<IReadOnlyList<AgenciaResponse>?> ListarAgenciasAsync(string? token, CancellationToken cancellationToken);
    Task<IReadOnlyList<EstablecimientoResponse>?> ListarEstablecimientosAsync(string? token, CancellationToken cancellationToken);
    string? GenerarQrBase64(string? token, string tokenQr);
    Task<PagoQrResponse?> PagarConQrAsync(string? token, PagoQrRequest solicitud, CancellationToken cancellationToken);
    Task<IReadOnlyList<PagoQrResponse>?> ListarPagosQrAsync(string? token, CancellationToken cancellationToken);
    Task<bool?> AnularPagoQrAsync(string? token, string referencia, CancellationToken cancellationToken);
    Task<PerfilResponse?> ObtenerPerfilAsync(string? token, CancellationToken cancellationToken);
    Task<EstablecimientoResponse?> RegistrarEstablecimientoAsync(string? token, RegistrarEstablecimientoRequest solicitud, CancellationToken cancellationToken);
    Task<CodigoQrResponse?> EmitirCodigoQrAsync(string? token, int idEstablecimiento, CancellationToken cancellationToken);
    Task<IReadOnlyList<CodigoQrResponse>?> ListarCodigosQrAsync(string? token, CancellationToken cancellationToken);
    Task<LecturaQrResponse?> LeerQrAsync(string? token, byte[] imagen, CancellationToken cancellationToken);
    Task<ComprobanteQrResponse?> ObtenerComprobanteQrAsync(string? token, string referencia, CancellationToken cancellationToken);
}

/// <summary>La sesión es válida pero no tiene el rol requerido (HTTP 403).</summary>
public sealed class SinPermisoException(string mensaje) : Exception(mensaje);
