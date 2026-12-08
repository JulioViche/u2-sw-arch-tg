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
    public const string AccionPagarConQr = PrefijoAccion + "pagarConQr";
    public const string AccionListarPagosQr = PrefijoAccion + "listarPagosQr";
    public const string AccionAnularPagoQr = PrefijoAccion + "anularPagoQr";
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
}
