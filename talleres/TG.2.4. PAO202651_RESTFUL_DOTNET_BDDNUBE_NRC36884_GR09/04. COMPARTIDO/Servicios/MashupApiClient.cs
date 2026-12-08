using System.Net.Http.Headers;
using System.Net.Http.Json;
using System.Text.Json;

namespace EurekaBank.Cliente.Servicios;

/// <summary>
/// Bloques del Mashup sobre la API REST /api/eureka/movil del servidor TG.2.4:
/// conversión de divisas (Frankfurter), pagos con código QR y localizador de agencias.
/// </summary>
public sealed class MashupApiClient(HttpClient http)
{
    public const string PrefijoQr = "EUREKABANK|PAY|";

    public Task<Conversion> ConvertirAsync(string token, decimal importe, string origen, string destino) =>
        Enviar<Conversion>(token, HttpMethod.Get,
            $"conversion?importe={importe.ToString(System.Globalization.CultureInfo.InvariantCulture)}" +
            $"&origen={Uri.EscapeDataString(origen.Trim())}&destino={Uri.EscapeDataString(destino.Trim())}");

    public Task<List<Agencia>> AgenciasAsync(string token) => Enviar<List<Agencia>>(token, HttpMethod.Get, "agencias");

    public Task<PerfilCliente> PerfilAsync(string token) => Enviar<PerfilCliente>(token, HttpMethod.Get, "perfil");

    /// <summary>Acepta el contenido leído del QR ("EUREKABANK|PAY|uuid") o solo el uuid.</summary>
    public Task<PagoPendiente> ConsultarPagoAsync(string token, string contenidoQr) =>
        Enviar<PagoPendiente>(token, HttpMethod.Post, "pagos/consulta", new { token = TokenQr(contenidoQr) });

    public async Task<string> PagarAsync(string token, string idCuenta, string contenidoQr, decimal importe, Guid clave) =>
        (await Enviar<Referencia>(token, HttpMethod.Post, "pagos",
            new { idCuenta, token = TokenQr(contenidoQr), importe, claveIdempotencia = clave })).Valor;

    public Task<List<PagoQr>> PagosAsync(string token) => Enviar<List<PagoQr>>(token, HttpMethod.Get, "pagos");

    public Task<Mensaje> AnularAsync(string token, string referencia) =>
        Enviar<Mensaje>(token, HttpMethod.Post, $"pagos/{Uri.EscapeDataString(referencia)}/anulacion");

    public Task<List<Comercio>> ComerciosAsync(string token) => Enviar<List<Comercio>>(token, HttpMethod.Get, "comercios");

    public Task<List<CodigoQrAdmin>> CodigosQrAsync(string token) => Enviar<List<CodigoQrAdmin>>(token, HttpMethod.Get, "codigos-qr");

    public Task<IdQrRespuesta> EmitirQrAsync(string token, long idEstablecimiento) =>
        Enviar<IdQrRespuesta>(token, HttpMethod.Post, "codigos-qr", new { idEstablecimiento });

    public Task<byte[]> ImagenQrAsync(string token, long idQr) => ObtenerBytes(token, $"codigos-qr/{idQr}/imagen");

    /// <summary>Envía una imagen (PNG/JPG) al servidor para decodificar el QR.</summary>
    public async Task<string> LeerQrAsync(string token, Stream imagen)
    {
        using var solicitud = Crear(token, HttpMethod.Post, "codigos-qr/leer");
        solicitud.Content = new StreamContent(imagen);
        solicitud.Content.Headers.ContentType = new MediaTypeHeaderValue("application/octet-stream");
        using var respuesta = await http.SendAsync(solicitud);
        await Comprobar(respuesta);
        return (await respuesta.Content.ReadFromJsonAsync<QrLeido>())?.Contenido
            ?? throw new InvalidOperationException("El servidor no devolvió el código QR.");
    }

    public static string TokenQr(string contenido)
    {
        var valor = contenido.Trim();
        if (valor.StartsWith(PrefijoQr, StringComparison.Ordinal)) valor = valor[PrefijoQr.Length..];
        return Guid.TryParseExact(valor, "D", out var guid) ? guid.ToString()
            : throw new ArgumentException("El código QR no es de EurekaBank.");
    }

    /// <summary>Las cuentas .NET guardan la moneda como código interno (01, 02...).</summary>
    public static string MonedaIso(string moneda) => moneda.Trim().ToUpperInvariant() switch
    {
        "01" or "SOLES" => "PEN",
        "02" or "DOLARES" or "DÓLARES" => "USD",
        "03" or "EUROS" => "EUR",
        var codigo => codigo
    };

    /// <summary>Distancia en km entre dos coordenadas (fórmula de Haversine).</summary>
    public static double DistanciaKm(double lat1, double lon1, double lat2, double lon2)
    {
        static double Rad(double g) => g * Math.PI / 180;
        var a = Math.Pow(Math.Sin(Rad(lat2 - lat1) / 2), 2) +
                Math.Cos(Rad(lat1)) * Math.Cos(Rad(lat2)) * Math.Pow(Math.Sin(Rad(lon2 - lon1) / 2), 2);
        return 6371 * 2 * Math.Atan2(Math.Sqrt(a), Math.Sqrt(1 - a));
    }

    private async Task<T> Enviar<T>(string token, HttpMethod metodo, string ruta, object? datos = null)
    {
        using var solicitud = Crear(token, metodo, ruta);
        if (datos is not null) solicitud.Content = JsonContent.Create(datos);
        using var respuesta = await http.SendAsync(solicitud);
        await Comprobar(respuesta);
        return await respuesta.Content.ReadFromJsonAsync<T>()
            ?? throw new InvalidOperationException("La respuesta del servidor está vacía.");
    }

    private async Task<byte[]> ObtenerBytes(string token, string ruta)
    {
        using var solicitud = Crear(token, HttpMethod.Get, ruta);
        using var respuesta = await http.SendAsync(solicitud);
        await Comprobar(respuesta);
        return await respuesta.Content.ReadAsByteArrayAsync();
    }

    private static HttpRequestMessage Crear(string token, HttpMethod metodo, string ruta)
    {
        var solicitud = new HttpRequestMessage(metodo, "api/eureka/movil/" + ruta);
        solicitud.Headers.Authorization = new AuthenticationHeaderValue("Bearer", token);
        return solicitud;
    }

    private static async Task Comprobar(HttpResponseMessage respuesta)
    {
        if (respuesta.IsSuccessStatusCode) return;
        string? mensaje = null;
        try { mensaje = (await respuesta.Content.ReadFromJsonAsync<Mensaje>())?.Texto; }
        catch (JsonException) { }
        throw new InvalidOperationException(mensaje ?? respuesta.StatusCode switch
        {
            System.Net.HttpStatusCode.Unauthorized => "La sesión expiró. Inicie sesión nuevamente.",
            System.Net.HttpStatusCode.Forbidden => "No tiene permisos para esta operación.",
            _ => "No se pudo completar la operación."
        });
    }
}

public sealed record Conversion(string MonedaOrigen, string MonedaDestino, decimal Tasa, string? FechaReferencia,
    decimal ImporteOriginal, decimal ImporteConvertido);
public sealed record Comercio(long IdEstablecimiento, string Nombre, string Ruc, string Direccion);
public sealed record PagoPendiente(Comercio Comercio, Guid ClaveIdempotencia);
public sealed record PagoQr(Guid Referencia, Comercio Comercio, string NumeroCuenta, decimal Importe, string Moneda,
    string Estado, DateTime FechaPago);
public sealed record Agencia(long IdAgencia, string Nombre, string Direccion, string Ciudad, double Latitud, double Longitud,
    string? Provincia = null, string? Telefono = null, string? Horario = null, string? Servicios = null);
public sealed record PerfilCliente(string Identificacion, string Nombre, string Correo, string Telefono);
public sealed record CodigoQrAdmin(long IdQr, Comercio Comercio, string Token, string Estado);
public sealed record IdQrRespuesta([property: System.Text.Json.Serialization.JsonPropertyName("idQr")] long IdQr);
public sealed record Mensaje([property: System.Text.Json.Serialization.JsonPropertyName("mensaje")] string Texto);
internal sealed record Referencia([property: System.Text.Json.Serialization.JsonPropertyName("referencia")] string Valor);
internal sealed record QrLeido(string Contenido);
