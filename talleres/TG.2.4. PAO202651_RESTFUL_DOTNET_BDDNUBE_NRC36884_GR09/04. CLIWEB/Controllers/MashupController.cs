using EurekaBank.Cliente.Servicios;
using Microsoft.AspNetCore.Mvc;

namespace EurekaBank.ClienteWeb.Controllers;

/// <summary>Bloques del Mashup en la web: pagos con código QR, historial y localizador de agencias.</summary>
public sealed class MashupController(IEurekaBankService servicio, MashupApiClient mashup) : Controller
{
    private string? Token => HttpContext.Session.GetString("token");

    [HttpGet]
    public IActionResult Pagos()
    {
        if (Token is null) return RedirectToAction("Login", "Cuenta");
        return View();
    }

    /// <summary>Paso 1: lee el QR (texto o imagen) y muestra el comercio para confirmar.</summary>
    [HttpPost]
    [ValidateAntiForgeryToken]
    [RequestSizeLimit(12 * 1024 * 1024)]
    public async Task<IActionResult> Consultar(string? contenido, IFormFile? imagen)
    {
        if (Token is null) return RedirectToAction("Login", "Cuenta");
        return await IntentarPago(async () =>
        {
            if (imagen is { Length: > 0 })
            {
                await using var flujo = imagen.OpenReadStream();
                contenido = await mashup.LeerQrAsync(Token, flujo);
            }
            return await MostrarConfirmacion(contenido);
        });
    }

    /// <summary>Permite abrir la confirmación desde el lector de cámara mediante una URL.</summary>
    [HttpGet]
    public async Task<IActionResult> Consultar(string? contenido, string? token)
    {
        if (Token is null) return RedirectToAction("Login", "Cuenta");
        return await IntentarPago(() => MostrarConfirmacion(
            string.IsNullOrWhiteSpace(contenido) && !string.IsNullOrWhiteSpace(token)
                ? MashupApiClient.PrefijoQr + token
                : contenido));
    }

    private async Task<IActionResult> MostrarConfirmacion(string? contenido)
    {
        if (string.IsNullOrWhiteSpace(contenido)) throw new ArgumentException("Escanee, suba o escriba un código QR.");
        var pendiente = await mashup.ConsultarPagoAsync(Token!, contenido);
        ViewBag.Cuentas = await servicio.ConsultarCuentasAsync(Token!);
        ViewBag.Contenido = MashupApiClient.TokenQr(contenido);
        return View("Confirmar", pendiente);
    }

    /// <summary>Paso 2: confirma el pago con la clave de idempotencia recibida en el paso 1.</summary>
    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Confirmar(string cuenta, string contenido, decimal importe, Guid clave)
    {
        if (Token is null) return RedirectToAction("Login", "Cuenta");
        return await IntentarPago(async () =>
        {
            if (!CuentaValida(cuenta) || importe <= 0m || decimal.Round(importe, 2) != importe)
                throw new ArgumentException("Revise la cuenta de origen y el importe del pago.");
            if (clave == Guid.Empty) throw new ArgumentException("La clave del pago no es válida.");

            var referencia = await mashup.PagarAsync(Token, cuenta, contenido, importe, clave);
            var pago = (await mashup.PagosAsync(Token))
                .FirstOrDefault(p => p.Referencia.ToString().Equals(referencia, StringComparison.OrdinalIgnoreCase));
            if (pago is null)
            {
                TempData["Mensaje"] = $"Pago confirmado. Comprobante: {referencia}";
                return RedirectToAction(nameof(Historial));
            }
            return View("Comprobante", pago);
        });
    }

    [HttpGet]
    public async Task<IActionResult> Historial()
    {
        if (Token is null) return RedirectToAction("Login", "Cuenta");
        try
        {
            return View(await mashup.PagosAsync(Token));
        }
        catch (HttpRequestException error) when (error.StatusCode == System.Net.HttpStatusCode.Unauthorized)
        {
            HttpContext.Session.Clear();
            return RedirectToAction("Login", "Cuenta");
        }
        catch (Exception e) when (e is HttpRequestException or TaskCanceledException or InvalidOperationException)
        {
            TempData["Error"] = e is HttpRequestException or TaskCanceledException
                ? "No se pudo contactar la API para consultar el historial."
                : e.Message;
            return View(new List<PagoQr>());
        }
    }

    [HttpGet]
    public async Task<IActionResult> Comprobante(string referencia)
    {
        if (Token is null) return RedirectToAction("Login", "Cuenta");
        try
        {
            var pago = (await mashup.PagosAsync(Token))
                .FirstOrDefault(p => p.Referencia.ToString().Equals(referencia, StringComparison.OrdinalIgnoreCase));
            if (pago is null)
            {
                TempData["Error"] = "No se encontró el comprobante solicitado.";
                return RedirectToAction(nameof(Historial));
            }
            return View(pago);
        }
        catch (HttpRequestException error) when (error.StatusCode == System.Net.HttpStatusCode.Unauthorized)
        {
            HttpContext.Session.Clear();
            return RedirectToAction("Login", "Cuenta");
        }
        catch (Exception e) when (e is HttpRequestException or TaskCanceledException or InvalidOperationException)
        {
            TempData["Error"] = e is HttpRequestException or TaskCanceledException
                ? "No se pudo contactar la API para consultar el comprobante."
                : e.Message;
            return RedirectToAction(nameof(Historial));
        }
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Anular(string referencia)
    {
        if (Token is null) return RedirectToAction("Login", "Cuenta");
        try
        {
            TempData["Mensaje"] = (await mashup.AnularAsync(Token, referencia)).Texto;
        }
        catch (HttpRequestException error) when (error.StatusCode == System.Net.HttpStatusCode.Unauthorized)
        {
            HttpContext.Session.Clear();
            return RedirectToAction("Login", "Cuenta");
        }
        catch (Exception e) when (e is HttpRequestException or TaskCanceledException or InvalidOperationException)
        {
            TempData["Error"] = e is HttpRequestException or TaskCanceledException
                ? "No se pudo contactar la API para anular el pago."
                : e.Message;
        }
        return RedirectToAction(nameof(Historial));
    }

    [HttpGet]
    public async Task<IActionResult> Agencias()
    {
        if (Token is null) return RedirectToAction("Login", "Cuenta");
        try
        {
            return View(await mashup.AgenciasAsync(Token));
        }
        catch (HttpRequestException error) when (error.StatusCode == System.Net.HttpStatusCode.Unauthorized)
        {
            HttpContext.Session.Clear();
            return RedirectToAction("Login", "Cuenta");
        }
        catch (Exception e) when (e is HttpRequestException or TaskCanceledException or InvalidOperationException)
        {
            TempData["Error"] = e is HttpRequestException or TaskCanceledException
                ? "No se pudo contactar la API para cargar las agencias."
                : e.Message;
            return View(new List<Agencia>());
        }
    }

    [HttpGet]
    public async Task<IActionResult> AdminQr()
    {
        if (Token is null) return RedirectToAction("Login", "Cuenta");
        try
        {
            ViewBag.Comercios = await mashup.ComerciosAsync(Token);
            return View(await mashup.CodigosQrAsync(Token));
        }
        catch (HttpRequestException error) when (error.StatusCode == System.Net.HttpStatusCode.Unauthorized)
        {
            HttpContext.Session.Clear();
            return RedirectToAction("Login", "Cuenta");
        }
        catch (Exception e) when (e is HttpRequestException or TaskCanceledException or InvalidOperationException)
        {
            TempData["Error"] = e is HttpRequestException or TaskCanceledException
                ? "No se pudo contactar la API para administrar QR."
                : e.Message;
            ViewBag.Comercios = new List<Comercio>();
            return View(new List<CodigoQrAdmin>());
        }
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> EmitirQr(long idEstablecimiento)
    {
        if (Token is null) return RedirectToAction("Login", "Cuenta");
        try
        {
            var r = await mashup.EmitirQrAsync(Token, idEstablecimiento);
            TempData["Mensaje"] = $"Código QR emitido (Id {r.IdQr}).";
        }
        catch (Exception e) when (e is HttpRequestException or TaskCanceledException or InvalidOperationException)
        {
            TempData["Error"] = e.Message;
        }
        return RedirectToAction(nameof(AdminQr));
    }

    private async Task<IActionResult> IntentarPago(Func<Task<IActionResult>> accion)
    {
        try
        {
            return await accion();
        }
        catch (HttpRequestException error) when (error.StatusCode == System.Net.HttpStatusCode.Unauthorized)
        {
            HttpContext.Session.Clear();
            return RedirectToAction("Login", "Cuenta");
        }
        catch (Exception e) when (e is InvalidOperationException or ArgumentException or HttpRequestException
                                       or TaskCanceledException or System.Text.Json.JsonException)
        {
            ViewBag.MensajeError = e is HttpRequestException or TaskCanceledException
                ? "No se pudo contactar la API de pagos."
                : e.Message;
            return View("PagoError");
        }
    }

    private static bool CuentaValida(string? cuenta) => cuenta is { Length: 8 } && cuenta.All(char.IsAsciiDigit);
}
