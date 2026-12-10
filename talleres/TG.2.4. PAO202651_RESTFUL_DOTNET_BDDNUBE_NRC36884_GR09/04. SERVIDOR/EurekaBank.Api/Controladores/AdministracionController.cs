using EurekaBank.Api.Modelos;
using EurekaBank.Api.Servicios;
using Microsoft.AspNetCore.Mvc;

namespace EurekaBank.Api.Controladores;

/// <summary>Clientes (RF02/RF03, rol ADMIN) y solicitudes de cobro QR con importe fijado por el servidor.</summary>
[ApiController]
[Route("api/eureka")]
public sealed class AdministracionController(AdministracionService servicio) : ControllerBase
{
    [HttpGet("admin/clientes")]
    public Task<IActionResult> ListarClientes([FromHeader(Name = "Authorization")] string? authorization,
        [FromQuery] string? filtro, CancellationToken ct) =>
        Responder(() => servicio.ListarClientesAsync(Token(authorization), filtro, ct));

    [HttpGet("admin/clientes/{codigo}")]
    public Task<IActionResult> ObtenerCliente([FromHeader(Name = "Authorization")] string? authorization,
        string codigo, CancellationToken ct) =>
        Responder(() => servicio.ObtenerClienteAsync(Token(authorization), codigo.Trim(), ct));

    [HttpPost("admin/clientes")]
    public Task<IActionResult> RegistrarCliente([FromHeader(Name = "Authorization")] string? authorization,
        [FromBody] RegistrarClienteRequest request, CancellationToken ct) =>
        Responder(() => servicio.RegistrarClienteAsync(Token(authorization), request, ct));

    [HttpPost("qr/solicitudes")]
    public Task<IActionResult> CrearSolicitud([FromHeader(Name = "Authorization")] string? authorization,
        [FromBody] CrearSolicitudPagoRequest request, CancellationToken ct) =>
        Responder(() => servicio.CrearSolicitudPagoAsync(Token(authorization), request, ct));

    [HttpGet("qr/solicitudes/{token}")]
    public Task<IActionResult> ResolverSolicitud([FromHeader(Name = "Authorization")] string? authorization,
        string token, CancellationToken ct) =>
        Responder(() => servicio.ResolverSolicitudPagoAsync(Token(authorization), token, ct));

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

    private static string? Token(string? authorization) =>
        authorization?.StartsWith("Bearer ", StringComparison.OrdinalIgnoreCase) == true ? authorization[7..].Trim() : null;
}
