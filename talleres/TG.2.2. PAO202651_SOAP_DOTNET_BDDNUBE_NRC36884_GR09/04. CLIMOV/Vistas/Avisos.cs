using System.Globalization;
using System.Net;
using System.Net.Sockets;

namespace ec.edu.monster.Vistas;

/// <summary>
/// Avisos al usuario: cada tipo con su color, y un texto claro para cada fallo. Un error técnico
/// (de red, del framework) nunca se muestra tal cual; los mensajes de negocio del servidor sí.
/// </summary>
internal static class Avisos
{
    private static readonly Color ColorExito = Color.FromArgb("#15803D");
    private static readonly Color ColorError = Color.FromArgb("#B91C1C");
    private static readonly Color ColorInfo = Color.FromArgb("#655D74");

    public const string ImporteInvalido = "Ingrese un importe mayor a cero, con hasta dos decimales (por ejemplo 25.50).";

    public static void Exito(Label etiqueta, string texto) => Mostrar(etiqueta, "✓ " + texto, ColorExito);
    public static void Error(Label etiqueta, string texto) => Mostrar(etiqueta, "⚠ " + texto, ColorError);
    public static void Error(Label etiqueta, Exception ex) => Error(etiqueta, Texto(ex));
    public static void Info(Label etiqueta, string texto) => Mostrar(etiqueta, texto, ColorInfo);

    private static void Mostrar(Label etiqueta, string texto, Color color)
    {
        etiqueta.TextColor = color;
        etiqueta.Text = texto;
    }

    /// <summary>Importe positivo con hasta dos decimales; acepta coma o punto como separador decimal.</summary>
    public static bool LeerImporte(string? texto, out decimal importe) =>
        decimal.TryParse((texto ?? "").Trim().Replace(',', '.'), NumberStyles.AllowDecimalPoint, CultureInfo.InvariantCulture, out importe)
        && importe > 0 && importe == Math.Round(importe, 2);

    /// <summary>Texto para el usuario de un fallo del cliente o del servidor.</summary>
    public static string Texto(Exception ex) => ex switch
    {
        OperationCanceledException or TimeoutException =>
            "El servidor tardó demasiado en responder. Revise su conexión e inténtelo de nuevo.",
        HttpRequestException { HttpRequestError: HttpRequestError.ConnectionError or HttpRequestError.NameResolutionError }
            or HttpRequestException { InnerException: SocketException } =>
            "No hay conexión con el servidor. Verifique su red y que el servidor esté en ejecución.",
        HttpRequestException { StatusCode: HttpStatusCode.Unauthorized } =>
            "Su sesión caducó. Cierre sesión e ingrese nuevamente.",
        _ when ex.Message.Contains("Token ausente", StringComparison.OrdinalIgnoreCase) =>
            "Su sesión caducó. Cierre sesión e ingrese nuevamente.",
        // El fault SOAP llega como InvalidOperationException con el texto del servidor (p. ej. «Saldo insuficiente»).
        InvalidOperationException or ArgumentException when !string.IsNullOrWhiteSpace(ex.Message) => ex.Message,
        HttpRequestException { StatusCode: >= HttpStatusCode.InternalServerError } => "El servidor de EurekaBank tuvo un problema y no completó la operación. Inténtelo en unos minutos.",
        HttpRequestException => "No se pudo comunicar con el servidor. Inténtelo de nuevo.",
        InvalidDataException => "La respuesta del servidor llegó incompleta. Inténtelo de nuevo.",
        PermissionException => "La aplicación no tiene el permiso necesario. Actívelo en los ajustes del teléfono.",
        FormatException => "Revise los datos ingresados: hay un valor con formato no válido.",
        _ => "Ocurrió un error inesperado. Inténtelo de nuevo."
    };
}
