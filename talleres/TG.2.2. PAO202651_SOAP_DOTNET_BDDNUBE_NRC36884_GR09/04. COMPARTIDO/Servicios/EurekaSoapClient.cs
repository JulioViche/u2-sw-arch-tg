using System.Globalization;
using System.Text;
using System.Xml;
using System.Xml.Linq;
using ec.edu.monster.Modelos;

namespace ec.edu.monster.Servicios;

public sealed class EurekaSoapClient : IEurekaSoapClient, IDisposable
{
    private const string EspacioNombres = "http://ws.monster.edu.ec/";
    private const string PrefijoAccion = EspacioNombres + "WSEureka/";
    private readonly HttpClient _http;
    private readonly bool _disposeHttp;
    private readonly Uri _endpoint;

    public EurekaSoapClient() : this(new HttpClient { Timeout = TimeSpan.FromSeconds(30) }, ResolverEndpoint(), disposeHttp: true) { }

    public EurekaSoapClient(HttpClient http) : this(http, ResolverEndpoint(), disposeHttp: false) { }

    // Conexión corta (para descartar candidatos sin servidor) y respuesta larga (el login vía AWS tarda varios segundos).
    public EurekaSoapClient(string endpoint) : this(new HttpClient(new SocketsHttpHandler { ConnectTimeout = TimeSpan.FromSeconds(3) }) { Timeout = TimeSpan.FromSeconds(30) }, new Uri(endpoint), disposeHttp: true) { }

    private EurekaSoapClient(HttpClient http, Uri endpoint, bool disposeHttp)
    {
        _http = http;
        _endpoint = endpoint;
        _disposeHttp = disposeHttp;
    }

    public async Task<int> LoginAsync(string usuario, string contrasena, CancellationToken cancellationToken = default)
    {
        var response = await EnviarAsync("login", writer =>
        {
            EscribirParametro(writer, "usuario", usuario);
            EscribirParametro(writer, "contrasena", contrasena);
        }, cancellationToken);
        return LeerEntero(response, "login", "return");
    }

    public async Task<string?> CrearSesionAsync(string usuario, string contrasena, CancellationToken cancellationToken = default)
    {
        var response = await EnviarAsync("crearSesion", writer =>
        {
            EscribirParametro(writer, "usuario", usuario);
            EscribirParametro(writer, "contrasena", contrasena);
        }, cancellationToken);
        var token = response.Descendants().FirstOrDefault(elemento =>
            elemento.Name.LocalName.Equals("token", StringComparison.OrdinalIgnoreCase))?.Value;
        return string.IsNullOrWhiteSpace(token) ? null : token;
    }

    public async Task<IReadOnlyList<Movimiento>> TraerMovimientosAsync(string token, string cuenta, CancellationToken cancellationToken = default)
    {
        var response = await EnviarAsync("traerMovimientos", writer =>
        {
            EscribirParametro(writer, "token", token);
            EscribirParametro(writer, "cuenta", cuenta);
        }, cancellationToken);
        var movimientos = response.Descendants()
            .Where(elemento => elemento.Name.LocalName.Equals("movimiento", StringComparison.OrdinalIgnoreCase)
                || elemento.Name.LocalName.Equals("Movimiento", StringComparison.OrdinalIgnoreCase))
            .Where(elemento => elemento.Elements().Any(hijo => hijo.Name.LocalName.Equals("cuenta", StringComparison.OrdinalIgnoreCase)))
            .Select(LeerMovimiento)
            .ToArray();
        return movimientos;
    }

    public async Task<IReadOnlyList<Cuenta>> TraerCuentasAsync(string token, CancellationToken cancellationToken = default)
    {
        var response = await EnviarAsync("traerCuentas", writer => EscribirParametro(writer, "token", token), cancellationToken);
        return response.Descendants()
            .Where(e => e.Name.LocalName.Equals("cuenta", StringComparison.OrdinalIgnoreCase))
            .Where(e => e.Elements().Any(child => child.Name.LocalName.Equals("numero", StringComparison.OrdinalIgnoreCase)))
            .Select(e => new Cuenta(
                LeerTexto(e, "numero"), LeerTexto(e, "moneda"), LeerDecimal(e, "saldo")))
            .ToArray();
    }

    public async Task<int> RegistrarDepositoAsync(string token, string cuenta, decimal importe, CancellationToken cancellationToken = default)
    {
        var response = await EnviarAsync("regDeposito", writer =>
        {
            EscribirParametro(writer, "token", token);
            EscribirParametro(writer, "cuenta", cuenta);
            EscribirParametro(writer, "importe", importe.ToString("0.00", CultureInfo.InvariantCulture));
        }, cancellationToken);
        return LeerEntero(response, "resultado", "regDeposito", "return");
    }

    
    public async Task<int> RegistrarRetiroAsync(string token, string cuenta, decimal importe, CancellationToken cancellationToken = default)
    {
        var response = await EnviarAsync("regRetiro", writer =>
        {
            EscribirParametro(writer, "token", token);
            EscribirParametro(writer, "cuenta", cuenta);
            EscribirParametro(writer, "importe", importe.ToString("0.00", CultureInfo.InvariantCulture));
        }, cancellationToken);
        return LeerEntero(response, "resultado", "regRetiro", "return");
    }

    public async Task<int> TransferirAsync(string token, string origen, string destino, decimal importe,
        Guid claveOperacion, CancellationToken cancellationToken = default)
    {
        var response = await EnviarAsync("transferir", writer =>
        {
            EscribirParametro(writer, "token", token);
            EscribirParametro(writer, "cuentaOrigen", origen);
            EscribirParametro(writer, "cuentaDestino", destino);
            EscribirParametro(writer, "importe", importe.ToString("0.00", CultureInfo.InvariantCulture));
            EscribirParametro(writer, "claveOperacion", claveOperacion.ToString());
        }, cancellationToken);
        return LeerEntero(response, "resultado", "transferir", "return");
    }

    public async Task<int> CerrarSesionAsync(string token, CancellationToken cancellationToken = default)
    {
        var response = await EnviarAsync("cerrarSesion", writer => EscribirParametro(writer, "token", token), cancellationToken);
        return LeerEntero(response, "resultado", "cerrarSesion", "return");
    }

    public async Task<TasaCambio> ConvertirMonedaAsync(string token, string origen, string destino, decimal monto, CancellationToken cancellationToken = default)
    {
        var response = await EnviarAsync("convertirMoneda", writer =>
        {
            EscribirParametro(writer, "token", token);
            EscribirParametro(writer, "origen", origen);
            EscribirParametro(writer, "destino", destino);
            EscribirParametro(writer, "monto", monto.ToString("0.00", CultureInfo.InvariantCulture));
        }, cancellationToken);
        var el = response.Descendants().FirstOrDefault(e => e.Name.LocalName.Equals("tasaCambio", StringComparison.OrdinalIgnoreCase))
            ?? throw new InvalidDataException("Respuesta SOAP incompleta: tasaCambio");
        return new TasaCambio(
            LeerTexto(el, "origen"), LeerTexto(el, "destino"), LeerDecimal(el, "tasa"),
            LeerTexto(el, "fecha"), LeerDecimal(el, "montoOriginal"), LeerDecimal(el, "montoConvertido"));
    }

    public async Task<IReadOnlyList<Agencia>> ListarAgenciasAsync(string token, CancellationToken cancellationToken = default)
    {
        var response = await EnviarAsync("listarAgencias", writer => EscribirParametro(writer, "token", token), cancellationToken);
        return response.Descendants()
            // La respuesta envuelve la lista en otro <agencia>: solo cuentan los que traen sus campos.
            .Where(e => e.Name.LocalName.Equals("agencia", StringComparison.OrdinalIgnoreCase)
                        && e.Elements().Any(h => h.Name.LocalName.Equals("codigo", StringComparison.OrdinalIgnoreCase)))
            .Select(el => new Agencia(
                LeerTexto(el, "codigo"), LeerTexto(el, "nombre"), LeerTexto(el, "direccion"),
                LeerTexto(el, "ciudad"), LeerTexto(el, "provincia"), LeerTexto(el, "telefono"),
                LeerTexto(el, "correo"), LeerDecimal(el, "latitud"), LeerDecimal(el, "longitud"),
                LeerTexto(el, "horario"), LeerTexto(el, "servicios"), LeerTexto(el, "estado")))
            .ToArray();
    }

    public async Task<IReadOnlyList<Establecimiento>> ListarEstablecimientosAsync(string token, CancellationToken cancellationToken = default)
    {
        var response = await EnviarAsync("listarEstablecimientos", writer => EscribirParametro(writer, "token", token), cancellationToken);
        return response.Descendants()
            .Where(e => e.Name.LocalName.Equals("establecimiento", StringComparison.OrdinalIgnoreCase)
                        && e.Elements().Any(h => h.Name.LocalName.Equals("idEstablecimiento", StringComparison.OrdinalIgnoreCase)))
            .Select(el => new Establecimiento(
                LeerInt(el, "idEstablecimiento"), LeerTexto(el, "nombre"), LeerTexto(el, "ruc"),
                LeerTexto(el, "direccion"), LeerTexto(el, "telefono"), LeerTexto(el, "correo"),
                LeerTexto(el, "cuentaReceptora"), LeerTexto(el, "tokenQr"), LeerTexto(el, "estado")))
            .ToArray();
    }

    public async Task<string> GenerarQrBase64Async(string token, string tokenQr, CancellationToken cancellationToken = default)
    {
        var response = await EnviarAsync("generarQrBase64", writer =>
        {
            EscribirParametro(writer, "token", token);
            EscribirParametro(writer, "tokenQr", tokenQr);
        }, cancellationToken);
        return response.Descendants().FirstOrDefault(e => e.Name.LocalName.Equals("qrBase64", StringComparison.OrdinalIgnoreCase))?.Value ?? "";
    }

    public async Task<string> LeerQrAsync(string token, string imagenBase64, CancellationToken cancellationToken = default)
    {
        var response = await EnviarAsync("leerQr", writer =>
        {
            EscribirParametro(writer, "token", token);
            EscribirParametro(writer, "imagenBase64", imagenBase64);
        }, cancellationToken);
        return response.Descendants().FirstOrDefault(e => e.Name.LocalName.Equals("tokenQr", StringComparison.OrdinalIgnoreCase))?.Value ?? "";
    }

    public async Task<PagoQr> PagarConQrAsync(string token, string cuentaOrigen, string tokenQr, decimal importe, string claveIdempotencia, CancellationToken cancellationToken = default)
    {
        var response = await EnviarAsync("pagarConQr", writer =>
        {
            EscribirParametro(writer, "token", token);
            EscribirParametro(writer, "cuentaOrigen", cuentaOrigen);
            EscribirParametro(writer, "tokenQr", tokenQr);
            EscribirParametro(writer, "importe", importe.ToString("0.00", CultureInfo.InvariantCulture));
            EscribirParametro(writer, "claveIdempotencia", claveIdempotencia);
        }, cancellationToken);
        return LeerPagosQr(response).FirstOrDefault() ?? throw new InvalidDataException("Respuesta SOAP incompleta: pagoQr");
    }

    public async Task<IReadOnlyList<PagoQr>> ListarPagosQrAsync(string token, CancellationToken cancellationToken = default)
    {
        var response = await EnviarAsync("listarPagosQr", writer => EscribirParametro(writer, "token", token), cancellationToken);
        return LeerPagosQr(response);
    }

    public async Task<int> AnularPagoQrAsync(string token, string referencia, CancellationToken cancellationToken = default)
    {
        var response = await EnviarAsync("anularPagoQr", writer =>
        {
            EscribirParametro(writer, "token", token);
            EscribirParametro(writer, "referencia", referencia);
        }, cancellationToken);
        return LeerEntero(response, "resultado", "anularPagoQr", "return");
    }

    public async Task<Perfil> ObtenerPerfilAsync(string token, CancellationToken cancellationToken = default)
    {
        var r = await EnviarAsync("obtenerPerfil", w => EscribirParametro(w, "token", token), cancellationToken);
        var e = Objetos(r, "rol").First();
        return new Perfil(LeerTexto(e, "codigoCliente"), LeerTexto(e, "usuario"), LeerTexto(e, "nombre"), LeerTexto(e, "identificacion"),
            LeerTexto(e, "ciudad"), LeerTexto(e, "direccion"), LeerTexto(e, "telefono"), LeerTexto(e, "correo"), LeerTexto(e, "rol"));
    }

    public async Task<ComprobanteQr> ObtenerComprobanteQrAsync(string token, string referencia, CancellationToken cancellationToken = default)
    {
        var r = await EnviarAsync("obtenerComprobanteQr", w => { EscribirParametro(w, "token", token); EscribirParametro(w, "referencia", referencia); }, cancellationToken);
        var e = Objetos(r, "cuentaDestino").First();
        return new ComprobanteQr(LeerTexto(e, "referencia"), LeerTexto(e, "fecha"), LeerTexto(e, "establecimiento"), LeerTexto(e, "ruc"),
            LeerTexto(e, "cuentaOrigen"), LeerTexto(e, "cuentaDestino"), LeerDecimal(e, "importe"), LeerTexto(e, "moneda"), LeerTexto(e, "estado"));
    }

    public async Task<Establecimiento> RegistrarEstablecimientoAsync(string token, string nombre, string ruc, string direccion,
        string? telefono, string? correo, string cuentaReceptora, CancellationToken cancellationToken = default)
    {
        var r = await EnviarAsync("registrarEstablecimiento", w =>
        {
            EscribirParametro(w, "token", token); EscribirParametro(w, "nombre", nombre); EscribirParametro(w, "ruc", ruc);
            EscribirParametro(w, "direccion", direccion); EscribirParametro(w, "telefono", telefono ?? "");
            EscribirParametro(w, "correo", correo ?? ""); EscribirParametro(w, "cuentaReceptora", cuentaReceptora);
        }, cancellationToken);
        var e = Objetos(r, "idEstablecimiento").First();
        return new Establecimiento(LeerInt(e, "idEstablecimiento"), LeerTexto(e, "nombre"), LeerTexto(e, "ruc"), LeerTexto(e, "direccion"),
            LeerTexto(e, "telefono"), LeerTexto(e, "correo"), LeerTexto(e, "cuentaReceptora"), LeerTexto(e, "tokenQr"), LeerTexto(e, "estado"));
    }

    public async Task<CodigoQrEmitido> EmitirCodigoQrAsync(string token, int idEstablecimiento, CancellationToken cancellationToken = default)
    {
        var r = await EnviarAsync("emitirCodigoQr", w =>
        {
            EscribirParametro(w, "token", token);
            EscribirParametro(w, "idEstablecimiento", idEstablecimiento.ToString(CultureInfo.InvariantCulture));
        }, cancellationToken);
        return Objetos(r, "idQr").Select(LeerCodigoQr).First();
    }

    public async Task<IReadOnlyList<CodigoQrEmitido>> ListarCodigosQrAsync(string token, CancellationToken cancellationToken = default)
    {
        var r = await EnviarAsync("listarCodigosQr", w => EscribirParametro(w, "token", token), cancellationToken);
        return Objetos(r, "idQr").Select(LeerCodigoQr).ToArray();
    }

    public async Task<IReadOnlyList<ClienteResumen>> ListarClientesAsync(string token, string? filtro, CancellationToken cancellationToken = default)
    {
        var r = await EnviarAsync("listarClientes", w => { EscribirParametro(w, "token", token); EscribirParametro(w, "filtro", filtro ?? ""); }, cancellationToken);
        return Objetos(r, "nombreCompleto").Select(e => new ClienteResumen(LeerTexto(e, "codigo"), LeerTexto(e, "nombreCompleto"),
            LeerTexto(e, "dni"), LeerTexto(e, "ciudad"), LeerTexto(e, "telefono"), LeerTexto(e, "correo"), LeerTexto(e, "usuario"),
            LeerInt(e, "cuentas"))).ToArray();
    }

    public async Task<ClienteDetalle> ObtenerClienteAsync(string token, string codigo, CancellationToken cancellationToken = default)
    {
        var r = await EnviarAsync("obtenerCliente", w => { EscribirParametro(w, "token", token); EscribirParametro(w, "codigo", codigo); }, cancellationToken);
        var e = Objetos(r, "paterno").First();
        var cuentas = e.Descendants().Where(c => c.Elements().Any(h => h.Name.LocalName == "numero"))
            .Select(c => new Cuenta(LeerTexto(c, "numero"), LeerTexto(c, "moneda"), LeerDecimal(c, "saldo"))).ToArray();
        return new ClienteDetalle(LeerTexto(e, "codigo"), LeerTexto(e, "paterno"), LeerTexto(e, "materno"), LeerTexto(e, "nombre"),
            LeerTexto(e, "dni"), LeerTexto(e, "ciudad"), LeerTexto(e, "direccion"), LeerTexto(e, "telefono"), LeerTexto(e, "correo"),
            LeerTexto(e, "usuario"), LeerTexto(e, "rol"), cuentas);
    }

    public async Task<ClienteRegistrado> RegistrarClienteAsync(string token, NuevoCliente c, CancellationToken cancellationToken = default)
    {
        var r = await EnviarAsync("registrarCliente", w =>
        {
            EscribirParametro(w, "token", token); EscribirParametro(w, "paterno", c.Paterno); EscribirParametro(w, "materno", c.Materno);
            EscribirParametro(w, "nombre", c.Nombre); EscribirParametro(w, "dni", c.Dni); EscribirParametro(w, "ciudad", c.Ciudad);
            EscribirParametro(w, "direccion", c.Direccion); EscribirParametro(w, "telefono", c.Telefono ?? "");
            EscribirParametro(w, "correo", c.Correo ?? ""); EscribirParametro(w, "usuario", c.Usuario);
            EscribirParametro(w, "contrasena", c.Contrasena); EscribirParametro(w, "moneda", c.Moneda);
        }, cancellationToken);
        var e = Objetos(r, "nombreCompleto").First();
        return new ClienteRegistrado(LeerTexto(e, "codigo"), LeerTexto(e, "nombreCompleto"), LeerTexto(e, "cuenta"),
            LeerTexto(e, "moneda"), LeerTexto(e, "usuario"));
    }

    public async Task<SolicitudPago> CrearSolicitudPagoAsync(string token, int idEstablecimiento, decimal importe, CancellationToken cancellationToken = default)
    {
        var r = await EnviarAsync("crearSolicitudPago", w =>
        {
            EscribirParametro(w, "token", token);
            EscribirParametro(w, "idEstablecimiento", idEstablecimiento.ToString(CultureInfo.InvariantCulture));
            EscribirParametro(w, "importe", importe.ToString("0.00", CultureInfo.InvariantCulture));
        }, cancellationToken);
        return LeerSolicitud(Objetos(r, "contenido").First());
    }

    public async Task<SolicitudPago> ResolverSolicitudPagoAsync(string token, string tokenSolicitud, CancellationToken cancellationToken = default)
    {
        var r = await EnviarAsync("resolverSolicitudPago", w => { EscribirParametro(w, "token", token); EscribirParametro(w, "tokenSolicitud", tokenSolicitud); }, cancellationToken);
        return LeerSolicitud(Objetos(r, "contenido").First());
    }

    /// <summary>Elementos de la respuesta que tienen un hijo directo con ese nombre (los objetos devueltos).</summary>
    private static IEnumerable<XElement> Objetos(XDocument documento, string campo) =>
        documento.Descendants().Where(e => e.Elements().Any(h => h.Name.LocalName.Equals(campo, StringComparison.OrdinalIgnoreCase)));

    private static CodigoQrEmitido LeerCodigoQr(XElement e) => new(LeerInt(e, "idQr"), LeerInt(e, "idEstablecimiento"),
        LeerTexto(e, "establecimiento"), LeerTexto(e, "tokenQr"), LeerTexto(e, "estado"), LeerTexto(e, "creacion"), LeerTexto(e, "expiracion"));

    private static SolicitudPago LeerSolicitud(XElement e) => new(LeerTexto(e, "token"), LeerTexto(e, "contenido"),
        LeerInt(e, "idEstablecimiento"), LeerTexto(e, "establecimiento"), LeerTexto(e, "ruc"), LeerDecimal(e, "importe"),
        LeerTexto(e, "moneda"), LeerTexto(e, "expira"), LeerTexto(e, "pagada") == "true", LeerTexto(e, "vigente") == "true",
        LeerTexto(e, "qrBase64"));

    private static IReadOnlyList<PagoQr> LeerPagosQr(XDocument response) =>
        response.Descendants()
            .Where(e => e.Name.LocalName.Equals("pagoQr", StringComparison.OrdinalIgnoreCase)
                        && e.Elements().Any(h => h.Name.LocalName.Equals("referencia", StringComparison.OrdinalIgnoreCase)))
            .Select(el => new PagoQr(
                LeerTexto(el, "referencia"), LeerTexto(el, "cuentaOrigen"), LeerTexto(el, "establecimiento"),
                LeerDecimal(el, "importe"), LeerTexto(el, "moneda"), LeerTexto(el, "estado"), LeerTexto(el, "fecha")))
            .ToArray();

    private async Task<XDocument> EnviarAsync(string operacion, Action<XmlWriter> escribirParametros, CancellationToken cancellationToken)
    {
        var contenido = new StringBuilder();
        var configuracion = new XmlWriterSettings { OmitXmlDeclaration = true, Encoding = Encoding.UTF8 };
        using (var writer = XmlWriter.Create(contenido, configuracion))
        {
            writer.WriteStartElement("soap", "Envelope", "http://schemas.xmlsoap.org/soap/envelope/");
            writer.WriteStartElement("soap", "Body", "http://schemas.xmlsoap.org/soap/envelope/");
            writer.WriteStartElement("ns", operacion, EspacioNombres);
            escribirParametros(writer);
            writer.WriteEndElement();
            writer.WriteEndElement();
            writer.WriteEndElement();
        }

        using var request = new HttpRequestMessage(HttpMethod.Post, _endpoint)
        {
            Content = new StringContent(contenido.ToString(), Encoding.UTF8, "text/xml")
        };
        request.Headers.TryAddWithoutValidation("SOAPAction", $"\"{PrefijoAccion}{operacion}\"");
        using var response = await _http.SendAsync(request, HttpCompletionOption.ResponseHeadersRead, cancellationToken);
        var xml = await response.Content.ReadAsStringAsync(cancellationToken);
        var documento = LeerXml(xml);
        var fallo = documento.Descendants().FirstOrDefault(elemento => elemento.Name.LocalName == "Fault");
        if (fallo is not null)
            throw new InvalidOperationException(fallo.Descendants().FirstOrDefault(elemento => elemento.Name.LocalName is "faultstring" or "Text")?.Value ?? "Falló la operación SOAP.");
        if (!response.IsSuccessStatusCode)
            throw new HttpRequestException($"El servicio SOAP respondió HTTP {(int)response.StatusCode}.", null, response.StatusCode);
        return documento;
    }

    private static XDocument LeerXml(string xml)
    {
        using var stringReader = new StringReader(xml);
        using var reader = XmlReader.Create(stringReader, new XmlReaderSettings { DtdProcessing = DtdProcessing.Prohibit, XmlResolver = null });
        return XDocument.Load(reader);
    }

    private static void EscribirParametro(XmlWriter writer, string nombre, string valor)
    {
        writer.WriteElementString("ns", nombre, EspacioNombres, valor);
    }

    private static int LeerEntero(XDocument documento, params string[] nombres)
    {
        var resultado = documento.Descendants().FirstOrDefault(elemento => nombres.Contains(elemento.Name.LocalName, StringComparer.OrdinalIgnoreCase))
            ?? throw new InvalidDataException("La respuesta SOAP no contiene el resultado esperado.");
        return int.Parse(resultado.Value, CultureInfo.InvariantCulture);
    }

    private static Movimiento LeerMovimiento(XElement elemento) => new()
    {
        Cuenta = LeerTexto(elemento, "cuenta"),
        Nromov = LeerInt(elemento, "nromov"),
        Fecha = LeerFecha(elemento, "fecha"),
        Tipo = LeerTexto(elemento, "tipo"),
        Accion = LeerTexto(elemento, "accion"),
        Importe = LeerDecimal(elemento, "importe"),
        CuentaReferencia = LeerTexto(elemento, "cuentaReferencia")
    };

    private static string LeerTexto(XElement elemento, string nombre) => elemento.Elements().FirstOrDefault(hijo => hijo.Name.LocalName.Equals(nombre, StringComparison.OrdinalIgnoreCase))?.Value ?? "";
    private static int LeerInt(XElement elemento, string nombre) => int.Parse(LeerTexto(elemento, nombre), CultureInfo.InvariantCulture);
    private static decimal LeerDecimal(XElement elemento, string nombre) => decimal.Parse(LeerTexto(elemento, nombre), NumberStyles.Number, CultureInfo.InvariantCulture);
    private static DateTime LeerFecha(XElement elemento, string nombre) => DateTime.Parse(LeerTexto(elemento, nombre), CultureInfo.InvariantCulture, DateTimeStyles.RoundtripKind);

    private static Uri ResolverEndpoint()
    {
        var valor = Environment.GetEnvironmentVariable("EUREKABANK_SOAP_DOTNET_URL");
        return new Uri(string.IsNullOrWhiteSpace(valor) ? "http://localhost:5080/WSEureka" : valor);
    }

    public void Dispose()
    {
        if (_disposeHttp)
            _http.Dispose();
    }
}
