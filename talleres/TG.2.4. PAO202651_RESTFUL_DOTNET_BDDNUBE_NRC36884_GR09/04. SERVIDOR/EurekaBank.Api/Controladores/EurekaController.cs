using EurekaBank.Api.Modelos;
using EurekaBank.Api.Servicios;
using Microsoft.AspNetCore.Mvc;

namespace EurekaBank.Api.Controladores;

[ApiController]
[Route("api/eureka")]
public sealed class EurekaController(IEurekaBankService servicio) : ControllerBase
{
    [HttpPost("login")]
    public async Task<ActionResult<LoginResponse>> IniciarSesion(
        [FromBody] LoginRequest request,
        CancellationToken cancellationToken)
    {
        return Ok(await servicio.IniciarSesionAsync(request.Usuario, request.Contrasena, cancellationToken));
    }

    [HttpGet("cuentas")]
    public async Task<ActionResult<IReadOnlyList<CuentaResponse>>> ConsultarCuentas(
        [FromHeader(Name = "Authorization")] string? authorization,
        CancellationToken cancellationToken)
    {
        var cuentas = await servicio.ConsultarCuentasAsync(ExtraerToken(authorization), cancellationToken);
        return cuentas is null ? Unauthorized() : Ok(cuentas);
    }

    [HttpGet("movimientos")]
    public async Task<ActionResult<IReadOnlyList<MovimientoResponse>>> ConsultarMovimientos(
        [FromHeader(Name = "Authorization")] string? authorization,
        [FromQuery] string? cuenta,
        CancellationToken cancellationToken)
    {
        var movimientos = await servicio.ConsultarMovimientosAsync(ExtraerToken(authorization), cuenta ?? string.Empty, cancellationToken);
        if (movimientos is null) return Unauthorized();
        return Ok(movimientos);
    }

    [HttpPost("depositos")]
    public async Task<ActionResult<DepositoResponse>> RegistrarDeposito(
        [FromHeader(Name = "Authorization")] string? authorization,
        [FromBody] DepositoRequest request,
        CancellationToken cancellationToken)
    {
        var registrado = await servicio.RegistrarDepositoAsync(ExtraerToken(authorization), request.Cuenta, request.Importe, cancellationToken);
        if (registrado is null) return Unauthorized();
        return Ok(new DepositoResponse(registrado.Value));
    }

    
    [HttpPost("retiros")]
    public async Task<ActionResult<RetiroResponse>> RegistrarRetiro(
        [FromHeader(Name = "Authorization")] string? authorization,
        [FromBody] RetiroRequest request,
        CancellationToken cancellationToken)
    {
        var registrado = await servicio.RegistrarRetiroAsync(ExtraerToken(authorization), request.Cuenta, request.Importe, cancellationToken);
        if (registrado is null) return Unauthorized();
        return Ok(new RetiroResponse(registrado.Value));
    }

    [HttpPost("transferencias")]
    public async Task<ActionResult<TransferenciaResponse>> Transferir(
        [FromHeader(Name = "Authorization")] string? authorization,
        [FromBody] TransferenciaRequest request,
        CancellationToken cancellationToken)
    {
        var respuesta = await servicio.TransferirAsync(ExtraerToken(authorization), request, cancellationToken);
        return respuesta is null ? Unauthorized() : Ok(respuesta);
    }

    [HttpPost("logout")]
    public IActionResult CerrarSesion([FromHeader(Name = "Authorization")] string? authorization)
    {
        servicio.CerrarSesion(ExtraerToken(authorization));
        return NoContent();
    }

    [HttpGet("conversion")]
    public async Task<ActionResult<TasaCambioResponse>> ConvertirMoneda(
        [FromHeader(Name = "Authorization")] string? authorization,
        [FromQuery] string origen,
        [FromQuery] string destino,
        [FromQuery] decimal monto,
        CancellationToken cancellationToken)
    {
        try
        {
            var res = await servicio.ConvertirMonedaAsync(ExtraerToken(authorization), origen, destino, monto, cancellationToken);
            return res is null ? Unauthorized() : Ok(res);
        }
        catch (ArgumentException ex) { return BadRequest(new { error = ex.Message }); }
    }

    [HttpGet("agencias")]
    public async Task<ActionResult<IReadOnlyList<AgenciaResponse>>> ListarAgencias(
        [FromHeader(Name = "Authorization")] string? authorization,
        CancellationToken cancellationToken)
    {
        var res = await servicio.ListarAgenciasAsync(ExtraerToken(authorization), cancellationToken);
        return res is null ? Unauthorized() : Ok(res);
    }

    [HttpGet("qr/establecimientos")]
    public async Task<ActionResult<IReadOnlyList<EstablecimientoResponse>>> ListarEstablecimientos(
        [FromHeader(Name = "Authorization")] string? authorization,
        CancellationToken cancellationToken)
    {
        var res = await servicio.ListarEstablecimientosAsync(ExtraerToken(authorization), cancellationToken);
        return res is null ? Unauthorized() : Ok(res);
    }

    [HttpGet("qr/base64")]
    public IActionResult GenerarQrBase64(
        [FromHeader(Name = "Authorization")] string? authorization,
        [FromQuery] string tokenQr)
    {
        try
        {
            var b64 = servicio.GenerarQrBase64(ExtraerToken(authorization), tokenQr);
            return b64 is null ? Unauthorized() : Ok(new { qrBase64 = b64 });
        }
        catch (ArgumentException ex) { return BadRequest(new { error = ex.Message }); }
    }

    [HttpPost("qr/pagar")]
    public async Task<ActionResult<PagoQrResponse>> PagarConQr(
        [FromHeader(Name = "Authorization")] string? authorization,
        [FromBody] PagoQrRequest request,
        CancellationToken cancellationToken)
    {
        try
        {
            var res = await servicio.PagarConQrAsync(ExtraerToken(authorization), request, cancellationToken);
            return res is null ? Unauthorized() : Ok(res);
        }
        catch (Exception ex) when (ex is ArgumentException or InvalidOperationException)
        {
            return BadRequest(new { error = ex.Message });
        }
    }

    [HttpGet("qr/pagos")]
    public async Task<ActionResult<IReadOnlyList<PagoQrResponse>>> ListarPagosQr(
        [FromHeader(Name = "Authorization")] string? authorization,
        CancellationToken cancellationToken)
    {
        var res = await servicio.ListarPagosQrAsync(ExtraerToken(authorization), cancellationToken);
        return res is null ? Unauthorized() : Ok(res);
    }

    [HttpPost("qr/anular")]
    public async Task<IActionResult> AnularPagoQr(
        [FromHeader(Name = "Authorization")] string? authorization,
        [FromBody] AnularPagoQrRequest request,
        CancellationToken cancellationToken)
    {
        var res = await servicio.AnularPagoQrAsync(ExtraerToken(authorization), request.Referencia, cancellationToken);
        return res is null ? Unauthorized() : Ok(new { anulado = res.Value });
    }

    [HttpGet("perfil")]
    public async Task<ActionResult<PerfilResponse>> ObtenerPerfil(
        [FromHeader(Name = "Authorization")] string? authorization,
        CancellationToken cancellationToken)
    {
        var res = await servicio.ObtenerPerfilAsync(ExtraerToken(authorization), cancellationToken);
        return res is null ? Unauthorized() : Ok(res);
    }

    [HttpPost("qr/establecimientos")]
    public Task<IActionResult> RegistrarEstablecimiento(
        [FromHeader(Name = "Authorization")] string? authorization,
        [FromBody] RegistrarEstablecimientoRequest request,
        CancellationToken cancellationToken) =>
        Responder(() => servicio.RegistrarEstablecimientoAsync(ExtraerToken(authorization), request, cancellationToken));

    [HttpGet("qr/codigos")]
    public Task<IActionResult> ListarCodigosQr(
        [FromHeader(Name = "Authorization")] string? authorization,
        CancellationToken cancellationToken) =>
        Responder(() => servicio.ListarCodigosQrAsync(ExtraerToken(authorization), cancellationToken));

    [HttpPost("qr/emitir")]
    public Task<IActionResult> EmitirCodigoQr(
        [FromHeader(Name = "Authorization")] string? authorization,
        [FromBody] EmitirQrRequest request,
        CancellationToken cancellationToken) =>
        Responder(() => servicio.EmitirCodigoQrAsync(ExtraerToken(authorization), request.IdEstablecimiento, cancellationToken));

    /// <summary>Lee un QR enviado como JSON <c>{ "imagenBase64": "..." }</c> (admite prefijo data:image/...;base64,).</summary>
    [HttpPost("qr/leer")]
    [Consumes("application/json")]
    [RequestSizeLimit(8 * 1024 * 1024)]
    public Task<IActionResult> LeerQrBase64(
        [FromHeader(Name = "Authorization")] string? authorization,
        [FromBody] LeerQrRequest request,
        CancellationToken cancellationToken)
    {
        var texto = request.ImagenBase64?.Trim() ?? string.Empty;
        var coma = texto.StartsWith("data:", StringComparison.OrdinalIgnoreCase) ? texto.IndexOf(',') : -1;
        if (coma >= 0) texto = texto[(coma + 1)..];
        byte[] imagen;
        try { imagen = Convert.FromBase64String(texto); }
        catch (FormatException) { imagen = []; }
        return Responder(() => servicio.LeerQrAsync(ExtraerToken(authorization), imagen, cancellationToken));
    }

    /// <summary>Lee un QR enviado como archivo multipart (campo <c>imagen</c>).</summary>
    [HttpPost("qr/leer")]
    [Consumes("multipart/form-data")]
    [RequestSizeLimit(8 * 1024 * 1024)]
    public async Task<IActionResult> LeerQrArchivo(
        [FromHeader(Name = "Authorization")] string? authorization,
        IFormFile? imagen,
        CancellationToken cancellationToken)
    {
        var bytes = Array.Empty<byte>();
        if (imagen is { Length: > 0 and <= QrReaderService.TamanoMaximo })
        {
            using var memoria = new MemoryStream();
            await imagen.CopyToAsync(memoria, cancellationToken);
            bytes = memoria.ToArray();
        }
        return await Responder(() => servicio.LeerQrAsync(ExtraerToken(authorization), bytes, cancellationToken));
    }

    [HttpGet("qr/pagos/{referencia}")]
    public Task<IActionResult> ObtenerComprobanteQr(
        [FromHeader(Name = "Authorization")] string? authorization,
        string referencia,
        CancellationToken cancellationToken) =>
        Responder(() => servicio.ObtenerComprobanteQrAsync(ExtraerToken(authorization), referencia, cancellationToken));

    /// <summary>null → 401, SinPermiso → 403, validación → 400, no encontrado → 404.</summary>
    private async Task<IActionResult> Responder<T>(Func<Task<T?>> operacion) where T : class
    {
        try
        {
            var res = await operacion();
            return res is null ? Unauthorized() : Ok(res);
        }
        catch (SinPermisoException ex) { return StatusCode(StatusCodes.Status403Forbidden, new { error = ex.Message }); }
        catch (KeyNotFoundException ex) { return NotFound(new { error = ex.Message }); }
        catch (Exception ex) when (ex is ArgumentException or InvalidOperationException)
        {
            return BadRequest(new { error = ex.Message });
        }
    }

    private static string? ExtraerToken(string? authorization) =>
        authorization?.StartsWith("Bearer ", StringComparison.OrdinalIgnoreCase) == true
            ? authorization[7..].Trim()
            : null;
}
