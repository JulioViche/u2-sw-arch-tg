using System.Data;
using EurekaBank.Api.Datos;
using EurekaBank.Api.Seguridad;
using Microsoft.AspNetCore.Mvc;
using Microsoft.Data.SqlClient;
using SkiaSharp;
using ZXing;

namespace EurekaBank.Api.Controladores;

[ApiController]
[Route("api/eureka/movil")]
public sealed class QrController(ISqlConnectionFactory conexiones, SesionesActivas sesiones) : ControllerBase
{
    private const string Prefijo = "EUREKABANK|PAY|";
    private const string ComercioCampos = "c.id,c.nombre,c.ruc,c.direccion";
    private const string PagosSql = """
        SELECT p.referencia,p.origen,p.importe,p.anulado,p.fecha,c.id,c.nombre,c.ruc,c.direccion
        FROM dbo.PagoQr p JOIN dbo.CodigoQr q ON q.id=p.codigo JOIN dbo.ComercioQr c ON c.id=q.comercio
        WHERE p.cliente=@cliente
        """;

    private bool Sesion(out SesionUsuario sesion)
    {
        var encabezado = Request.Headers.Authorization.ToString();
        return sesiones.TryObtener(encabezado.StartsWith("Bearer ",StringComparison.OrdinalIgnoreCase)
            ? encabezado[7..].Trim() : null, out sesion);
    }

    private async Task<bool> Admin(SqlConnection db, CancellationToken ct)
    {
        if (!Sesion(out var s)) return false;
        await using var cmd = new SqlCommand("SELECT rol_movil FROM dbo.Credenciales WHERE usuario=@u", db);
        cmd.Parameters.Add("@u",SqlDbType.VarChar,30).Value=s.Usuario;
        return (await cmd.ExecuteScalarAsync(ct) as string) == "ADMIN";
    }

    private static object Comercio(SqlDataReader r, int i = 0) =>
        new { idEstablecimiento=r.GetInt64(i), nombre=r.GetString(i+1), ruc=r.GetString(i+2), direccion=r.GetString(i+3) };

    [HttpGet("comercios")]
    public async Task<IActionResult> Comercios(CancellationToken ct)
    {
        if (!Sesion(out _)) return Unauthorized();
        await using var db=conexiones.CreateConnection();
        await db.OpenAsync(ct);
        if (!await Admin(db,ct)) return StatusCode(403);
        await using var cmd=new SqlCommand($"SELECT {ComercioCampos} FROM dbo.ComercioQr c WHERE c.activo=1 ORDER BY c.id",db);
        await using var r=await cmd.ExecuteReaderAsync(ct);
        var filas=new List<object>();
        while(await r.ReadAsync(ct)) filas.Add(Comercio(r));
        return Ok(filas);
    }

    [HttpGet("codigos-qr")]
    public async Task<IActionResult> Codigos(CancellationToken ct)
    {
        if (!Sesion(out _)) return Unauthorized();
        await using var db=conexiones.CreateConnection();
        await db.OpenAsync(ct);
        if (!await Admin(db,ct)) return StatusCode(403);
        await using var cmd=new SqlCommand($"""
            SELECT q.id,q.token,{ComercioCampos} FROM dbo.CodigoQr q JOIN dbo.ComercioQr c ON c.id=q.comercio
            WHERE c.activo=1 AND q.vence>SYSUTCDATETIME() ORDER BY q.id
            """,db);
        await using var r=await cmd.ExecuteReaderAsync(ct);
        var filas=new List<object>();
        while(await r.ReadAsync(ct)) filas.Add(new { idQr=r.GetInt64(0), token=r.GetGuid(1), estado="ACTIVO", comercio=Comercio(r,2) });
        return Ok(filas);
    }

    [HttpPost("codigos-qr")]
    public async Task<IActionResult> Emitir(Emision datos, CancellationToken ct)
    {
        if (!Sesion(out _)) return Unauthorized();
        await using var db=conexiones.CreateConnection();
        await db.OpenAsync(ct);
        if (!await Admin(db,ct)) return StatusCode(403);
        await using var cmd=new SqlCommand("""
            INSERT dbo.CodigoQr(comercio,token,vence) OUTPUT inserted.id
            SELECT id,NEWID(),DATEADD(day,1,SYSUTCDATETIME()) FROM dbo.ComercioQr WHERE id=@id AND activo=1
            """,db);
        cmd.Parameters.Add("@id",SqlDbType.BigInt).Value=datos.IdEstablecimiento;
        var id=await cmd.ExecuteScalarAsync(ct);
        return id is null ? NotFound() : Ok(new { idQr=id });
    }

    [HttpGet("codigos-qr/{id:long}/imagen")]
    public async Task<IActionResult> Imagen(long id,CancellationToken ct)
    {
        if (!Sesion(out _)) return Unauthorized();
        await using var db=conexiones.CreateConnection();
        await db.OpenAsync(ct);
        if (!await Admin(db,ct)) return StatusCode(403);
        await using var cmd=new SqlCommand("SELECT token FROM dbo.CodigoQr WHERE id=@id AND vence>SYSUTCDATETIME()",db);
        cmd.Parameters.Add("@id",SqlDbType.BigInt).Value=id;
        if (await cmd.ExecuteScalarAsync(ct) is not Guid token) return NotFound();
        using var imagen=new ZXing.SkiaSharp.BarcodeWriter { Format=BarcodeFormat.QR_CODE,
            Options=new ZXing.Common.EncodingOptions { Width=320, Height=320, Margin=2 } }.Write(Prefijo+token);
        using var png=imagen.Encode(SKEncodedImageFormat.Png,100);
        return File(png.ToArray(),"image/png");
    }

    [HttpPost("codigos-qr/leer")]
    [RequestSizeLimit(12 * 1024 * 1024)]
    public async Task<IActionResult> Leer(CancellationToken ct)
    {
        if (!Sesion(out var s) || s.CodigoCliente is null) return Unauthorized();
        using var bytes=new MemoryStream();
        await Request.Body.CopyToAsync(bytes,ct);
        bytes.Position=0;
        using var codec=SKCodec.Create(bytes);
        if (codec is null || codec.Info.Width>4096 || codec.Info.Height>4096)
            return BadRequest(new { mensaje="Imagen no válida." });
        using var imagen=SKBitmap.Decode(codec);
        if (imagen is null) return BadRequest(new { mensaje="Imagen no válida." });
        var contenido=new ZXing.SkiaSharp.BarcodeReader { Options=new ZXing.Common.DecodingOptions {
            PossibleFormats=[BarcodeFormat.QR_CODE] } }.Decode(imagen)?.Text;
        return contenido is not null && contenido.StartsWith(Prefijo,StringComparison.Ordinal) &&
            Guid.TryParseExact(contenido[Prefijo.Length..],"D",out _)
            ? Ok(new { contenido }) : BadRequest(new { mensaje="No se encontró un QR de EurekaBank." });
    }

    [HttpPost("pagos/consulta")]
    public async Task<IActionResult> Consultar(Consulta datos,CancellationToken ct)
    {
        if (!Sesion(out var s) || s.CodigoCliente is null) return Unauthorized();
        await using var db=conexiones.CreateConnection();
        await db.OpenAsync(ct);
        await using var cmd=new SqlCommand($"""
            SELECT {ComercioCampos} FROM dbo.ComercioQr c JOIN dbo.CodigoQr q ON q.comercio=c.id
            WHERE q.token=@token AND c.activo=1 AND q.vence>SYSUTCDATETIME()
            """,db);
        cmd.Parameters.Add("@token",SqlDbType.UniqueIdentifier).Value=datos.Token;
        await using var r=await cmd.ExecuteReaderAsync(ct);
        return await r.ReadAsync(ct) ? Ok(new { comercio=Comercio(r),claveIdempotencia=Guid.NewGuid() })
            : NotFound(new { mensaje="QR inválido o vencido." });
    }

    [HttpPost("pagos")]
    public Task<IActionResult> Confirmar(Pago datos,CancellationToken ct)
    {
        if (datos.IdCuenta.Length!=8 || !datos.IdCuenta.All(char.IsAsciiDigit) || datos.Importe<=0 ||
            datos.Importe>9_999_999_999.99m || decimal.Round(datos.Importe,2)!=datos.Importe ||
            datos.ClaveIdempotencia==Guid.Empty || datos.Token==Guid.Empty)
            return Task.FromResult<IActionResult>(BadRequest(new { mensaje="Datos del pago inválidos." }));
        return Operar(null,datos,ct);
    }

    [HttpPost("pagos/{referencia:guid}/anulacion")]
    public Task<IActionResult> Anular(Guid referencia,CancellationToken ct) => Operar(referencia,null,ct);

    private async Task<IActionResult> Operar(Guid? referencia,Pago? pago,CancellationToken ct)
    {
        if (!Sesion(out var s) || s.CodigoCliente is null) return Unauthorized();
        await using var db=conexiones.CreateConnection();
        await db.OpenAsync(ct);
        await using var cmd=new SqlCommand("dbo.EurekaPagoQr",db) { CommandType=CommandType.StoredProcedure };
        cmd.Parameters.Add("@cliente",SqlDbType.Char,5).Value=s.CodigoCliente;
        if (referencia.HasValue) cmd.Parameters.Add("@referencia",SqlDbType.UniqueIdentifier).Value=referencia.Value;
        if (pago is not null) {
            cmd.Parameters.Add("@origen",SqlDbType.Char,8).Value=pago.IdCuenta;
            cmd.Parameters.Add("@token",SqlDbType.UniqueIdentifier).Value=pago.Token;
            var importe=cmd.Parameters.Add("@importe",SqlDbType.Decimal); importe.Precision=12; importe.Scale=2; importe.Value=pago.Importe;
            cmd.Parameters.Add("@clave",SqlDbType.UniqueIdentifier).Value=pago.ClaveIdempotencia;
        }
        try {
            var resultado=await cmd.ExecuteScalarAsync(ct);
            return referencia.HasValue ? Ok(new { mensaje="Pago anulado." }) : Ok(new { referencia=resultado });
        } catch (SqlException ex) when(ex.Number==51001) {
            return Conflict(new { mensaje=ex.Message });
        }
    }

    [HttpGet("pagos")]
    public Task<IActionResult> Historial(CancellationToken ct) => Pagos(null,ct);

    [HttpGet("pagos/{referencia:guid}")]
    public Task<IActionResult> Comprobante(Guid referencia,CancellationToken ct) => Pagos(referencia,ct);

    private async Task<IActionResult> Pagos(Guid? referencia,CancellationToken ct)
    {
        if (!Sesion(out var s) || s.CodigoCliente is null) return Unauthorized();
        await using var db=conexiones.CreateConnection();
        await db.OpenAsync(ct);
        await using var cmd=new SqlCommand(PagosSql+(referencia.HasValue ? " AND p.referencia=@ref" : " ORDER BY p.fecha DESC"),db);
        cmd.Parameters.Add("@cliente",SqlDbType.Char,5).Value=s.CodigoCliente;
        if (referencia.HasValue) cmd.Parameters.Add("@ref",SqlDbType.UniqueIdentifier).Value=referencia.Value;
        await using var r=await cmd.ExecuteReaderAsync(ct);
        var filas=new List<object>();
        while(await r.ReadAsync(ct)) filas.Add(new { referencia=r.GetGuid(0), numeroCuenta=r.GetString(1).Trim(),
            importe=r.GetDecimal(2), estado=r.GetBoolean(3) ? "ANULADO" : "CONFIRMADO", moneda="USD",
            fechaPago=r.GetDateTime(4), comercio=Comercio(r,5) });
        return referencia.HasValue ? filas.Count==1 ? Ok(filas[0]) : NotFound() : Ok(filas);
    }

    public sealed record Emision(long IdEstablecimiento);
    public sealed record Consulta(Guid Token);
    public sealed record Pago(string IdCuenta, Guid Token, decimal Importe, Guid ClaveIdempotencia);
}
