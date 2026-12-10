using EurekaBank.Cliente.Modelos;

namespace EurekaBank.Cliente.Servicios;

public sealed class EurekaBankService(IEurekaBankApiClient apiClient) : IEurekaBankService
{
    public Task<LoginResponse> IniciarSesionAsync(
        string usuario,
        string contrasena,
        CancellationToken cancellationToken = default) =>
        apiClient.LoginAsync(new LoginRequest(usuario, contrasena), cancellationToken);

    public Task<IReadOnlyList<CuentaDto>> ConsultarCuentasAsync(string token, CancellationToken cancellationToken = default) =>
        apiClient.ConsultarCuentasAsync(token, cancellationToken);

    public Task<IReadOnlyList<MovimientoDto>> ConsultarMovimientosAsync(
        string cuenta,
        string? token = null,
        CancellationToken cancellationToken = default) =>
        apiClient.ConsultarMovimientosAsync(cuenta, token ?? string.Empty, cancellationToken);

    public async Task<bool> RegistrarRetiroAsync(
        string cuenta,
        decimal importe,
        string? token = null,
        CancellationToken cancellationToken = default) =>
        (await apiClient.RetirarAsync(new RetiroRequest(cuenta, importe), token ?? string.Empty, cancellationToken)).Registrado;

    public async Task<bool> RegistrarDepositoAsync(
        string cuenta,
        decimal importe,
        string? token = null,
        CancellationToken cancellationToken = default) =>
        (await apiClient.DepositarAsync(new DepositoRequest(cuenta, importe), token ?? string.Empty, cancellationToken)).Registrado;

    public async Task<bool> TransferirAsync(
        string cuentaOrigen, string cuentaDestino, decimal importe, Guid claveOperacion, string token,
        CancellationToken cancellationToken = default) =>
        (await apiClient.TransferirAsync(
            new TransferenciaRequest(cuentaOrigen, cuentaDestino, importe, claveOperacion), token, cancellationToken)).Registrada;

    public Task CerrarSesionAsync(string? token, CancellationToken cancellationToken = default) =>
        apiClient.CerrarSesionAsync(token, cancellationToken);

    public Task<TasaCambioDto> ConvertirMonedaAsync(string origen, string destino, decimal monto, string token, CancellationToken cancellationToken = default) =>
        apiClient.ConvertirMonedaAsync(origen, destino, monto, token, cancellationToken);

    public Task<IReadOnlyList<AgenciaDto>> ListarAgenciasAsync(string token, CancellationToken cancellationToken = default) =>
        apiClient.ListarAgenciasAsync(token, cancellationToken);

    public Task<IReadOnlyList<EstablecimientoDto>> ListarEstablecimientosAsync(string token, CancellationToken cancellationToken = default) =>
        apiClient.ListarEstablecimientosAsync(token, cancellationToken);

    public Task<string> GenerarQrBase64Async(string tokenQr, string token, CancellationToken cancellationToken = default) =>
        apiClient.GenerarQrBase64Async(tokenQr, token, cancellationToken);

    public Task<PagoQrDto> PagarConQrAsync(string cuentaOrigen, string tokenQr, decimal importe, string? claveIdempotencia, string token, CancellationToken cancellationToken = default) =>
        apiClient.PagarConQrAsync(cuentaOrigen, tokenQr, importe, claveIdempotencia, token, cancellationToken);

    public Task<IReadOnlyList<PagoQrDto>> ListarPagosQrAsync(string token, CancellationToken cancellationToken = default) =>
        apiClient.ListarPagosQrAsync(token, cancellationToken);

    public Task<bool> AnularPagoQrAsync(string referencia, string token, CancellationToken cancellationToken = default) =>
        apiClient.AnularPagoQrAsync(referencia, token, cancellationToken);

    public Task<PerfilDto> ObtenerPerfilAsync(string token, CancellationToken cancellationToken = default) =>
        apiClient.ObtenerPerfilAsync(token, cancellationToken);

    public Task<EstablecimientoDto> RegistrarEstablecimientoAsync(RegistrarEstablecimientoRequest request, string token, CancellationToken cancellationToken = default) =>
        apiClient.RegistrarEstablecimientoAsync(request, token, cancellationToken);

    public Task<IReadOnlyList<CodigoQrDto>> ListarCodigosQrAsync(string token, CancellationToken cancellationToken = default) =>
        apiClient.ListarCodigosQrAsync(token, cancellationToken);

    public Task<CodigoQrDto> EmitirCodigoQrAsync(int idEstablecimiento, string token, CancellationToken cancellationToken = default) =>
        apiClient.EmitirCodigoQrAsync(idEstablecimiento, token, cancellationToken);

    public Task<IReadOnlyList<ClienteResumenDto>> ListarClientesAsync(string? filtro, string token, CancellationToken cancellationToken = default) =>
        apiClient.ListarClientesAsync(filtro, token, cancellationToken);

    public Task<ClienteDetalleDto> ObtenerClienteAsync(string codigo, string token, CancellationToken cancellationToken = default) =>
        apiClient.ObtenerClienteAsync(codigo, token, cancellationToken);

    public Task<ClienteRegistradoDto> RegistrarClienteAsync(RegistrarClienteRequest solicitud, string token, CancellationToken cancellationToken = default) =>
        apiClient.RegistrarClienteAsync(solicitud, token, cancellationToken);

    public Task<SolicitudPagoDto> CrearSolicitudPagoAsync(int idEstablecimiento, decimal importe, string token, CancellationToken cancellationToken = default) =>
        apiClient.CrearSolicitudPagoAsync(idEstablecimiento, importe, token, cancellationToken);

    public Task<SolicitudPagoDto> ResolverSolicitudPagoAsync(string tokenSolicitud, string token, CancellationToken cancellationToken = default) =>
        apiClient.ResolverSolicitudPagoAsync(tokenSolicitud, token, cancellationToken);

    public Task<LecturaQrDto> LeerQrAsync(byte[] imagen, string token, CancellationToken cancellationToken = default) =>
        apiClient.LeerQrAsync(imagen, token, cancellationToken);

    public Task<ComprobanteQrDto> ObtenerComprobanteQrAsync(string referencia, string token, CancellationToken cancellationToken = default) =>
        apiClient.ObtenerComprobanteQrAsync(referencia, token, cancellationToken);
}
