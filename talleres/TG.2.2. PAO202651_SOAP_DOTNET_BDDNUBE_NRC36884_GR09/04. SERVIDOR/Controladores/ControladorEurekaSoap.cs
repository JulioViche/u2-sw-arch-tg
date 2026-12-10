using CoreWCF;
using ec.edu.monster.Servicios;

namespace ec.edu.monster.Controladores;

[ServiceBehavior(Name = ContratoEureka.NombreServicio, Namespace = ContratoEureka.EspacioNombres, InstanceContextMode = InstanceContextMode.PerCall)]
public sealed class ControladorEurekaSoap(EurekaBankService servicio, AdministracionService admin, ILogger<ControladorEurekaSoap> logger) : IContratoEureka
{
    private readonly EurekaBankService _servicio = servicio;
    private readonly AdministracionService _admin = admin;
    private readonly ILogger<ControladorEurekaSoap> _logger = logger;

    public async Task<int> LoginAsync(string usuario, string contrasena)
    {
        try { return await _servicio.IniciarSesionAsync(usuario, contrasena) ? 1 : -1; }
        catch (Exception excepcion) { _logger.LogError(excepcion, "Falló la operación login."); return -1; }
    }

    public async Task<string?> CrearSesionAsync(string usuario, string contrasena)
    {
        try { return await _servicio.CrearSesionAsync(usuario, contrasena); }
        catch (Exception excepcion) { _logger.LogError(excepcion, "Falló la operación crearSesion."); return null; }
    }

    public async Task<List<ec.edu.monster.Modelos.Cuenta>> TraerCuentasAsync(string token)
    {
        try { return await _servicio.TraerCuentasAsync(token); }
        catch (UnauthorizedAccessException) { throw new FaultException("Token ausente, inválido o caducado.", new FaultCode("Sender")); }
        catch (Exception excepcion)
        {
            _logger.LogError(excepcion, "Falló la operación traerCuentas.");
            throw new FaultException("No se pudieron consultar las cuentas.", new FaultCode("Server"));
        }
    }

    public async Task<List<ec.edu.monster.Modelos.Movimiento>> TraerMovimientosAsync(string token, string cuenta)
    {
        try { return await _servicio.TraerMovimientosAsync(token, cuenta); }
        catch (UnauthorizedAccessException) { throw new FaultException("Token ausente, inválido o caducado.", new FaultCode("Sender")); }
        catch (Exception excepcion)
        {
            _logger.LogError(excepcion, "Falló la operación traerMovimientos.");
            throw new FaultException("No se pudieron consultar los movimientos.", new FaultCode("Server"));
        }
    }

    public async Task<int> RegistrarDepositoAsync(string token, string cuenta, decimal importe)
    {
        try { return await _servicio.RegistrarDepositoAsync(token, cuenta, importe) ? 1 : -1; }
        catch (UnauthorizedAccessException) { throw new FaultException("Token ausente, inválido o caducado.", new FaultCode("Sender")); }
        catch (Exception excepcion) { _logger.LogError(excepcion, "Falló la operación regDeposito."); return -1; }
    }

    
    public async Task<int> RegistrarRetiroAsync(string token, string cuenta, decimal importe)
    {
        try { return await _servicio.RegistrarRetiroAsync(token, cuenta, importe) ? 1 : -1; }
        catch (UnauthorizedAccessException) { throw new FaultException("Token ausente, inválido o caducado.", new FaultCode("Sender")); }
        catch (Exception excepcion) { _logger.LogError(excepcion, "Falló la operación regRetiro."); return -1; }
    }

    public async Task<int> TransferirAsync(string token, string cuentaOrigen, string cuentaDestino,
        decimal importe, string claveOperacion)
    {
        try { return await _servicio.TransferirAsync(token, cuentaOrigen, cuentaDestino, importe, claveOperacion) ? 1 : -1; }
        catch (UnauthorizedAccessException) { throw new FaultException("Token ausente, inválido o caducado.", new FaultCode("Sender")); }
        catch (Exception excepcion) { _logger.LogError(excepcion, "Falló la operación transferir."); return -1; }
    }

    public Task<int> CerrarSesionAsync(string token)
    {
        _servicio.CerrarSesion(token);
        return Task.FromResult(1);
    }

    public async Task<ec.edu.monster.Modelos.TasaCambio> ConvertirMonedaAsync(string token, string origen, string destino, decimal monto)
    {
        try { return await _servicio.ConvertirMonedaAsync(token, origen, destino, monto); }
        catch (UnauthorizedAccessException) { throw new FaultException("Token ausente, inválido o caducado.", new FaultCode("Sender")); }
        catch (Exception ex) { throw new FaultException(ex.Message, new FaultCode("Server")); }
    }

    public async Task<List<ec.edu.monster.Modelos.Agencia>> ListarAgenciasAsync(string token)
    {
        try { return await _servicio.ListarAgenciasAsync(token); }
        catch (UnauthorizedAccessException) { throw new FaultException("Token ausente, inválido o caducado.", new FaultCode("Sender")); }
        catch (Exception ex) { throw new FaultException(ex.Message, new FaultCode("Server")); }
    }

    public async Task<List<ec.edu.monster.Modelos.Establecimiento>> ListarEstablecimientosAsync(string token)
    {
        try { return await _servicio.ListarEstablecimientosAsync(token); }
        catch (UnauthorizedAccessException) { throw new FaultException("Token ausente, inválido o caducado.", new FaultCode("Sender")); }
        catch (Exception ex) { throw new FaultException(ex.Message, new FaultCode("Server")); }
    }

    public Task<string> GenerarQrBase64Async(string token, string tokenQr)
    {
        try { return Task.FromResult(_servicio.GenerarQrBase64(token, tokenQr)); }
        catch (UnauthorizedAccessException) { throw new FaultException("Token ausente, inválido o caducado.", new FaultCode("Sender")); }
        catch (Exception ex) { throw new FaultException(ex.Message, new FaultCode("Server")); }
    }

    public Task<string> LeerQrAsync(string? token, string? imagenBase64) =>
        EjecutarAsync(() => Task.FromResult(_servicio.LeerQr(token, imagenBase64)), "leerQr");

    public async Task<ec.edu.monster.Modelos.PagoQr> PagarConQrAsync(string token, string cuentaOrigen, string tokenQr,
        decimal importe, string claveIdempotencia)
    {
        try { return await _servicio.PagarConQrAsync(token, cuentaOrigen, tokenQr, importe, claveIdempotencia); }
        catch (UnauthorizedAccessException) { throw new FaultException("Token ausente, inválido o caducado.", new FaultCode("Sender")); }
        catch (Exception ex) { throw new FaultException(ex.Message, new FaultCode("Server")); }
    }

    public async Task<List<ec.edu.monster.Modelos.PagoQr>> ListarPagosQrAsync(string token)
    {
        try { return await _servicio.ListarPagosQrAsync(token); }
        catch (UnauthorizedAccessException) { throw new FaultException("Token ausente, inválido o caducado.", new FaultCode("Sender")); }
        catch (Exception ex) { throw new FaultException(ex.Message, new FaultCode("Server")); }
    }

    public async Task<int> AnularPagoQrAsync(string token, string referencia)
    {
        try { return await _servicio.AnularPagoQrAsync(token, referencia) ? 1 : -1; }
        catch (UnauthorizedAccessException) { throw new FaultException("Token ausente, inválido o caducado.", new FaultCode("Sender")); }
        catch (Exception ex) { _logger.LogError(ex, "Error al anular pago QR."); return -1; }
    }

    public Task<ec.edu.monster.Modelos.Perfil> ObtenerPerfilAsync(string? token) =>
        EjecutarAsync(() => _admin.ObtenerPerfilAsync(token), "obtenerPerfil");

    public Task<ec.edu.monster.Modelos.ComprobanteQr> ObtenerComprobanteQrAsync(string? token, string? referencia) =>
        EjecutarAsync(() => _admin.ObtenerComprobanteQrAsync(token, referencia), "obtenerComprobanteQr");

    public Task<ec.edu.monster.Modelos.Establecimiento> RegistrarEstablecimientoAsync(string? token, string? nombre, string? ruc, string? direccion, string? telefono, string? correo, string? cuentaReceptora) =>
        EjecutarAsync(() => _admin.RegistrarEstablecimientoAsync(token, nombre, ruc, direccion, telefono, correo, cuentaReceptora), "registrarEstablecimiento");

    public Task<ec.edu.monster.Modelos.CodigoQrEmitido> EmitirCodigoQrAsync(string? token, int idEstablecimiento) =>
        EjecutarAsync(() => _admin.EmitirCodigoQrAsync(token, idEstablecimiento), "emitirCodigoQr");

    public Task<List<ec.edu.monster.Modelos.CodigoQrEmitido>> ListarCodigosQrAsync(string? token) =>
        EjecutarAsync(() => _admin.ListarCodigosQrAsync(token), "listarCodigosQr");

    public Task<List<ec.edu.monster.Modelos.ClienteResumen>> ListarClientesAsync(string? token, string? filtro) =>
        EjecutarAsync(() => _admin.ListarClientesAsync(token, filtro), "listarClientes");

    public Task<ec.edu.monster.Modelos.ClienteDetalle> ObtenerClienteAsync(string? token, string? codigo) =>
        EjecutarAsync(() => _admin.ObtenerClienteAsync(token, codigo), "obtenerCliente");

    public Task<ec.edu.monster.Modelos.ClienteRegistrado> RegistrarClienteAsync(string? token, string? paterno, string? materno, string? nombre, string? dni, string? ciudad, string? direccion, string? telefono, string? correo, string? usuario, string? contrasena, string? moneda) =>
        EjecutarAsync(() => _admin.RegistrarClienteAsync(token, paterno, materno, nombre, dni, ciudad, direccion, telefono, correo, usuario, contrasena, moneda), "registrarCliente");

    public Task<ec.edu.monster.Modelos.SolicitudPago> CrearSolicitudPagoAsync(string? token, int idEstablecimiento, decimal importe) =>
        EjecutarAsync(() => _admin.CrearSolicitudPagoAsync(token, idEstablecimiento, importe), "crearSolicitudPago");

    public Task<ec.edu.monster.Modelos.SolicitudPago> ResolverSolicitudPagoAsync(string? token, string? tokenSolicitud) =>
        EjecutarAsync(() => _admin.ResolverSolicitudPagoAsync(token, tokenSolicitud), "resolverSolicitudPago");

    /// <summary>Sin sesión o sin rol → fallo "Sender"; validación → fallo con el motivo; otro error → fallo genérico "Server".</summary>
    private async Task<T> EjecutarAsync<T>(Func<Task<T>> operacion, string nombre)
    {
        try { return await operacion(); }
        catch (UnauthorizedAccessException) { throw new FaultException("Token ausente, inválido o caducado.", new FaultCode("Sender")); }
        catch (Exception ex) when (ex is SinPermisoException or ArgumentException or InvalidOperationException)
        {
            throw new FaultException(ex.Message, new FaultCode("Sender"));
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Falló la operación {Operacion}.", nombre);
            throw new FaultException("No se pudo completar la operación.", new FaultCode("Server"));
        }
    }
}
