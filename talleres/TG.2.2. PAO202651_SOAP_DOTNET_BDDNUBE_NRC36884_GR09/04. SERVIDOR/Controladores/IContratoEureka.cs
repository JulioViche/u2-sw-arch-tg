using CoreWCF;
using ec.edu.monster.Modelos;

namespace ec.edu.monster.Controladores;

public static class ContratoEureka
{
    public const string EspacioNombres = "http://ws.monster.edu.ec/";
    public const string NombreServicio = "WSEureka";
    public const string NombrePuerto = "WSEurekaPort";
    public const string PrefijoAccion = EspacioNombres + NombreServicio + "/";
    public const string AccionLogin = PrefijoAccion + "login";
    public const string AccionCrearSesion = PrefijoAccion + "crearSesion";
    public const string AccionTraerCuentas = PrefijoAccion + "traerCuentas";
    public const string AccionTraerMovimientos = PrefijoAccion + "traerMovimientos";
    public const string AccionRegistrarDeposito = PrefijoAccion + "regDeposito";
    public const string AccionRegistrarRetiro = PrefijoAccion + "regRetiro";
    public const string AccionTransferir = PrefijoAccion + "transferir";
    public const string AccionCerrarSesion = PrefijoAccion + "cerrarSesion";
    public const string AccionConvertirMoneda = PrefijoAccion + "convertirMoneda";
    public const string AccionListarAgencias = PrefijoAccion + "listarAgencias";
    public const string AccionListarEstablecimientos = PrefijoAccion + "listarEstablecimientos";
    public const string AccionGenerarQrBase64 = PrefijoAccion + "generarQrBase64";
    public const string AccionLeerQr = PrefijoAccion + "leerQr";
    public const string AccionPagarConQr = PrefijoAccion + "pagarConQr";
    public const string AccionListarPagosQr = PrefijoAccion + "listarPagosQr";
    public const string AccionAnularPagoQr = PrefijoAccion + "anularPagoQr";
    public const string AccionObtenerPerfil = PrefijoAccion + "obtenerPerfil";
    public const string AccionObtenerComprobanteQr = PrefijoAccion + "obtenerComprobanteQr";
    public const string AccionRegistrarEstablecimiento = PrefijoAccion + "registrarEstablecimiento";
    public const string AccionEmitirCodigoQr = PrefijoAccion + "emitirCodigoQr";
    public const string AccionListarCodigosQr = PrefijoAccion + "listarCodigosQr";
    public const string AccionListarClientes = PrefijoAccion + "listarClientes";
    public const string AccionObtenerCliente = PrefijoAccion + "obtenerCliente";
    public const string AccionRegistrarCliente = PrefijoAccion + "registrarCliente";
    public const string AccionCrearSolicitudPago = PrefijoAccion + "crearSolicitudPago";
    public const string AccionResolverSolicitudPago = PrefijoAccion + "resolverSolicitudPago";
}

[ServiceContract(Name = ContratoEureka.NombreServicio, Namespace = ContratoEureka.EspacioNombres)]
public interface IContratoEureka
{
    [OperationContract(Name = "login", Action = ContratoEureka.AccionLogin)]
    [return: MessageParameter(Name = "login")]
    Task<int> LoginAsync(
        [MessageParameter(Name = "usuario")] string usuario,
        [MessageParameter(Name = "contrasena")] string contrasena);

    [OperationContract(Name = "crearSesion", Action = ContratoEureka.AccionCrearSesion)]
    [return: MessageParameter(Name = "token")]
    Task<string?> CrearSesionAsync(
        [MessageParameter(Name = "usuario")] string usuario,
        [MessageParameter(Name = "contrasena")] string contrasena);

    [OperationContract(Name = "traerCuentas", Action = ContratoEureka.AccionTraerCuentas)]
    [return: MessageParameter(Name = "cuenta")]
    Task<List<Cuenta>> TraerCuentasAsync([MessageParameter(Name = "token")] string token);

    [OperationContract(Name = "traerMovimientos", Action = ContratoEureka.AccionTraerMovimientos)]
    [return: MessageParameter(Name = "movimiento")]
    Task<List<Movimiento>> TraerMovimientosAsync([MessageParameter(Name = "token")] string token, [MessageParameter(Name = "cuenta")] string cuenta);

    [OperationContract(Name = "regDeposito", Action = ContratoEureka.AccionRegistrarDeposito)]
    [return: MessageParameter(Name = "resultado")]
    Task<int> RegistrarDepositoAsync(
        [MessageParameter(Name = "token")] string token,
        [MessageParameter(Name = "cuenta")] string cuenta,
        [MessageParameter(Name = "importe")] decimal importe);

    
    [OperationContract(Name = "regRetiro", Action = ContratoEureka.AccionRegistrarRetiro)]
    [return: MessageParameter(Name = "resultado")]
    Task<int> RegistrarRetiroAsync(
        [MessageParameter(Name = "token")] string token,
        [MessageParameter(Name = "cuenta")] string cuenta,
        [MessageParameter(Name = "importe")] decimal importe);

    [OperationContract(Name = "transferir", Action = ContratoEureka.AccionTransferir)]
    [return: MessageParameter(Name = "resultado")]
    Task<int> TransferirAsync(
        [MessageParameter(Name = "token")] string token,
        [MessageParameter(Name = "cuentaOrigen")] string cuentaOrigen,
        [MessageParameter(Name = "cuentaDestino")] string cuentaDestino,
        [MessageParameter(Name = "importe")] decimal importe,
        [MessageParameter(Name = "claveOperacion")] string claveOperacion);

    [OperationContract(Name = "cerrarSesion", Action = ContratoEureka.AccionCerrarSesion)]
    [return: MessageParameter(Name = "resultado")]
    Task<int> CerrarSesionAsync([MessageParameter(Name = "token")] string token);

    [OperationContract(Name = "convertirMoneda", Action = ContratoEureka.AccionConvertirMoneda)]
    [return: MessageParameter(Name = "tasaCambio")]
    Task<TasaCambio> ConvertirMonedaAsync(
        [MessageParameter(Name = "token")] string token,
        [MessageParameter(Name = "origen")] string origen,
        [MessageParameter(Name = "destino")] string destino,
        [MessageParameter(Name = "monto")] decimal monto);

    [OperationContract(Name = "listarAgencias", Action = ContratoEureka.AccionListarAgencias)]
    [return: MessageParameter(Name = "agencia")]
    Task<List<Agencia>> ListarAgenciasAsync([MessageParameter(Name = "token")] string token);

    [OperationContract(Name = "listarEstablecimientos", Action = ContratoEureka.AccionListarEstablecimientos)]
    [return: MessageParameter(Name = "establecimiento")]
    Task<List<Establecimiento>> ListarEstablecimientosAsync([MessageParameter(Name = "token")] string token);

    [OperationContract(Name = "generarQrBase64", Action = ContratoEureka.AccionGenerarQrBase64)]
    [return: MessageParameter(Name = "qrBase64")]
    Task<string> GenerarQrBase64Async(
        [MessageParameter(Name = "token")] string token,
        [MessageParameter(Name = "tokenQr")] string tokenQr);

    [OperationContract(Name = "leerQr", Action = ContratoEureka.AccionLeerQr)]
    [return: MessageParameter(Name = "tokenQr")]
    Task<string> LeerQrAsync(
        [MessageParameter(Name = "token")] string? token,
        [MessageParameter(Name = "imagenBase64")] string? imagenBase64);

    [OperationContract(Name = "pagarConQr", Action = ContratoEureka.AccionPagarConQr)]
    [return: MessageParameter(Name = "pagoQr")]
    Task<PagoQr> PagarConQrAsync(
        [MessageParameter(Name = "token")] string token,
        [MessageParameter(Name = "cuentaOrigen")] string cuentaOrigen,
        [MessageParameter(Name = "tokenQr")] string tokenQr,
        [MessageParameter(Name = "importe")] decimal importe,
        [MessageParameter(Name = "claveIdempotencia")] string claveIdempotencia);

    [OperationContract(Name = "listarPagosQr", Action = ContratoEureka.AccionListarPagosQr)]
    [return: MessageParameter(Name = "pagoQr")]
    Task<List<PagoQr>> ListarPagosQrAsync([MessageParameter(Name = "token")] string token);

    [OperationContract(Name = "anularPagoQr", Action = ContratoEureka.AccionAnularPagoQr)]
    [return: MessageParameter(Name = "resultado")]
    Task<int> AnularPagoQrAsync(
        [MessageParameter(Name = "token")] string token,
        [MessageParameter(Name = "referencia")] string referencia);

    [OperationContract(Name = "obtenerPerfil", Action = ContratoEureka.AccionObtenerPerfil)]
    [return: MessageParameter(Name = "perfil")]
    Task<Perfil> ObtenerPerfilAsync(
        [MessageParameter(Name = "token")] string? token);

    [OperationContract(Name = "obtenerComprobanteQr", Action = ContratoEureka.AccionObtenerComprobanteQr)]
    [return: MessageParameter(Name = "comprobanteQr")]
    Task<ComprobanteQr> ObtenerComprobanteQrAsync(
        [MessageParameter(Name = "token")] string? token,
        [MessageParameter(Name = "referencia")] string? referencia);

    [OperationContract(Name = "registrarEstablecimiento", Action = ContratoEureka.AccionRegistrarEstablecimiento)]
    [return: MessageParameter(Name = "establecimiento")]
    Task<Establecimiento> RegistrarEstablecimientoAsync(
        [MessageParameter(Name = "token")] string? token,
        [MessageParameter(Name = "nombre")] string? nombre,
        [MessageParameter(Name = "ruc")] string? ruc,
        [MessageParameter(Name = "direccion")] string? direccion,
        [MessageParameter(Name = "telefono")] string? telefono,
        [MessageParameter(Name = "correo")] string? correo,
        [MessageParameter(Name = "cuentaReceptora")] string? cuentaReceptora);

    [OperationContract(Name = "emitirCodigoQr", Action = ContratoEureka.AccionEmitirCodigoQr)]
    [return: MessageParameter(Name = "codigoQr")]
    Task<CodigoQrEmitido> EmitirCodigoQrAsync(
        [MessageParameter(Name = "token")] string? token,
        [MessageParameter(Name = "idEstablecimiento")] int idEstablecimiento);

    [OperationContract(Name = "listarCodigosQr", Action = ContratoEureka.AccionListarCodigosQr)]
    [return: MessageParameter(Name = "codigoQr")]
    Task<List<CodigoQrEmitido>> ListarCodigosQrAsync(
        [MessageParameter(Name = "token")] string? token);

    [OperationContract(Name = "listarClientes", Action = ContratoEureka.AccionListarClientes)]
    [return: MessageParameter(Name = "cliente")]
    Task<List<ClienteResumen>> ListarClientesAsync(
        [MessageParameter(Name = "token")] string? token,
        [MessageParameter(Name = "filtro")] string? filtro);

    [OperationContract(Name = "obtenerCliente", Action = ContratoEureka.AccionObtenerCliente)]
    [return: MessageParameter(Name = "cliente")]
    Task<ClienteDetalle> ObtenerClienteAsync(
        [MessageParameter(Name = "token")] string? token,
        [MessageParameter(Name = "codigo")] string? codigo);

    [OperationContract(Name = "registrarCliente", Action = ContratoEureka.AccionRegistrarCliente)]
    [return: MessageParameter(Name = "cliente")]
    Task<ClienteRegistrado> RegistrarClienteAsync(
        [MessageParameter(Name = "token")] string? token,
        [MessageParameter(Name = "paterno")] string? paterno,
        [MessageParameter(Name = "materno")] string? materno,
        [MessageParameter(Name = "nombre")] string? nombre,
        [MessageParameter(Name = "dni")] string? dni,
        [MessageParameter(Name = "ciudad")] string? ciudad,
        [MessageParameter(Name = "direccion")] string? direccion,
        [MessageParameter(Name = "telefono")] string? telefono,
        [MessageParameter(Name = "correo")] string? correo,
        [MessageParameter(Name = "usuario")] string? usuario,
        [MessageParameter(Name = "contrasena")] string? contrasena,
        [MessageParameter(Name = "moneda")] string? moneda);

    [OperationContract(Name = "crearSolicitudPago", Action = ContratoEureka.AccionCrearSolicitudPago)]
    [return: MessageParameter(Name = "solicitudPago")]
    Task<SolicitudPago> CrearSolicitudPagoAsync(
        [MessageParameter(Name = "token")] string? token,
        [MessageParameter(Name = "idEstablecimiento")] int idEstablecimiento,
        [MessageParameter(Name = "importe")] decimal importe);

    [OperationContract(Name = "resolverSolicitudPago", Action = ContratoEureka.AccionResolverSolicitudPago)]
    [return: MessageParameter(Name = "solicitudPago")]
    Task<SolicitudPago> ResolverSolicitudPagoAsync(
        [MessageParameter(Name = "token")] string? token,
        [MessageParameter(Name = "tokenSolicitud")] string? tokenSolicitud);
}
