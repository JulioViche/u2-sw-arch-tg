using EurekaBank.Cliente.Servicios;
using EurekaBank.ClienteWeb.Modelos;
using Microsoft.AspNetCore.Mvc;

namespace EurekaBank.ClienteWeb.Controllers;

public sealed class CuentaController(IEurekaBankService servicio) : Controller
{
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
            var respuesta = await servicio.IniciarSesionAsync(modelo.Usuario, modelo.Contrasena);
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
    }

    [HttpGet]
    public async Task<IActionResult> Index()
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        var modelo = new CuentaViewModel
        {
            Usuario = HttpContext.Session.GetString("usuario")!,
            ClaveOperacion = Guid.NewGuid()
        };
        if (!await CargarCuentasAsync(modelo)) return RedirectToAction(nameof(Login));
        if (string.IsNullOrEmpty(modelo.Cuenta) && modelo.Cuentas.Count > 0)
        {
            modelo.Cuenta = modelo.Cuentas[0].Numero;
            modelo.CuentaDeposito = modelo.Cuentas[0].Numero;
            modelo.CuentaRetiro = modelo.Cuentas[0].Numero;
            modelo.CuentaOrigenTransferencia = modelo.Cuentas[0].Numero;
        }
        if (!string.IsNullOrEmpty(modelo.Cuenta))
        {
            try
            {
                modelo.Movimientos = await servicio.ConsultarMovimientosAsync(modelo.Cuenta, Token()!);
            }
            catch (HttpRequestException error)
            {
                if (Expirada(error)) { HttpContext.Session.Clear(); return RedirectToAction(nameof(Login)); }
            }
        }
        return View(modelo);
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Movimientos(CuentaViewModel modelo)
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        modelo.Usuario = HttpContext.Session.GetString("usuario")!;
        try
        {
            modelo.Movimientos = await servicio.ConsultarMovimientosAsync(modelo.Cuenta, Token()!);
            modelo.Mensaje = "Consulta completada.";
            modelo.EsError = false;
        }
        catch (HttpRequestException error)
        {
            if (Expirada(error)) { HttpContext.Session.Clear(); return RedirectToAction(nameof(Login)); }
            modelo.Mensaje = "No se pudieron consultar los movimientos.";
            modelo.EsError = true;
        }

        if (string.IsNullOrEmpty(modelo.CuentaDeposito)) modelo.CuentaDeposito = modelo.Cuenta;
        if (string.IsNullOrEmpty(modelo.CuentaRetiro)) modelo.CuentaRetiro = modelo.Cuenta;
        if (string.IsNullOrEmpty(modelo.CuentaOrigenTransferencia)) modelo.CuentaOrigenTransferencia = modelo.Cuenta;

        if (!await CargarCuentasAsync(modelo)) return RedirectToAction(nameof(Login));
        return View("Index", modelo);
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Depositar(CuentaViewModel modelo)
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        modelo.Usuario = HttpContext.Session.GetString("usuario")!;
        var cta = string.IsNullOrWhiteSpace(modelo.CuentaDeposito) ? modelo.Cuenta : modelo.CuentaDeposito.Trim();
        if (string.IsNullOrWhiteSpace(cta) || !ImporteValido(modelo.Importe))
        {
            modelo.Mensaje = "Revise la cuenta y el importe ingresado con hasta dos decimales.";
            modelo.EsError = true;
            if (!await CargarCuentasAsync(modelo)) return RedirectToAction(nameof(Login));
            return View("Index", modelo);
        }

        try
        {
            var registrado = await servicio.RegistrarDepositoAsync(cta, modelo.Importe, Token()!);
            modelo.Mensaje = registrado
                ? $"Depósito de {modelo.Importe:N2} registrado exitosamente en la cuenta {cta}."
                : "Depósito rechazado. Revise cuenta e importe.";
            modelo.EsError = !registrado;
            modelo.Cuenta = cta;
            modelo.CuentaDeposito = cta;
            modelo.CuentaRetiro = cta;
            modelo.CuentaOrigenTransferencia = cta;
            try
            {
                modelo.Movimientos = await servicio.ConsultarMovimientosAsync(cta, Token()!);
            }
            catch { }
        }
        catch (HttpRequestException error)
        {
            if (Expirada(error)) { HttpContext.Session.Clear(); return RedirectToAction(nameof(Login)); }
            modelo.Mensaje = "No se pudo registrar el depósito.";
            modelo.EsError = true;
        }

        if (!await CargarCuentasAsync(modelo)) return RedirectToAction(nameof(Login));
        return View("Index", modelo);
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Retirar(CuentaViewModel modelo)
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        modelo.Usuario = HttpContext.Session.GetString("usuario")!;
        var cta = string.IsNullOrWhiteSpace(modelo.CuentaRetiro) ? modelo.Cuenta : modelo.CuentaRetiro.Trim();
        if (string.IsNullOrWhiteSpace(cta) || !ImporteValido(modelo.ImporteRetiro))
        {
            modelo.Mensaje = "Revise la cuenta y el importe de retiro ingresado con hasta dos decimales.";
            modelo.EsError = true;
            if (!await CargarCuentasAsync(modelo)) return RedirectToAction(nameof(Login));
            return View("Index", modelo);
        }

        try
        {
            var registrado = await servicio.RegistrarRetiroAsync(cta, modelo.ImporteRetiro, Token()!);
            modelo.Mensaje = registrado
                ? $"Retiro de {modelo.ImporteRetiro:N2} registrado exitosamente en la cuenta {cta}."
                : "Retiro rechazado. Verifique saldo disponible y estado de la cuenta.";
            modelo.EsError = !registrado;
            modelo.Cuenta = cta;
            modelo.CuentaDeposito = cta;
            modelo.CuentaRetiro = cta;
            modelo.CuentaOrigenTransferencia = cta;
            try
            {
                modelo.Movimientos = await servicio.ConsultarMovimientosAsync(cta, Token()!);
            }
            catch { }
        }
        catch (HttpRequestException error)
        {
            if (Expirada(error)) { HttpContext.Session.Clear(); return RedirectToAction(nameof(Login)); }
            modelo.Mensaje = "No se pudo registrar el retiro.";
            modelo.EsError = true;
        }

        if (!await CargarCuentasAsync(modelo)) return RedirectToAction(nameof(Login));
        return View("Index", modelo);
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Transferir(CuentaViewModel modelo)
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        modelo.Usuario = HttpContext.Session.GetString("usuario")!;
        if (modelo.ClaveOperacion == Guid.Empty
            || !CuentaValida(modelo.CuentaOrigenTransferencia)
            || !CuentaValida(modelo.CuentaDestinoTransferencia)
            || modelo.CuentaOrigenTransferencia == modelo.CuentaDestinoTransferencia
            || !ImporteValido(modelo.ImporteTransferencia))
        {
            modelo.Mensaje = "Revise las cuentas y el importe ingresado.";
            modelo.EsError = true;
            if (!await CargarCuentasAsync(modelo)) return RedirectToAction(nameof(Login));
            return View("Index", modelo);
        }

        try
        {
            var registrada = await servicio.TransferirAsync(modelo.CuentaOrigenTransferencia,
                modelo.CuentaDestinoTransferencia, modelo.ImporteTransferencia, modelo.ClaveOperacion, Token()!);
            modelo.Mensaje = registrada
                ? $"Transferencia de {modelo.ImporteTransferencia:N2} desde {modelo.CuentaOrigenTransferencia} hacia {modelo.CuentaDestinoTransferencia} registrada exitosamente."
                : "Transferencia rechazada. Revise cuentas, moneda, saldo e importe.";
            modelo.EsError = !registrada;
            modelo.Cuenta = modelo.CuentaOrigenTransferencia;
            modelo.CuentaDeposito = modelo.CuentaOrigenTransferencia;
            modelo.CuentaRetiro = modelo.CuentaOrigenTransferencia;
            if (registrada)
            {
                modelo.ClaveOperacion = Guid.NewGuid();
                try
                {
                    modelo.Movimientos = await servicio.ConsultarMovimientosAsync(modelo.CuentaOrigenTransferencia, Token()!);
                }
                catch { }
            }
        }
        catch (HttpRequestException error)
        {
            if (Expirada(error)) { HttpContext.Session.Clear(); return RedirectToAction(nameof(Login)); }
            modelo.Mensaje = "No se confirmó el resultado. Reenvíe la misma solicitud para evitar duplicados.";
            modelo.EsError = true;
        }
        if (!await CargarCuentasAsync(modelo)) return RedirectToAction(nameof(Login));
        return View("Index", modelo);
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Logout()
    {
        try
        {
            var token = Token();
            if (token is not null) await servicio.CerrarSesionAsync(token);
        }
        catch (HttpRequestException) { }
        HttpContext.Session.Clear();
        return RedirectToAction(nameof(Login));
    }

    [HttpGet]
    public IActionResult Conversion()
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        ViewBag.Usuario = HttpContext.Session.GetString("usuario");
        ViewBag.Origen = "USD";
        ViewBag.Destino = "EUR";
        ViewBag.Monto = "100.00";
        return View();
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Conversion(string origen, string destino, string monto)
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        ViewBag.Usuario = HttpContext.Session.GetString("usuario");
        ViewBag.Origen = origen;
        ViewBag.Destino = destino;
        ViewBag.Monto = monto;
        try
        {
            var val = decimal.Parse((monto ?? "0").Trim().Replace(',', '.'), System.Globalization.CultureInfo.InvariantCulture);
            ViewBag.Resultado = await servicio.ConvertirMonedaAsync(origen, destino, val, Token()!);
        }
        catch (HttpRequestException ex) when (Expirada(ex)) { HttpContext.Session.Clear(); return RedirectToAction(nameof(Login)); }
        catch (Exception ex) { ViewBag.Error = true; ViewBag.Mensaje = ex.Message; }
        return View();
    }

    [HttpGet]
    public async Task<IActionResult> PagosQr()
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        await CargarDatosQrAsync();
        return View();
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> PagosQr(string cuentaOrigen, string tokenQr, string importe, string? claveIdempotencia)
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        try
        {
            var val = decimal.Parse((importe ?? "0").Trim().Replace(',', '.'), System.Globalization.CultureInfo.InvariantCulture);
            var idemp = string.IsNullOrWhiteSpace(claveIdempotencia) ? Guid.NewGuid().ToString() : claveIdempotencia;
            var pago = await servicio.PagarConQrAsync(cuentaOrigen, tokenQr, val, idemp, Token()!);
            ViewBag.Mensaje = $"Pago QR registrado con referencia {pago.Referencia}.";
        }
        catch (HttpRequestException ex) when (Expirada(ex)) { HttpContext.Session.Clear(); return RedirectToAction(nameof(Login)); }
        catch (Exception ex) { ViewBag.Error = true; ViewBag.Mensaje = ex.Message; }
        await CargarDatosQrAsync();
        return View();
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> AnularPagoQr(string referencia)
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        try
        {
            var ok = await servicio.AnularPagoQrAsync(referencia, Token()!);
            TempData["EsError"] = !ok;
            TempData["Mensaje"] = ok ? $"Pago {referencia} anulado." : "No se pudo anular el pago QR.";
        }
        catch (HttpRequestException ex) when (Expirada(ex)) { HttpContext.Session.Clear(); return RedirectToAction(nameof(Login)); }
        catch (Exception ex) { TempData["EsError"] = true; TempData["Mensaje"] = ex.Message; }
        return RedirectToAction(nameof(PagosQr));
    }

    [HttpGet]
    public async Task<IActionResult> QrImagen(string tokenQr)
    {
        if (!ExigirSesion() || string.IsNullOrWhiteSpace(tokenQr)) return Unauthorized();
        var b64 = await servicio.GenerarQrBase64Async(tokenQr, Token()!);
        return File(Convert.FromBase64String(b64), "image/png");
    }

    [HttpGet]
    public async Task<IActionResult> Agencias()
    {
        if (!ExigirSesion()) return RedirectToAction(nameof(Login));
        ViewBag.Usuario = HttpContext.Session.GetString("usuario");
        try
        {
            ViewBag.Agencias = await servicio.ListarAgenciasAsync(Token()!);
        }
        catch (HttpRequestException ex) when (Expirada(ex)) { HttpContext.Session.Clear(); return RedirectToAction(nameof(Login)); }
        catch (Exception ex)
        {
            ViewBag.Error = true;
            ViewBag.Mensaje = ex.Message;
            ViewBag.Agencias = Array.Empty<EurekaBank.Cliente.Modelos.AgenciaDto>();
        }
        return View();
    }

    private async Task CargarDatosQrAsync()
    {
        var token = Token()!;
        ViewBag.Usuario = HttpContext.Session.GetString("usuario");
        ViewBag.ClaveIdempotencia = Guid.NewGuid().ToString();
        ViewBag.Mensaje ??= TempData["Mensaje"] as string;
        ViewBag.Error ??= TempData["EsError"] as bool? ?? false;
        try
        {
            ViewBag.Cuentas = await servicio.ConsultarCuentasAsync(token);
            ViewBag.Establecimientos = await servicio.ListarEstablecimientosAsync(token);
            ViewBag.Pagos = await servicio.ListarPagosQrAsync(token);
        }
        catch (Exception ex)
        {
            ViewBag.Error = true;
            ViewBag.Mensaje = ex.Message;
            ViewBag.Cuentas ??= Array.Empty<EurekaBank.Cliente.Modelos.CuentaDto>();
            ViewBag.Establecimientos ??= Array.Empty<EurekaBank.Cliente.Modelos.EstablecimientoDto>();
            ViewBag.Pagos ??= Array.Empty<EurekaBank.Cliente.Modelos.PagoQrDto>();
        }
    }

    private bool ExigirSesion() => HttpContext.Session.GetString("usuario") is not null
        && HttpContext.Session.GetString("token") is not null;
    private async Task<bool> CargarCuentasAsync(CuentaViewModel modelo)
    {
        try { modelo.Cuentas = await servicio.ConsultarCuentasAsync(Token()!); }
        catch (HttpRequestException error)
        {
            if (Expirada(error)) { HttpContext.Session.Clear(); return false; }
            modelo.Cuentas = [];
            modelo.Mensaje ??= "No se pudieron cargar las cuentas.";
            modelo.EsError = true;
        }
        return true;
    }
    private static bool Expirada(HttpRequestException error) => error.StatusCode == System.Net.HttpStatusCode.Unauthorized;
    private string? Token() => HttpContext.Session.GetString("token");
    private static bool CuentaValida(string? cuenta) => cuenta is { Length: 8 } && cuenta.All(char.IsAsciiDigit);
    private static bool ImporteValido(decimal importe) => importe > 0m
        && importe <= 9_999_999_999.99m && decimal.Round(importe, 2) == importe;
}
