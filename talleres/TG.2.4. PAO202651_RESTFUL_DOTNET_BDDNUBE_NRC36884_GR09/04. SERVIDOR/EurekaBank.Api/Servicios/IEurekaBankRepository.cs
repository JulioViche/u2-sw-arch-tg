using EurekaBank.Api.Modelos;

namespace EurekaBank.Api.Servicios;

public interface IEurekaBankRepository
{
    Task<CredencialUsuario?> ObtenerCredencialAsync(string usuario, CancellationToken cancellationToken);
    Task<IReadOnlyList<CuentaResponse>> ConsultarCuentasAsync(string codigoCliente, CancellationToken cancellationToken);
    Task<IReadOnlyList<MovimientoResponse>> ConsultarMovimientosAsync(string cuenta, string codigoCliente, CancellationToken cancellationToken);
    Task<bool> RegistrarRetiroAsync(string cuenta, decimal importe, string codigoCliente, CancellationToken cancellationToken);
    Task<bool> RegistrarDepositoAsync(string cuenta, decimal importe, string codigoCliente, CancellationToken cancellationToken);
    Task<bool> TransferirAsync(string usuario, string codigoCliente, TransferenciaRequest solicitud, CancellationToken cancellationToken);
    Task<IReadOnlyList<AgenciaResponse>> ListarAgenciasActivasAsync(CancellationToken cancellationToken);
    Task<IReadOnlyList<EstablecimientoResponse>> ListarEstablecimientosAsync(CancellationToken cancellationToken);
    Task<PagoQrResponse> PagarConQrAsync(string codigoCliente, string cuentaOrigen, string tokenQr, decimal importe, string claveIdempotencia, CancellationToken cancellationToken);
    Task<IReadOnlyList<PagoQrResponse>> ListarPagosQrAsync(string codigoCliente, CancellationToken cancellationToken);
    Task<bool> AnularPagoQrAsync(string codigoCliente, string referencia, CancellationToken cancellationToken);
}
