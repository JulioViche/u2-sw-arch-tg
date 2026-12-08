using ec.edu.monster.Modelos;

namespace ec.edu.monster.Servicios;

public interface IEurekaSoapClient
{
    Task<int> LoginAsync(string usuario, string contrasena, CancellationToken cancellationToken = default);
    Task<string?> CrearSesionAsync(string usuario, string contrasena, CancellationToken cancellationToken = default);
    Task<IReadOnlyList<Cuenta>> TraerCuentasAsync(string token, CancellationToken cancellationToken = default);
    Task<IReadOnlyList<Movimiento>> TraerMovimientosAsync(string token, string cuenta, CancellationToken cancellationToken = default);
    Task<int> RegistrarRetiroAsync(string token, string cuenta, decimal importe, CancellationToken cancellationToken = default);
    Task<int> RegistrarDepositoAsync(string token, string cuenta, decimal importe, CancellationToken cancellationToken = default);
    Task<int> TransferirAsync(string token, string origen, string destino, decimal importe, Guid claveOperacion, CancellationToken cancellationToken = default);
    Task<int> CerrarSesionAsync(string token, CancellationToken cancellationToken = default);
    Task<TasaCambio> ConvertirMonedaAsync(string token, string origen, string destino, decimal monto, CancellationToken cancellationToken = default);
    Task<IReadOnlyList<Agencia>> ListarAgenciasAsync(string token, CancellationToken cancellationToken = default);
    Task<IReadOnlyList<Establecimiento>> ListarEstablecimientosAsync(string token, CancellationToken cancellationToken = default);
    Task<string> GenerarQrBase64Async(string token, string tokenQr, CancellationToken cancellationToken = default);
    Task<PagoQr> PagarConQrAsync(string token, string cuentaOrigen, string tokenQr, decimal importe, string claveIdempotencia, CancellationToken cancellationToken = default);
    Task<IReadOnlyList<PagoQr>> ListarPagosQrAsync(string token, CancellationToken cancellationToken = default);
    Task<int> AnularPagoQrAsync(string token, string referencia, CancellationToken cancellationToken = default);
}
