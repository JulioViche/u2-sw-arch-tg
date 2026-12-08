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

    private static string? ExtraerToken(string? authorization) =>
        authorization?.StartsWith("Bearer ", StringComparison.OrdinalIgnoreCase) == true
            ? authorization[7..].Trim()
            : null;
}
