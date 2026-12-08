using EurekaBank.Cliente.Modelos;
using EurekaBank.Cliente.Servicios;
using EurekaBank.ClienteWeb.Modelos;
using Microsoft.AspNetCore.Mvc;

namespace EurekaBank.ClienteWeb.Controllers;

public sealed class CuentaController(IEurekaBankService servicio, MashupApiClient mashup) : Controller
{
    private string? Token() => HttpContext.Session.GetString("token");
    private string Usuario() => HttpContext.Session.GetString("usuario") ?? string.Empty;
    private bool ExigirSesion() => Usuario().Length > 0 && Token() is not null;

    [HttpGet]
    public IActionResult Login() => ExigirSesion()
        ? RedirectToAction(nameof(Index))
        : View(new LoginViewModel());

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Login(LoginViewModel modelo)
    {
        if (!ModelState.IsValid) return View(modelo);

        try
        {
            using var timeout = CancellationTokenSource.CreateLinkedTokenSource(HttpContext.RequestAborted);
            timeout.CancelAfter(TimeSpan.FromSeconds(15));
            var respuesta = await servicio.IniciarSesionAsync(modelo.Usuario, modelo.Contrasena, timeout.Token);
            if (!respuesta.Autenticado || string.IsNullOrWhiteSpace(respuesta.Token))
            {
                ModelState.AddModelError(string.Empty, "Credenciales incorrectas o cuenta sin asociación habilitada.");
                return View(modelo);
            }

            HttpContext.Session.SetString("usuario", modelo.Usuario.Trim());
            HttpContext.Session.SetString("token", respuesta.Token);
            return RedirectToAction(nameof(Index));
        }
        catch (HttpRequestException)
        {
            ModelState.AddModelError(string.Empty, "No se pudo contactar la API.");
            return View(modelo);
        }
        catch (OperationCanceledException) when (!HttpContext.RequestAborted.IsCancellationRequested)
        {
            ModelState.AddModelError(string.Empty, "La API REST no respondió en 15 segundos. Revise el servidor.");
            return View(modelo);
        }
    }

    [HttpGet]
    public async Task<IActionResult> Index()
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        try
        {
            return View(await servicio.ConsultarCuentasAsync(Token()!));
        }
        catch (HttpRequestException error) when (Expirada(error))
        {
            HttpContext.Session.Clear();
            return RedirectToAction(nameof(Login));
        }
        catch (HttpRequestException)
        {
            TempData["Error"] = "No se pudieron cargar las cuentas.";
            return View(Array.Empty<CuentaDto>());
        }
    }

    [HttpGet]
    public async Task<IActionResult> Cuentas()
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        try
        {
            return View(await servicio.ConsultarCuentasAsync(Token()!));
        }
        catch (HttpRequestException error) when (Expirada(error))
        {
            HttpContext.Session.Clear();
            return RedirectToAction(nameof(Login));
        }
        catch (HttpRequestException)
        {
            TempData["Error"] = "No se pudieron cargar las cuentas.";
            return View(Array.Empty<CuentaDto>());
        }
    }

    [HttpGet]
    public async Task<IActionResult> Movimientos(string? cuenta)
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        var modelo = new MovimientosViewModel();
        if (!await CargarCuentasAsync(modelo)) return RedirectToAction(nameof(Login));

        modelo.CuentaActual = modelo.Cuentas.FirstOrDefault(c => c.Numero == cuenta) ?? modelo.Cuentas.FirstOrDefault();
        if (modelo.CuentaActual is null) return View(modelo);

        try
        {
            var movimientos = await servicio.ConsultarMovimientosAsync(modelo.CuentaActual.Numero, Token()!);
            modelo.Movimientos = CalcularSaldos(movimientos, modelo.CuentaActual.Saldo);
        }
        catch (HttpRequestException error)
        {
            if (Expirada(error))
            {
                HttpContext.Session.Clear();
                return RedirectToAction(nameof(Login));
            }
            modelo.Mensaje = "No se pudieron consultar los movimientos.";
            modelo.EsError = true;
        }
        return View(modelo);
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Registrar(string cuenta, string tipo, decimal importe)
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        if (!CuentaValida(cuenta) || tipo is not ("DEPOSITO" or "RETIRO") || !ImporteValido(importe))
        {
            TempData["Error"] = "Revise la cuenta y el importe ingresado con hasta dos decimales.";
            return RedirectToAction(nameof(Movimientos), new { cuenta });
        }

        try
        {
            var registrado = tipo == "DEPOSITO"
                ? await servicio.RegistrarDepositoAsync(cuenta, importe, Token()!)
                : await servicio.RegistrarRetiroAsync(cuenta, importe, Token()!);
            if (registrado)
                TempData["Mensaje"] = $"{(tipo == "DEPOSITO" ? "Depósito" : "Retiro")} de {importe:N2} registrado correctamente.";
            else
                TempData["Error"] = tipo == "DEPOSITO"
                    ? "Depósito rechazado. Revise cuenta e importe."
                    : "Retiro rechazado. Verifique saldo disponible y estado de la cuenta.";
        }
        catch (HttpRequestException error)
        {
            if (Expirada(error))
            {
                HttpContext.Session.Clear();
                return RedirectToAction(nameof(Login));
            }
            TempData["Error"] = "No se pudo registrar el movimiento.";
        }
        return RedirectToAction(nameof(Movimientos), new { cuenta });
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Transferir(string cuenta, string cuentaDestino, decimal importe)
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        if (!CuentaValida(cuenta) || !CuentaValida(cuentaDestino)
            || cuenta == cuentaDestino || !ImporteValido(importe))
        {
            TempData["Error"] = "Revise las cuentas de origen y destino y el importe ingresado.";
            return RedirectToAction(nameof(Movimientos), new { cuenta });
        }

        try
        {
            var registrada = await servicio.TransferirAsync(cuenta, cuentaDestino, importe, Guid.NewGuid(), Token()!);
            if (registrada)
                TempData["Mensaje"] = $"Transferencia de {importe:N2} hacia {cuentaDestino} registrada correctamente.";
            else
                TempData["Error"] = "Transferencia rechazada. Revise cuentas, moneda, saldo e importe.";
        }
        catch (HttpRequestException error)
        {
            if (Expirada(error))
            {
                HttpContext.Session.Clear();
                return RedirectToAction(nameof(Login));
            }
            TempData["Error"] = "No se pudo confirmar la transferencia. Inténtelo nuevamente.";
        }
        return RedirectToAction(nameof(Movimientos), new { cuenta });
    }

    [HttpGet]
    public async Task<IActionResult> Conversion()
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        var modelo = new ConversionViewModel();
        if (!await CargarCuentasAsync(modelo)) return RedirectToAction(nameof(Login));
        return View(modelo);
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Conversion(ConversionViewModel modelo)
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        if (!await CargarCuentasAsync(modelo)) return RedirectToAction(nameof(Login));

        if (modelo.Importe < 0m || modelo.Origen.Length != 3 || modelo.Destino.Length != 3)
        {
            modelo.Error = "Indique un importe válido y monedas de tres letras.";
            return View(modelo);
        }

        try
        {
            modelo.Resultado = await mashup.ConvertirAsync(Token()!, modelo.Importe, modelo.Origen, modelo.Destino);
        }
        catch (Exception e) when (e is HttpRequestException or TaskCanceledException or InvalidOperationException
                                       or ArgumentException or System.Text.Json.JsonException)
        {
            modelo.Error = e is HttpRequestException or TaskCanceledException
                ? "No se pudo contactar la API de divisas."
                : e.Message;
        }
        return View(modelo);
    }

    [HttpGet]
    public async Task<IActionResult> Perfil()
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        var modelo = new PerfilViewModel { Usuario = Usuario() };
        try
        {
            modelo.Perfil = await mashup.PerfilAsync(Token()!);
        }
        catch (Exception e) when (e is HttpRequestException or TaskCanceledException or InvalidOperationException
                                       or System.Text.Json.JsonException)
        {
            modelo.Error = e is HttpRequestException or TaskCanceledException
                ? "No se pudo contactar la API para consultar el perfil."
                : e.Message;
        }
        return View(modelo);
    }

    [AcceptVerbs("GET", "POST")]
    public async Task<IActionResult> Logout()
    {
        try
        {
            var token = Token();
            if (token is not null) await servicio.CerrarSesionAsync(token);
        }
        catch (HttpRequestException) { }
        HttpContext.Session.Clear();
        return RedirectToAction(nameof(Login), new { logout = 1 });
    }

    private async Task<bool> CargarCuentasAsync(MovimientosViewModel modelo)
    {
        try { modelo.Cuentas = await servicio.ConsultarCuentasAsync(Token()!); }
        catch (HttpRequestException error)
        {
            if (Expirada(error)) { HttpContext.Session.Clear(); return false; }
            modelo.Cuentas = [];
            modelo.Mensaje = "No se pudieron cargar las cuentas.";
            modelo.EsError = true;
        }
        return true;
    }

    private async Task<bool> CargarCuentasAsync(ConversionViewModel modelo)
    {
        try { modelo.Cuentas = await servicio.ConsultarCuentasAsync(Token()!); }
        catch (HttpRequestException error)
        {
            if (Expirada(error)) { HttpContext.Session.Clear(); return false; }
            modelo.Cuentas = [];
            modelo.Error = "No se pudieron cargar las cuentas.";
        }
        return true;
    }

    private static IReadOnlyList<MovimientoConSaldo> CalcularSaldos(
        IReadOnlyList<MovimientoDto> movimientos, decimal saldoActual)
    {
        var filas = new List<MovimientoConSaldo>(movimientos.Count);
        var saldo = saldoActual;
        foreach (var movimiento in movimientos)
        {
            filas.Add(new MovimientoConSaldo(movimiento, saldo));
            saldo -= movimiento.Accion.Equals("INGRESO", StringComparison.OrdinalIgnoreCase)
                ? movimiento.Importe
                : movimiento.Accion.Equals("SALIDA", StringComparison.OrdinalIgnoreCase)
                    ? -movimiento.Importe
                    : 0m;
        }
        return filas;
    }

    private static bool Expirada(HttpRequestException error) => error.StatusCode == System.Net.HttpStatusCode.Unauthorized;
    private static bool CuentaValida(string? cuenta) => cuenta is { Length: 8 } && cuenta.All(char.IsAsciiDigit);
    private static bool ImporteValido(decimal importe) => importe > 0m
        && importe <= 9_999_999_999.99m && decimal.Round(importe, 2) == importe;
}
