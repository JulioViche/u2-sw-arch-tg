using EurekaBank.Cliente.Modelos;

namespace EurekaBank.Cliente.Servicios;

public interface IEurekaBankApiClient
{
    Task<LoginResponse> LoginAsync(LoginRequest request, CancellationToken cancellationToken = default);
    Task<IReadOnlyList<CuentaDto>> ConsultarCuentasAsync(string token, CancellationToken cancellationToken = default);
    Task<IReadOnlyList<MovimientoDto>> ConsultarMovimientosAsync(string cuenta, string token, CancellationToken cancellationToken = default);
    Task<RetiroResponse> RetirarAsync(RetiroRequest request, string token, CancellationToken cancellationToken = default);
    Task<DepositoResponse> DepositarAsync(DepositoRequest request, string token, CancellationToken cancellationToken = default);
    Task<TransferenciaResponse> TransferirAsync(TransferenciaRequest request, string token, CancellationToken cancellationToken = default);
    Task CerrarSesionAsync(string? token, CancellationToken cancellationToken = default);
    Task<TasaCambioDto> ConvertirMonedaAsync(string origen, string destino, decimal monto, string token, CancellationToken cancellationToken = default);
    Task<IReadOnlyList<AgenciaDto>> ListarAgenciasAsync(string token, CancellationToken cancellationToken = default);
    Task<IReadOnlyList<EstablecimientoDto>> ListarEstablecimientosAsync(string token, CancellationToken cancellationToken = default);
    Task<string> GenerarQrBase64Async(string tokenQr, string token, CancellationToken cancellationToken = default);
    Task<PagoQrDto> PagarConQrAsync(string cuentaOrigen, string tokenQr, decimal importe, string? claveIdempotencia, string token, CancellationToken cancellationToken = default);
    Task<IReadOnlyList<PagoQrDto>> ListarPagosQrAsync(string token, CancellationToken cancellationToken = default);
    Task<bool> AnularPagoQrAsync(string referencia, string token, CancellationToken cancellationToken = default);
}
