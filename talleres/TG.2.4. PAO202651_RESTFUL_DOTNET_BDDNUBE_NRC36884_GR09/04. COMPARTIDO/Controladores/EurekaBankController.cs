using EurekaBank.Cliente.Modelos;
using EurekaBank.Cliente.Servicios;

namespace EurekaBank.Cliente.Controladores;

public sealed class EurekaBankController(IEurekaBankService servicio)
{
    private TransferenciaPendiente? _transferenciaPendiente;
    public string? UsuarioActivo { get; private set; }
    public string? Token { get; private set; }
    public IReadOnlyList<CuentaDto> Cuentas { get; private set; } = [];
    public PerfilDto? Perfil { get; private set; }
    /// <summary>El rol viene del servidor (Credenciales); el cliente solo lo usa para mostrar u ocultar opciones.</summary>
    public bool EsAdmin => Perfil?.EsAdmin == true;
    public bool SesionActiva => UsuarioActivo is not null && Token is not null;

    public async Task<bool> IniciarSesionAsync(
        string usuario,
        string contrasena,
        CancellationToken cancellationToken = default)
    {
        var respuesta = await servicio.IniciarSesionAsync(usuario, contrasena, cancellationToken);
        if (!respuesta.Autenticado || string.IsNullOrWhiteSpace(respuesta.Token))
        {
            return false;
        }

        UsuarioActivo = usuario;
        Token = respuesta.Token;
        Cuentas = await ConSesionAsync(() => servicio.ConsultarCuentasAsync(Token!, cancellationToken));
        try { Perfil = await servicio.ObtenerPerfilAsync(Token!, cancellationToken); }
        catch (HttpRequestException) { Perfil = null; }
        return true;
    }

    public async Task RecargarCuentasAsync(CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        Cuentas = await ConSesionAsync(() => servicio.ConsultarCuentasAsync(Token!, cancellationToken));
    }

    public Task RefrescarCuentasAsync(CancellationToken cancellationToken = default) => RecargarCuentasAsync(cancellationToken);

    public Task<IReadOnlyList<MovimientoDto>> ConsultarMovimientosAsync(
        string cuenta,
        CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.ConsultarMovimientosAsync(cuenta, Token!, cancellationToken));
    }

    public Task<bool> RegistrarRetiroAsync(
        string cuenta,
        decimal importe,
        CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.RegistrarRetiroAsync(cuenta, importe, Token!, cancellationToken));
    }

    public Task<bool> RegistrarDepositoAsync(
        string cuenta,
        decimal importe,
        CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.RegistrarDepositoAsync(cuenta, importe, Token!, cancellationToken));
    }

    public Task<bool> TransferirAsync(string origen, string destino, decimal importe,
        CancellationToken cancellationToken = default) =>
        TransferirAsync(origen, destino, importe, Guid.NewGuid(), cancellationToken);

    public Task<bool> TransferirAsync(string origen, string destino, decimal importe, Guid claveOperacion,
        CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        var clave = _transferenciaPendiente is { } pendiente
            && pendiente.Origen == origen && pendiente.Destino == destino && pendiente.Importe == importe
                ? pendiente.Clave
                : claveOperacion;
        _transferenciaPendiente = new TransferenciaPendiente(origen, destino, importe, clave);
        return TransferirPendienteAsync(clave, origen, destino, importe, cancellationToken);
    }

    private async Task<bool> TransferirPendienteAsync(Guid clave, string origen, string destino, decimal importe,
        CancellationToken cancellationToken)
    {
        var resultado = await ConSesionAsync(() => servicio.TransferirAsync(origen, destino, importe, clave, Token!, cancellationToken));
        _transferenciaPendiente = null;
        return resultado;
    }

    public void CerrarSesion() => _ = CerrarSesionAsync();

    public async Task CerrarSesionAsync(CancellationToken cancellationToken = default)
    {
        var token = Token;
        Token = null;
        UsuarioActivo = null;
        Cuentas = [];
        Perfil = null;
        await servicio.CerrarSesionAsync(token, cancellationToken);
    }

    private void ExigirSesion()
    {
        if (!SesionActiva)
        {
            throw new InvalidOperationException("Inicie sesión antes de operar.");
        }
    }

    public Task<TasaCambioDto> ConvertirMonedaAsync(string origen, string destino, decimal monto, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.ConvertirMonedaAsync(origen, destino, monto, Token!, cancellationToken));
    }

    public Task<IReadOnlyList<AgenciaDto>> ListarAgenciasAsync(CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.ListarAgenciasAsync(Token!, cancellationToken));
    }

    public Task<IReadOnlyList<EstablecimientoDto>> ListarEstablecimientosAsync(CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.ListarEstablecimientosAsync(Token!, cancellationToken));
    }

    public Task<string> GenerarQrBase64Async(string tokenQr, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.GenerarQrBase64Async(tokenQr, Token!, cancellationToken));
    }

    public Task<PagoQrDto> PagarConQrAsync(string cuentaOrigen, string tokenQr, decimal importe, string? claveIdempotencia = null, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        var idemp = string.IsNullOrWhiteSpace(claveIdempotencia) ? Guid.NewGuid().ToString() : claveIdempotencia.Trim();
        return ConSesionAsync(() => servicio.PagarConQrAsync(cuentaOrigen, tokenQr, importe, idemp, Token!, cancellationToken));
    }

    public Task<IReadOnlyList<PagoQrDto>> ListarPagosQrAsync(CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.ListarPagosQrAsync(Token!, cancellationToken));
    }

    public Task<bool> AnularPagoQrAsync(string referencia, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.AnularPagoQrAsync(referencia, Token!, cancellationToken));
    }

    public async Task<PerfilDto> ObtenerPerfilAsync(CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return Perfil = await ConSesionAsync(() => servicio.ObtenerPerfilAsync(Token!, cancellationToken));
    }

    public Task<EstablecimientoDto> RegistrarEstablecimientoAsync(RegistrarEstablecimientoRequest request, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.RegistrarEstablecimientoAsync(request, Token!, cancellationToken));
    }

    public Task<IReadOnlyList<CodigoQrDto>> ListarCodigosQrAsync(CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.ListarCodigosQrAsync(Token!, cancellationToken));
    }

    public Task<CodigoQrDto> EmitirCodigoQrAsync(int idEstablecimiento, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.EmitirCodigoQrAsync(idEstablecimiento, Token!, cancellationToken));
    }

    public Task<LecturaQrDto> LeerQrAsync(byte[] imagen, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.LeerQrAsync(imagen, Token!, cancellationToken));
    }

    public Task<ComprobanteQrDto> ObtenerComprobanteQrAsync(string referencia, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.ObtenerComprobanteQrAsync(referencia, Token!, cancellationToken));
    }

    public Task<IReadOnlyList<ClienteResumenDto>> ListarClientesAsync(string? filtro, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.ListarClientesAsync(filtro, Token!, cancellationToken));
    }

    public Task<ClienteDetalleDto> ObtenerClienteAsync(string codigo, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.ObtenerClienteAsync(codigo, Token!, cancellationToken));
    }

    public Task<ClienteRegistradoDto> RegistrarClienteAsync(RegistrarClienteRequest request, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.RegistrarClienteAsync(request, Token!, cancellationToken));
    }

    public Task<SolicitudPagoDto> CrearSolicitudPagoAsync(int idEstablecimiento, decimal importe, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.CrearSolicitudPagoAsync(idEstablecimiento, importe, Token!, cancellationToken));
    }

    public Task<SolicitudPagoDto> ResolverSolicitudPagoAsync(string tokenSolicitud, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => servicio.ResolverSolicitudPagoAsync(tokenSolicitud, Token!, cancellationToken));
    }

    private async Task<T> ConSesionAsync<T>(Func<Task<T>> operacion)
    {
        try { return await operacion(); }
        catch (HttpRequestException error) when (error.StatusCode == System.Net.HttpStatusCode.Unauthorized)
        {
            Token = null;
            UsuarioActivo = null;
            Cuentas = [];
            Perfil = null;
            _transferenciaPendiente = null;
            throw new UnauthorizedAccessException("La sesión caducó. Inicie sesión nuevamente.", error);
        }
    }

    private sealed record TransferenciaPendiente(string Origen, string Destino, decimal Importe, Guid Clave);
}
