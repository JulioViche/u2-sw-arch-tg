using ec.edu.monster.Modelos;
using ec.edu.monster.Servicios;
using Microsoft.AspNetCore.Mvc;
using ec.edu.monster.Vistas;

namespace ec.edu.monster.Controladores;

public sealed class HomeController(IEurekaSoapClient servicio) : Controller
{
    private const string ClaveUsuario = "eureka.usuario";
    private const string ClaveCuenta = "eureka.cuenta";
    private const string ClaveToken = "eureka.token";
    private const string ClaveRol = "eureka.rol";
    private readonly IEurekaSoapClient _servicio = servicio;

    [HttpGet]
    public async Task<IActionResult> Index()
    {
        var modelo = new InicioViewModel
        {
            Usuario = HttpContext.Session.GetString(ClaveUsuario),
            Cuenta = HttpContext.Session.GetString(ClaveCuenta) ?? "",
            CuentaDeposito = TempData["CuentaDeposito"] as string ?? HttpContext.Session.GetString(ClaveCuenta) ?? "",
            CuentaRetiro = TempData["CuentaRetiro"] as string ?? HttpContext.Session.GetString(ClaveCuenta) ?? "",
            CuentaOrigen = TempData["CuentaOrigen"] as string ?? HttpContext.Session.GetString(ClaveCuenta) ?? "",
            CuentaDestino = TempData["CuentaDestino"] as string ?? "",
            ClaveOperacion = TempData["ClaveOperacion"] as string ?? Guid.NewGuid().ToString(),
            Mensaje = TempData["Mensaje"] as string,
            EsError = TempData["EsError"] as bool? ?? false
        };

        if (!string.IsNullOrEmpty(modelo.Usuario))
        {
            var token = HttpContext.Session.GetString(ClaveToken);
            if (token is not null)
            {
                try
                {
                    modelo.Cuentas = await _servicio.TraerCuentasAsync(token);
                    if (string.IsNullOrEmpty(modelo.Cuenta) && modelo.Cuentas.Count > 0)
                    {
                        modelo = new InicioViewModel
                        {
                            Usuario = modelo.Usuario,
                            Cuenta = modelo.Cuentas[0].Numero,
                            CuentaDeposito = modelo.Cuentas[0].Numero,
                            CuentaRetiro = modelo.Cuentas[0].Numero,
                            CuentaOrigen = modelo.Cuentas[0].Numero,
                            CuentaDestino = modelo.CuentaDestino,
                            Cuentas = modelo.Cuentas,
                            ClaveOperacion = modelo.ClaveOperacion,
                            Mensaje = modelo.Mensaje,
                            EsError = modelo.EsError
                        };
                        HttpContext.Session.SetString(ClaveCuenta, modelo.Cuenta);
                    }
                }
                catch (Exception error)
                {
                    if (Expirada(error)) { HttpContext.Session.Clear(); return RedirectToAction(nameof(Index)); }
                    modelo.Mensaje ??= $"No se pudieron consultar las cuentas: {error.Message}";
                    modelo.EsError = true;
                }

                if (!string.IsNullOrEmpty(modelo.Cuenta))
                {
                    try
                    {
                        modelo.Movimientos = await _servicio.TraerMovimientosAsync(token, modelo.Cuenta);
                        modelo.Saldo = modelo.Movimientos.Sum(m =>
                            m.Accion.Equals("SALIDA", StringComparison.OrdinalIgnoreCase) ? -m.Importe : m.Importe);
                    }
                    catch (Exception error)
                    {
                        if (Expirada(error)) { HttpContext.Session.Clear(); return RedirectToAction(nameof(Index)); }
                        modelo.Mensaje ??= $"No se pudieron actualizar los movimientos: {error.Message}";
                        modelo.EsError = true;
                    }
                }
            }
        }
        return View(modelo);
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Login(string usuario, string contrasena)
    {
        if (string.IsNullOrWhiteSpace(usuario) || string.IsNullOrEmpty(contrasena))
        {
            TempData["Mensaje"] = "Ingrese usuario y contraseña.";
            TempData["EsError"] = true;
            return RedirectToAction(nameof(Index));
        }
        try
        {
            var token = await _servicio.CrearSesionAsync(usuario, contrasena);
            if (!string.IsNullOrWhiteSpace(token))
            {
                HttpContext.Session.SetString(ClaveUsuario, usuario.Trim());
                HttpContext.Session.SetString(ClaveToken, token);
                // El rol decide si se muestran las páginas de administración (el servidor vuelve a exigirlo).
                try { HttpContext.Session.SetString(ClaveRol, (await _servicio.ObtenerPerfilAsync(token)).Rol); }
                catch (InvalidOperationException) { HttpContext.Session.SetString(ClaveRol, "CLIENTE"); }
                return RedirectToAction(nameof(Index));
            }
            TempData["Mensaje"] = "Usuario o contraseña incorrectos.";
        }
        catch (Exception error) when (error is HttpRequestException or OperationCanceledException) { TempData["Mensaje"] = "No se pudo conectar con el servidor. Verifique que esté en ejecución."; }
        catch (Exception error) { TempData["Mensaje"] = $"No se pudo iniciar sesión: {error.Message}"; }
        TempData["EsError"] = true;
        return RedirectToAction(nameof(Index));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public IActionResult Movimientos(string cuenta)
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        if (string.IsNullOrWhiteSpace(cuenta) || cuenta.Trim().Length > 8)
        {
            TempData["Mensaje"] = "Ingrese una cuenta válida.";
            TempData["EsError"] = true;
            return RedirectToAction(nameof(Index));
        }
        var cta = cuenta.Trim();
        HttpContext.Session.SetString(ClaveCuenta, cta);
        TempData["CuentaDeposito"] = cta;
        TempData["CuentaRetiro"] = cta;
        TempData["CuentaOrigen"] = cta;
        TempData["Mensaje"] = "Consulta completada.";
        return RedirectToAction(nameof(Index));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Deposito(string cuenta, decimal importe)
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        var cta = string.IsNullOrWhiteSpace(cuenta) ? HttpContext.Session.GetString(ClaveCuenta) : cuenta.Trim();
        if (string.IsNullOrWhiteSpace(cta) || cta.Length > 8)
        {
            TempData["Mensaje"] = "Seleccione una cuenta válida de hasta 8 caracteres.";
            TempData["EsError"] = true;
            return RedirectToAction(nameof(Index));
        }
        if (importe <= 0 || decimal.Round(importe, 2) != importe)
        {
            TempData["Mensaje"] = "El importe debe ser positivo y tener hasta dos decimales.";
            TempData["EsError"] = true;
            TempData["CuentaDeposito"] = cta;
            return RedirectToAction(nameof(Index));
        }
        try
        {
            var token = HttpContext.Session.GetString(ClaveToken)!;
            var registrado = await _servicio.RegistrarDepositoAsync(token, cta, importe) == 1;
            TempData["Mensaje"] = registrado
                ? $"Depósito de {importe:N2} registrado exitosamente en la cuenta {cta}."
                : "No se pudo registrar el depósito. Revise que la cuenta esté activa.";
            TempData["EsError"] = !registrado;
            HttpContext.Session.SetString(ClaveCuenta, cta);
            TempData["CuentaDeposito"] = cta;
            TempData["CuentaRetiro"] = cta;
            TempData["CuentaOrigen"] = cta;
        }
        catch (Exception error)
        {
            if (Expirada(error)) { HttpContext.Session.Clear(); return RedirectToAction(nameof(Index)); }
            TempData["Mensaje"] = $"No se pudo confirmar el depósito: {error.Message}";
            TempData["EsError"] = true;
            TempData["CuentaDeposito"] = cta;
        }
        return RedirectToAction(nameof(Index));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Retiro(string cuenta, decimal importe)
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        var cta = string.IsNullOrWhiteSpace(cuenta) ? HttpContext.Session.GetString(ClaveCuenta) : cuenta.Trim();
        if (string.IsNullOrWhiteSpace(cta) || cta.Length > 8)
        {
            TempData["Mensaje"] = "Seleccione una cuenta válida de hasta 8 caracteres.";
            TempData["EsError"] = true;
            return RedirectToAction(nameof(Index));
        }
        if (importe <= 0 || decimal.Round(importe, 2) != importe)
        {
            TempData["Mensaje"] = "El importe debe ser positivo y tener hasta dos decimales.";
            TempData["EsError"] = true;
            TempData["CuentaRetiro"] = cta;
            return RedirectToAction(nameof(Index));
        }
        try
        {
            var token = HttpContext.Session.GetString(ClaveToken)!;
            var registrado = await _servicio.RegistrarRetiroAsync(token, cta, importe) == 1;
            TempData["Mensaje"] = registrado
                ? $"Retiro de {importe:N2} registrado exitosamente en la cuenta {cta}."
                : "No se pudo registrar el retiro. Verifique saldo disponible y estado de la cuenta.";
            TempData["EsError"] = !registrado;
            HttpContext.Session.SetString(ClaveCuenta, cta);
            TempData["CuentaDeposito"] = cta;
            TempData["CuentaRetiro"] = cta;
            TempData["CuentaOrigen"] = cta;
        }
        catch (Exception error)
        {
            if (Expirada(error)) { HttpContext.Session.Clear(); return RedirectToAction(nameof(Index)); }
            TempData["Mensaje"] = $"No se pudo confirmar el retiro: {error.Message}";
            TempData["EsError"] = true;
            TempData["CuentaRetiro"] = cta;
        }
        return RedirectToAction(nameof(Index));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Transferencia(string cuentaOrigen, string cuentaDestino, decimal importe, string claveOperacion)
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        if (!Guid.TryParse(claveOperacion, out var clave) || clave == Guid.Empty
            || !CuentaValida(cuentaOrigen) || !CuentaValida(cuentaDestino) || cuentaOrigen == cuentaDestino
            || importe <= 0 || importe > 9_999_999_999.99m || decimal.Round(importe, 2) != importe)
        {
            TempData["Mensaje"] = "Revise las cuentas y el importe ingresado.";
            TempData["EsError"] = true;
            TempData["ClaveOperacion"] = claveOperacion;
            TempData["CuentaOrigen"] = cuentaOrigen;
            TempData["CuentaDestino"] = cuentaDestino;
            return RedirectToAction(nameof(Index));
        }
        try
        {
            var token = HttpContext.Session.GetString(ClaveToken)!;
            var registrada = await _servicio.TransferirAsync(token, cuentaOrigen.Trim(), cuentaDestino.Trim(), importe, clave) == 1;
            TempData["Mensaje"] = registrada
                ? $"Transferencia de {importe:N2} desde {cuentaOrigen.Trim()} hacia {cuentaDestino.Trim()} registrada exitosamente."
                : "Transferencia rechazada. Verifique que la cuenta de destino exista, esté activa, sea de la misma moneda y que tenga saldo suficiente.";
            TempData["EsError"] = !registrada;
            HttpContext.Session.SetString(ClaveCuenta, cuentaOrigen.Trim());
            TempData["CuentaDeposito"] = cuentaOrigen.Trim();
            TempData["CuentaRetiro"] = cuentaOrigen.Trim();
            TempData["CuentaOrigen"] = cuentaOrigen.Trim();
            TempData["CuentaDestino"] = cuentaDestino.Trim();
            TempData["ClaveOperacion"] = registrada ? Guid.NewGuid().ToString() : clave.ToString();
        }
        catch (Exception error)
        {
            if (Expirada(error)) { HttpContext.Session.Clear(); return RedirectToAction(nameof(Index)); }
            TempData["Mensaje"] = $"No se confirmó. Reenvíe la misma solicitud. {error.Message}";
            TempData["EsError"] = true;
            TempData["ClaveOperacion"] = clave.ToString();
            TempData["CuentaOrigen"] = cuentaOrigen;
            TempData["CuentaDestino"] = cuentaDestino;
        }
        return RedirectToAction(nameof(Index));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Logout()
    {
        var token = HttpContext.Session.GetString(ClaveToken);
        try { if (token is not null) await _servicio.CerrarSesionAsync(token); }
        catch { }
        HttpContext.Session.Clear();
        TempData["Mensaje"] = "Sesión cerrada.";
        return RedirectToAction(nameof(Index));
    }

    [HttpGet]
    public IActionResult Conversion()
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        ViewBag.Usuario = HttpContext.Session.GetString(ClaveUsuario);
        ViewBag.Origen = "USD";
        ViewBag.Destino = "EUR";
        ViewBag.Monto = "100.00";
        return View();
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Conversion(string origen, string destino, string monto)
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        ViewBag.Usuario = HttpContext.Session.GetString(ClaveUsuario);
        ViewBag.Origen = origen;
        ViewBag.Destino = destino;
        ViewBag.Monto = monto;
        try
        {
            var token = HttpContext.Session.GetString(ClaveToken)!;
            var val = decimal.Parse((monto ?? "0").Trim().Replace(',', '.'), System.Globalization.CultureInfo.InvariantCulture);
            ViewBag.Resultado = await _servicio.ConvertirMonedaAsync(token, origen, destino, val);
        }
        catch (Exception ex)
        {
            if (Expirada(ex)) { HttpContext.Session.Clear(); return RedirigirSinSesion(); }
            ViewBag.Error = true;
            ViewBag.Mensaje = ex.Message;
        }
        return View();
    }

    [HttpGet]
    public async Task<IActionResult> PagosQr()
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        await CargarDatosQrAsync();
        return View();
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> PagosQr(string cuentaOrigen, string tokenQr, string importe, string? claveIdempotencia)
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        var token = HttpContext.Session.GetString(ClaveToken)!;
        try
        {
            var val = decimal.Parse((importe ?? "0").Trim().Replace(',', '.'), System.Globalization.CultureInfo.InvariantCulture);
            var idemp = string.IsNullOrWhiteSpace(claveIdempotencia) ? Guid.NewGuid().ToString() : claveIdempotencia;
            var pago = await _servicio.PagarConQrAsync(token, cuentaOrigen, tokenQr, val, idemp);
            TempData["Mensaje"] = $"Pago QR registrado con referencia {pago.Referencia}.";
            return RedirectToAction(nameof(Comprobante), new { referencia = pago.Referencia });
        }
        catch (Exception ex)
        {
            if (Expirada(ex)) { HttpContext.Session.Clear(); return RedirigirSinSesion(); }
            ViewBag.Error = true;
            ViewBag.Mensaje = ex.Message;
        }
        await CargarDatosQrAsync();
        return View();
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> AnularPagoQr(string referencia)
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        var token = HttpContext.Session.GetString(ClaveToken)!;
        try
        {
            var ok = await _servicio.AnularPagoQrAsync(token, referencia) == 1;
            TempData["EsError"] = !ok;
            TempData["Mensaje"] = ok ? $"Pago {referencia} anulado." : "No se pudo anular el pago QR.";
        }
        catch (Exception ex)
        {
            if (Expirada(ex)) { HttpContext.Session.Clear(); return RedirigirSinSesion(); }
            TempData["EsError"] = true;
            TempData["Mensaje"] = ex.Message;
        }
        return RedirectToAction(nameof(PagosQr));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    [RequestSizeLimit(6 * 1024 * 1024)]
    public async Task<IActionResult> LeerQrImagen(IFormFile? imagen)
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        var token = HttpContext.Session.GetString(ClaveToken)!;
        try
        {
            if (imagen is null || imagen.Length == 0) throw new ArgumentException("Seleccione una imagen con el código QR.");
            using var memoria = new MemoryStream();
            await imagen.CopyToAsync(memoria);
            var tokenLeido = await _servicio.LeerQrAsync(token, Convert.ToBase64String(memoria.ToArray()));
            ViewBag.TokenLeido = tokenLeido;
            ViewBag.Mensaje = "QR leído por el servidor. Ingresa el importe y confirma.";
        }
        catch (Exception ex)
        {
            if (Expirada(ex)) { HttpContext.Session.Clear(); return RedirigirSinSesion(); }
            ViewBag.Error = true;
            ViewBag.Mensaje = ex.Message;
        }
        await CargarDatosQrAsync();
        return View(nameof(PagosQr));
    }

    [HttpGet]
    public async Task<IActionResult> QrImagen(string tokenQr, bool descargar = false, string? nombre = null)
    {
        if (!TieneSesion() || string.IsNullOrWhiteSpace(tokenQr)) return Unauthorized();
        var token = HttpContext.Session.GetString(ClaveToken)!;
        var b64 = await _servicio.GenerarQrBase64Async(token, tokenQr);
        var png = Convert.FromBase64String(b64);
        // ?descargar=true: mismo PNG del servidor, como adjunto (Content-Disposition: attachment).
        return descargar ? File(png, "image/png", ArchivoQr.Nombre(nombre, tokenQr)) : File(png, "image/png");
    }

    [HttpGet]
    public async Task<IActionResult> Agencias()
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        ViewBag.Usuario = HttpContext.Session.GetString(ClaveUsuario);
        var token = HttpContext.Session.GetString(ClaveToken)!;
        try
        {
            ViewBag.Agencias = await _servicio.ListarAgenciasAsync(token);
        }
        catch (Exception ex)
        {
            if (Expirada(ex)) { HttpContext.Session.Clear(); return RedirigirSinSesion(); }
            ViewBag.Error = true;
            ViewBag.Mensaje = ex.Message;
            ViewBag.Agencias = Array.Empty<Agencia>();
        }
        return View();
    }

    [HttpGet]
    public async Task<IActionResult> Comprobante(string referencia)
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        try
        {
            ViewBag.Mensaje = TempData["Mensaje"] as string;
            return View(await _servicio.ObtenerComprobanteQrAsync(Token(), referencia ?? ""));
        }
        catch (Exception ex)
        {
            if (Expirada(ex)) { HttpContext.Session.Clear(); return RedirigirSinSesion(); }
            TempData["EsError"] = true;
            TempData["Mensaje"] = ex.Message;
            return RedirectToAction(nameof(PagosQr));
        }
    }

    [HttpGet]
    public async Task<IActionResult> Perfil()
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        try
        {
            var perfil = await _servicio.ObtenerPerfilAsync(Token());
            HttpContext.Session.SetString(ClaveRol, perfil.Rol);
            return View(perfil);
        }
        catch (Exception ex)
        {
            if (Expirada(ex)) { HttpContext.Session.Clear(); return RedirigirSinSesion(); }
            ViewBag.Error = true; ViewBag.Mensaje = ex.Message;
            return View((Perfil?)null);
        }
    }

    [HttpGet]
    public async Task<IActionResult> AdminQr()
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        if (!EsAdmin()) return RedirectToAction(nameof(Index));
        ViewBag.Mensaje ??= TempData["Mensaje"] as string;
        ViewBag.Error ??= TempData["EsError"] as bool? ?? false;
        try
        {
            ViewBag.Codigos = await _servicio.ListarCodigosQrAsync(Token());
            ViewBag.Establecimientos = await _servicio.ListarEstablecimientosAsync(Token());
        }
        catch (Exception ex)
        {
            if (Expirada(ex)) { HttpContext.Session.Clear(); return RedirigirSinSesion(); }
            ViewBag.Error = true; ViewBag.Mensaje = ex.Message;
            ViewBag.Codigos ??= Array.Empty<CodigoQrEmitido>();
            ViewBag.Establecimientos ??= Array.Empty<Establecimiento>();
        }
        return View(nameof(AdminQr));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> RegistrarComercio(string nombre, string ruc, string direccion, string? telefono, string? correo, string cuentaReceptora)
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        try
        {
            var comercio = await _servicio.RegistrarEstablecimientoAsync(Token(), nombre?.Trim() ?? "", ruc?.Trim() ?? "",
                direccion?.Trim() ?? "", telefono?.Trim(), correo?.Trim(), cuentaReceptora?.Trim() ?? "");
            TempData["Mensaje"] = $"Comercio {comercio.Nombre} registrado con su primer QR activo.";
        }
        catch (Exception ex)
        {
            if (Expirada(ex)) { HttpContext.Session.Clear(); return RedirigirSinSesion(); }
            TempData["EsError"] = true; TempData["Mensaje"] = ex.Message;
        }
        return RedirectToAction(nameof(AdminQr));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> EmitirQr(int idEstablecimiento)
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        try
        {
            var qr = await _servicio.EmitirCodigoQrAsync(Token(), idEstablecimiento);
            TempData["Mensaje"] = $"Nuevo QR emitido para {qr.Establecimiento}. El anterior quedó INACTIVO.";
        }
        catch (Exception ex)
        {
            if (Expirada(ex)) { HttpContext.Session.Clear(); return RedirigirSinSesion(); }
            TempData["EsError"] = true; TempData["Mensaje"] = ex.Message;
        }
        return RedirectToAction(nameof(AdminQr));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> CrearCobro(int idEstablecimiento, string importe)
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        try
        {
            var val = decimal.Parse((importe ?? "0").Trim().Replace(',', '.'), System.Globalization.CultureInfo.InvariantCulture);
            ViewBag.Cobro = await _servicio.CrearSolicitudPagoAsync(Token(), idEstablecimiento, val);
            ViewBag.Mensaje = "Cobro generado: el cliente debe escanearlo antes de que venza.";
        }
        catch (Exception ex)
        {
            if (Expirada(ex)) { HttpContext.Session.Clear(); return RedirigirSinSesion(); }
            ViewBag.Error = true; ViewBag.Mensaje = ex.Message;
        }
        return await AdminQr();
    }

    /// <summary>JSON para la página de pago: datos e importe fijo de un cobro QR.</summary>
    [HttpGet]
    public async Task<IActionResult> ResolverCobro(string token)
    {
        if (!TieneSesion()) return Unauthorized();
        if (!SolicitudPago.EsToken(token)) return NotFound();
        try { return Json(await _servicio.ResolverSolicitudPagoAsync(Token(), token)); }
        catch (Exception ex) when (Expirada(ex)) { return Unauthorized(); }
        catch (InvalidOperationException ex) { return NotFound(new { error = ex.Message }); }
    }

    [HttpGet]
    public async Task<IActionResult> Clientes(string? filtro, string? codigo)
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        if (!EsAdmin()) return RedirectToAction(nameof(Index));
        ViewBag.Mensaje ??= TempData["Mensaje"] as string;
        ViewBag.Error ??= TempData["EsError"] as bool? ?? false;
        ViewBag.Filtro = filtro;
        try
        {
            ViewBag.Clientes = await _servicio.ListarClientesAsync(Token(), filtro);
            if (!string.IsNullOrWhiteSpace(codigo)) ViewBag.Detalle = await _servicio.ObtenerClienteAsync(Token(), codigo);
        }
        catch (Exception ex)
        {
            if (Expirada(ex)) { HttpContext.Session.Clear(); return RedirigirSinSesion(); }
            ViewBag.Error = true; ViewBag.Mensaje = ex.Message;
            ViewBag.Clientes ??= Array.Empty<ClienteResumen>();
        }
        return View(nameof(Clientes));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> RegistrarCliente(NuevoCliente solicitud)
    {
        if (!TieneSesion()) return RedirigirSinSesion();
        try
        {
            var r = await _servicio.RegistrarClienteAsync(Token(), solicitud);
            TempData["Mensaje"] = $"Cliente {r.Codigo} ({r.NombreCompleto}) registrado con la cuenta {r.Cuenta} y el usuario {r.Usuario}.";
            return RedirectToAction(nameof(Clientes), new { codigo = r.Codigo });
        }
        catch (Exception ex)
        {
            if (Expirada(ex)) { HttpContext.Session.Clear(); return RedirigirSinSesion(); }
            ViewBag.Error = true; ViewBag.Mensaje = ex.Message; ViewBag.Registro = solicitud;
        }
        return await Clientes(null, null);
    }

    private string Token() => HttpContext.Session.GetString(ClaveToken)!;
    private bool EsAdmin() => HttpContext.Session.GetString(ClaveRol) == "ADMIN";

    private async Task CargarDatosQrAsync()
    {
        var token = HttpContext.Session.GetString(ClaveToken)!;
        ViewBag.Usuario = HttpContext.Session.GetString(ClaveUsuario);
        ViewBag.ClaveIdempotencia = Guid.NewGuid().ToString();
        ViewBag.Mensaje ??= TempData["Mensaje"] as string;
        ViewBag.Error ??= TempData["EsError"] as bool? ?? false;
        try
        {
            ViewBag.Cuentas = await _servicio.TraerCuentasAsync(token);
            ViewBag.Establecimientos = await _servicio.ListarEstablecimientosAsync(token);
            ViewBag.Pagos = await _servicio.ListarPagosQrAsync(token);
        }
        catch (Exception ex)
        {
            ViewBag.Error = true;
            ViewBag.Mensaje = ex.Message;
            ViewBag.Cuentas ??= Array.Empty<Cuenta>();
            ViewBag.Establecimientos ??= Array.Empty<Establecimiento>();
            ViewBag.Pagos ??= Array.Empty<PagoQr>();
        }
    }

    private bool TieneSesion() => !string.IsNullOrEmpty(HttpContext.Session.GetString(ClaveUsuario))
        && !string.IsNullOrEmpty(HttpContext.Session.GetString(ClaveToken));
    private static bool Expirada(Exception error) =>
        error.ToString().Contains("Token ausente, inválido o caducado", StringComparison.OrdinalIgnoreCase);
    private static bool CuentaValida(string? cuenta) => cuenta is { Length: 8 } && cuenta.All(char.IsAsciiDigit);

    private IActionResult RedirigirSinSesion()
    {
        TempData["Mensaje"] = "Inicie sesión primero.";
        TempData["EsError"] = true;
        return RedirectToAction(nameof(Index));
    }
}
