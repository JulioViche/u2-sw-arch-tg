using System.Net.Http.Headers;
using System.Net.Http.Json;
using System.Text.Json;

namespace EurekaBankMovil;

public sealed class BancoApi : IDisposable
{
    private readonly HttpClient cliente;
    private string? token;
    public Sesion? SesionActual { get; private set; }

    public BancoApi(Uri servidor)
    {
        cliente = new HttpClient(new HttpClientHandler
        {
            UseCookies = false,
            AllowAutoRedirect = false
        }) { BaseAddress = servidor, Timeout = TimeSpan.FromSeconds(30) };
    }

    public async Task IniciarSesion(string usuario, string contrasena)
    {
        var sesion = await Enviar<InicioSesion>(HttpMethod.Post, "login", new { usuario, contrasena });
        if (!sesion.Autenticado || string.IsNullOrWhiteSpace(sesion.Token))
            throw new InvalidOperationException("Usuario o contraseña incorrectos.");
        token = sesion.Token;
        try {
            SesionActual = await Obtener<Sesion>("movil/sesion");
        } catch {
            token = null;
            throw;
        }
    }

    public async Task CerrarSesion()
    {
        try {
            using var solicitud = Crear(HttpMethod.Post, "logout");
            using var respuesta = await cliente.SendAsync(solicitud);
            await Comprobar(respuesta);
        }
        finally { token = null; SesionActual = null; }
    }

    public Task<T> Obtener<T>(string ruta) => Enviar<T>(HttpMethod.Get, ruta.StartsWith("movil/") ? ruta : "movil/" + ruta);
    public Task<T> Publicar<T>(string ruta, object datos) => Enviar<T>(HttpMethod.Post, "movil/" + ruta, datos);

    public async Task<byte[]> ImagenQr(long id)
    {
        using var solicitud = Crear(HttpMethod.Get, $"movil/codigos-qr/{id}/imagen");
        using var respuesta = await cliente.SendAsync(solicitud);
        await Comprobar(respuesta);
        return await respuesta.Content.ReadAsByteArrayAsync();
    }

    public async Task<string> LeerQr(Stream imagen)
    {
        using var solicitud = Crear(HttpMethod.Post, "movil/codigos-qr/leer");
        solicitud.Content = new StreamContent(imagen);
        solicitud.Content.Headers.ContentType = new System.Net.Http.Headers.MediaTypeHeaderValue("application/octet-stream");
        using var respuesta = await cliente.SendAsync(solicitud);
        await Comprobar(respuesta);
        return (await respuesta.Content.ReadFromJsonAsync<QrLeido>())?.Contenido
            ?? throw new InvalidOperationException("El servidor no devolvió el código QR.");
    }

    private async Task<T> Enviar<T>(HttpMethod metodo, string ruta, object? datos = null)
    {
        using var solicitud = Crear(metodo, ruta);
        if (datos != null) solicitud.Content = JsonContent.Create(datos);
        using var respuesta = await cliente.SendAsync(solicitud);
        await Comprobar(respuesta);
        return await respuesta.Content.ReadFromJsonAsync<T>()
            ?? throw new InvalidOperationException("La respuesta del servidor está vacía.");
    }

    private HttpRequestMessage Crear(HttpMethod metodo, string ruta)
    {
        var solicitud = new HttpRequestMessage(metodo, ruta);
        if (token != null) solicitud.Headers.Authorization = new AuthenticationHeaderValue("Bearer", token);
        return solicitud;
    }

    private static async Task Comprobar(HttpResponseMessage respuesta)
    {
        if (respuesta.IsSuccessStatusCode) return;
        string mensaje;
        try { mensaje = (await respuesta.Content.ReadFromJsonAsync<ErrorApi>())?.Mensaje ?? "No se pudo completar la operación."; }
        catch (JsonException) { mensaje = "El servidor devolvió una respuesta inesperada."; }
        throw new InvalidOperationException(mensaje);
    }

    public void Dispose() => cliente.Dispose();
}

public record InicioSesion(bool Autenticado, string? Token);
public record Sesion(string Nombre, string Rol);
public record Perfil(string Identificacion, string Nombre, string Correo, string Telefono);
public record Cuenta(string IdCuenta, string NumeroCuenta, string Tipo, decimal Saldo, string Moneda, string Estado);
public record Movimiento(long IdMovimiento, string Tipo, decimal Valor, string Fecha, string Descripcion, decimal? SaldoResultante);
public record Conversion(string MonedaOrigen, string MonedaDestino, decimal Tasa, string FechaReferencia, decimal ImporteOriginal, decimal ImporteConvertido);
public record Comercio(long IdEstablecimiento, string Nombre, string Ruc, string Direccion);
public record PagoPendiente(Comercio Comercio, string ClaveIdempotencia);
public record Pago(string Referencia, Comercio Comercio, string NumeroCuenta, decimal Importe, string Moneda, string Estado, string FechaPago);
public record Agencia(long IdAgencia, string Nombre, string Direccion, string Ciudad, string Provincia, string Telefono, string Correo, double Latitud, double Longitud, string Horario, string Servicios);
public record CodigoQr(long IdQr, Comercio Comercio, string Token, string Estado);
public record RespuestaMensaje(string Mensaje);
public record RespuestaReferencia(string Referencia);
public record QrLeido(string Contenido);
public record ErrorApi(string Codigo, string Mensaje);
