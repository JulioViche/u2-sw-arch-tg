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

    private static string? ExtraerToken(string? authorization) =>
        authorization?.StartsWith("Bearer ", StringComparison.OrdinalIgnoreCase) == true
            ? authorization[7..].Trim()
            : null;
}
