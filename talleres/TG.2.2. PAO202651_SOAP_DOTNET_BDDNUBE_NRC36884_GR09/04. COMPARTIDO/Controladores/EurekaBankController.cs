using ec.edu.monster.Modelos;
using ec.edu.monster.Servicios;

namespace ec.edu.monster.Controladores;

public sealed class EurekaBankController(IEurekaSoapClient servicio)
{
    private readonly IEurekaSoapClient _servicio = servicio;
    private string? _cuenta;
    private string? _token;
    private TransferenciaPendiente? _transferenciaPendiente;

    public bool SesionActiva { get; private set; }
    public IReadOnlyList<Movimiento> Movimientos { get; private set; } = Array.Empty<Movimiento>();
    public IReadOnlyList<Cuenta> Cuentas { get; private set; } = Array.Empty<Cuenta>();
    public decimal Saldo => Movimientos.Sum(movimiento =>
        movimiento.Accion.Equals("SALIDA", StringComparison.OrdinalIgnoreCase) ? -movimiento.Importe : movimiento.Importe);

    public async Task<bool> IniciarSesionAsync(string usuario, string contrasena, CancellationToken cancellationToken = default)
    {
        if (string.IsNullOrWhiteSpace(usuario) || string.IsNullOrEmpty(contrasena))
            return false;
        _token = await _servicio.CrearSesionAsync(usuario.Trim(), contrasena, cancellationToken);
        if (string.IsNullOrWhiteSpace(_token)) return false;
        Cuentas = await _servicio.TraerCuentasAsync(_token, cancellationToken);
        SesionActiva = true;
        return true;
    }

    public async Task RecargarCuentasAsync(CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        Cuentas = await ConSesionAsync(() => _servicio.TraerCuentasAsync(_token!, cancellationToken));
    }

    public Task RefrescarCuentasAsync(CancellationToken cancellationToken = default) => RecargarCuentasAsync(cancellationToken);

    public async Task ConsultarMovimientosAsync(string cuenta, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        var cuentaValidada = cuenta?.Trim() ?? "";
        if (cuentaValidada.Length is < 1 or > 8)
            throw new ArgumentException("Ingrese una cuenta válida.", nameof(cuenta));
        _cuenta = cuentaValidada;
        Movimientos = await ConSesionAsync(() => _servicio.TraerMovimientosAsync(_token!, _cuenta, cancellationToken));
    }

    public async Task<IReadOnlyList<Movimiento>> TraerMovimientosAsync(string cuenta, CancellationToken cancellationToken = default)
    {
        await ConsultarMovimientosAsync(cuenta, cancellationToken);
        return Movimientos;
    }

    public async Task<bool> RegistrarDepositoAsync(decimal importe, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        if (_cuenta is null)
            throw new InvalidOperationException("Consulte una cuenta antes de registrar un depósito.");
        if (importe <= 0 || decimal.Round(importe, 2) != importe)
            return false;
        return await ConSesionAsync(async () => await _servicio.RegistrarDepositoAsync(_token!, _cuenta, importe, cancellationToken) == 1);
    }

    public async Task<bool> RegistrarDepositoAsync(string cuenta, decimal importe, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        var cta = cuenta?.Trim() ?? _cuenta;
        if (cta is null)
            throw new InvalidOperationException("Consulte o seleccione una cuenta antes de registrar un depósito.");
        if (importe <= 0 || decimal.Round(importe, 2) != importe)
            return false;
        _cuenta = cta;
        return await ConSesionAsync(async () => await _servicio.RegistrarDepositoAsync(_token!, cta, importe, cancellationToken) == 1);
    }

    public async Task<bool> RegistrarRetiroAsync(decimal importe, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        if (_cuenta is null)
            throw new InvalidOperationException("Consulte una cuenta antes de registrar un retiro.");
        if (importe <= 0 || decimal.Round(importe, 2) != importe)
            return false;
        return await ConSesionAsync(async () => await _servicio.RegistrarRetiroAsync(_token!, _cuenta, importe, cancellationToken) == 1);
    }

    public async Task<bool> RegistrarRetiroAsync(string cuenta, decimal importe, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        var cta = cuenta?.Trim() ?? _cuenta;
        if (cta is null)
            throw new InvalidOperationException("Consulte o seleccione una cuenta antes de registrar un retiro.");
        if (importe <= 0 || decimal.Round(importe, 2) != importe)
            return false;
        _cuenta = cta;
        return await ConSesionAsync(async () => await _servicio.RegistrarRetiroAsync(_token!, cta, importe, cancellationToken) == 1);
    }

    public async Task<bool> TransferirAsync(string origen, string destino, decimal importe,
        CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        if (_token is null || origen.Length != 8 || destino.Length != 8 || origen == destino
            || importe <= 0 || importe > 9_999_999_999.99m || decimal.Round(importe, 2) != importe)
            return false;
        if (_transferenciaPendiente is not { } pendiente || !pendiente.Coincide(origen, destino, importe))
            _transferenciaPendiente = new TransferenciaPendiente(origen, destino, importe, Guid.NewGuid());
        var actual = _transferenciaPendiente!;
        var resultado = await ConSesionAsync(async () => await _servicio.TransferirAsync(_token!, origen, destino, importe, actual.Clave, cancellationToken) == 1);
        _transferenciaPendiente = null;
        return resultado;
    }

    public void CerrarSesion() => _ = CerrarSesionAsync();

    public async Task CerrarSesionAsync(CancellationToken cancellationToken = default)
    {
        var token = _token;
        _token = null;
        SesionActiva = false;
        _cuenta = null;
        Movimientos = Array.Empty<Movimiento>();
        Cuentas = Array.Empty<Cuenta>();
        if (token is not null) await _servicio.CerrarSesionAsync(token, cancellationToken);
    }

    private void ExigirSesion()
    {
        if (!SesionActiva)
            throw new InvalidOperationException("Inicie sesión primero.");
    }

    public Task<TasaCambio> ConvertirMonedaAsync(string origen, string destino, decimal monto, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => _servicio.ConvertirMonedaAsync(_token!, origen, destino, monto, cancellationToken));
    }

    public Task<IReadOnlyList<Agencia>> ListarAgenciasAsync(CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => _servicio.ListarAgenciasAsync(_token!, cancellationToken));
    }

    public Task<IReadOnlyList<Establecimiento>> ListarEstablecimientosAsync(CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => _servicio.ListarEstablecimientosAsync(_token!, cancellationToken));
    }

    public Task<string> GenerarQrBase64Async(string tokenQr, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => _servicio.GenerarQrBase64Async(_token!, tokenQr, cancellationToken));
    }

    /// <summary>Envía la foto al servidor, que decodifica el QR y devuelve el token del comercio.</summary>
    public Task<string> LeerQrAsync(byte[] imagen, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => _servicio.LeerQrAsync(_token!, Convert.ToBase64String(imagen), cancellationToken));
    }

    public Task<PagoQr> PagarConQrAsync(string cuentaOrigen, string tokenQr, decimal importe, string? claveIdempotencia = null, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        var idemp = string.IsNullOrWhiteSpace(claveIdempotencia) ? Guid.NewGuid().ToString() : claveIdempotencia.Trim();
        return ConSesionAsync(() => _servicio.PagarConQrAsync(_token!, cuentaOrigen, tokenQr, importe, idemp, cancellationToken));
    }

    public Task<IReadOnlyList<PagoQr>> ListarPagosQrAsync(CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => _servicio.ListarPagosQrAsync(_token!, cancellationToken));
    }

    public Task<bool> AnularPagoQrAsync(string referencia, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(async () => await _servicio.AnularPagoQrAsync(_token!, referencia, cancellationToken) == 1);
    }

    public Task<Perfil> ObtenerPerfilAsync(CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => _servicio.ObtenerPerfilAsync(_token!, cancellationToken));
    }

    public Task<ComprobanteQr> ObtenerComprobanteQrAsync(string referencia, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => _servicio.ObtenerComprobanteQrAsync(_token!, referencia, cancellationToken));
    }

    public Task<Establecimiento> RegistrarEstablecimientoAsync(string nombre, string ruc, string direccion, string? telefono, string? correo, string cuentaReceptora, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => _servicio.RegistrarEstablecimientoAsync(_token!, nombre, ruc, direccion, telefono, correo, cuentaReceptora, cancellationToken));
    }

    public Task<CodigoQrEmitido> EmitirCodigoQrAsync(int idEstablecimiento, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => _servicio.EmitirCodigoQrAsync(_token!, idEstablecimiento, cancellationToken));
    }

    public Task<IReadOnlyList<CodigoQrEmitido>> ListarCodigosQrAsync(CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => _servicio.ListarCodigosQrAsync(_token!, cancellationToken));
    }

    public Task<IReadOnlyList<ClienteResumen>> ListarClientesAsync(string? filtro, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => _servicio.ListarClientesAsync(_token!, filtro, cancellationToken));
    }

    public Task<ClienteDetalle> ObtenerClienteAsync(string codigo, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => _servicio.ObtenerClienteAsync(_token!, codigo, cancellationToken));
    }

    public Task<ClienteRegistrado> RegistrarClienteAsync(NuevoCliente cliente, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => _servicio.RegistrarClienteAsync(_token!, cliente, cancellationToken));
    }

    public Task<SolicitudPago> CrearSolicitudPagoAsync(int idEstablecimiento, decimal importe, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => _servicio.CrearSolicitudPagoAsync(_token!, idEstablecimiento, importe, cancellationToken));
    }

    public Task<SolicitudPago> ResolverSolicitudPagoAsync(string tokenSolicitud, CancellationToken cancellationToken = default)
    {
        ExigirSesion();
        return ConSesionAsync(() => _servicio.ResolverSolicitudPagoAsync(_token!, tokenSolicitud, cancellationToken));
    }

    private async Task<T> ConSesionAsync<T>(Func<Task<T>> operacion)
    {
        try { return await operacion(); }
        catch (InvalidOperationException error) when (error.Message.Contains("Token ausente, inválido o caducado", StringComparison.OrdinalIgnoreCase))
        {
            _token = null;
            SesionActiva = false;
            _cuenta = null;
            Movimientos = Array.Empty<Movimiento>();
            Cuentas = Array.Empty<Cuenta>();
            _transferenciaPendiente = null;
            throw new UnauthorizedAccessException("La sesión caducó. Inicie sesión nuevamente.", error);
        }
    }

    private sealed record TransferenciaPendiente(string Origen, string Destino, decimal Importe, Guid Clave)
    {
        public bool Coincide(string origen, string destino, decimal importe) =>
            Origen == origen && Destino == destino && Importe == importe;
    }
}
