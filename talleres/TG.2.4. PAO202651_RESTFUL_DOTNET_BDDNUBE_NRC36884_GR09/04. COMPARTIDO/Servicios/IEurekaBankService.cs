using EurekaBank.Cliente.Modelos;

namespace EurekaBank.Cliente.Servicios;

public interface IEurekaBankService
{
    Task<LoginResponse> IniciarSesionAsync(string usuario, string contrasena, CancellationToken cancellationToken = default);
    Task<IReadOnlyList<CuentaDto>> ConsultarCuentasAsync(string token, CancellationToken cancellationToken = default);
    Task<IReadOnlyList<MovimientoDto>> ConsultarMovimientosAsync(string cuenta, string token, CancellationToken cancellationToken = default);
    Task<bool> RegistrarRetiroAsync(
        string cuenta,
        decimal importe,
        string? token = null,
        CancellationToken cancellationToken = default);

    Task<bool> RegistrarDepositoAsync(string cuenta, decimal importe, string token, CancellationToken cancellationToken = default);
    Task<bool> TransferirAsync(string cuentaOrigen, string cuentaDestino, decimal importe, Guid claveOperacion, string token, CancellationToken cancellationToken = default);
    Task CerrarSesionAsync(string? token, CancellationToken cancellationToken = default);
    Task<TasaCambioDto> ConvertirMonedaAsync(string origen, string destino, decimal monto, string token, CancellationToken cancellationToken = default);
    Task<IReadOnlyList<AgenciaDto>> ListarAgenciasAsync(string token, CancellationToken cancellationToken = default);
    Task<IReadOnlyList<EstablecimientoDto>> ListarEstablecimientosAsync(string token, CancellationToken cancellationToken = default);
    Task<string> GenerarQrBase64Async(string tokenQr, string token, CancellationToken cancellationToken = default);
    Task<PagoQrDto> PagarConQrAsync(string cuentaOrigen, string tokenQr, decimal importe, string? claveIdempotencia, string token, CancellationToken cancellationToken = default);
    Task<IReadOnlyList<PagoQrDto>> ListarPagosQrAsync(string token, CancellationToken cancellationToken = default);
    Task<bool> AnularPagoQrAsync(string referencia, string token, CancellationToken cancellationToken = default);
    Task<PerfilDto> ObtenerPerfilAsync(string token, CancellationToken cancellationToken = default);
    Task<EstablecimientoDto> RegistrarEstablecimientoAsync(RegistrarEstablecimientoRequest request, string token, CancellationToken cancellationToken = default);
    Task<IReadOnlyList<CodigoQrDto>> ListarCodigosQrAsync(string token, CancellationToken cancellationToken = default);
    Task<CodigoQrDto> EmitirCodigoQrAsync(int idEstablecimiento, string token, CancellationToken cancellationToken = default);
    Task<IReadOnlyList<ClienteResumenDto>> ListarClientesAsync(string? filtro, string token, CancellationToken cancellationToken = default);
    Task<ClienteDetalleDto> ObtenerClienteAsync(string codigo, string token, CancellationToken cancellationToken = default);
    Task<ClienteRegistradoDto> RegistrarClienteAsync(RegistrarClienteRequest solicitud, string token, CancellationToken cancellationToken = default);
    Task<SolicitudPagoDto> CrearSolicitudPagoAsync(int idEstablecimiento, decimal importe, string token, CancellationToken cancellationToken = default);
    Task<SolicitudPagoDto> ResolverSolicitudPagoAsync(string tokenSolicitud, string token, CancellationToken cancellationToken = default);
    Task<LecturaQrDto> LeerQrAsync(byte[] imagen, string token, CancellationToken cancellationToken = default);
    Task<ComprobanteQrDto> ObtenerComprobanteQrAsync(string referencia, string token, CancellationToken cancellationToken = default);
}
