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
}
