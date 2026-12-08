using System.Data;
using System.Net.Http.Json;
using EurekaBank.Api.Datos;
using EurekaBank.Api.Modelos;
using EurekaBank.Api.Seguridad;
using EurekaBank.Api.Servicios;
using Microsoft.AspNetCore.Mvc;
using Microsoft.Data.SqlClient;

namespace EurekaBank.Api.Controladores;

[ApiController]
[Route("api/eureka/movil")]
public sealed class MovilController(IEurekaBankService banco, SesionesActivas sesiones,
    ISqlConnectionFactory conexiones, IHttpClientFactory http) : ControllerBase
{
    private string? Token => Request.Headers.Authorization.ToString() is var s &&
        s.StartsWith("Bearer ", StringComparison.OrdinalIgnoreCase) ? s[7..].Trim() : null;

    private string? Cliente => sesiones.TryObtener(Token, out var sesion) ? sesion.CodigoCliente : null;
    private static string Iso(string moneda) => moneda.Trim() switch
    {
        "01" => "PEN", "02" => "USD", "03" => "EUR", _ => moneda.Trim()
    };

    [HttpGet("sesion")]
    public async Task<IActionResult> Sesion(CancellationToken ct)
    {
        if (!sesiones.TryObtener(Token, out var s)) return Unauthorized();
        await using var db = conexiones.CreateConnection();
        await db.OpenAsync(ct);
        await using var cmd = new SqlCommand("SELECT rol_movil FROM dbo.Credenciales WHERE usuario=@usuario", db);
        cmd.Parameters.Add("@usuario", SqlDbType.VarChar, 30).Value = s.Usuario;
        var rol = await cmd.ExecuteScalarAsync(ct) as string;
        return rol is not null && (s.CodigoCliente is not null || rol == "ADMIN")
            ? Ok(new { nombre = s.Usuario, rol }) : Unauthorized();
    }

    [HttpGet("perfil")]
    public async Task<IActionResult> Perfil(CancellationToken ct)
    {
        if (Cliente is not { } cliente) return Unauthorized();
        await using var db = conexiones.CreateConnection();
        await db.OpenAsync(ct);
        await using var cmd = new SqlCommand("""
            SELECT chr_cliedni, CONCAT(vch_clienombre,' ',vch_cliepaterno,' ',vch_cliematerno),
                   COALESCE(vch_clieemail,''), COALESCE(vch_clietelefono,'')
            FROM dbo.Cliente WHERE chr_cliecodigo=@cliente
            """, db);
        cmd.Parameters.Add("@cliente", SqlDbType.Char, 5).Value = cliente;
        await using var r = await cmd.ExecuteReaderAsync(ct);
        return await r.ReadAsync(ct) ? Ok(new { identificacion = r.GetString(0).Trim(), nombre = r.GetString(1),
            correo = r.GetString(2), telefono = r.GetString(3) }) : NotFound();
    }

    [HttpGet("cuentas")]
    public async Task<IActionResult> Cuentas(CancellationToken ct)
    {
        if (Cliente is not { } cliente) return Unauthorized();
        await using var db = conexiones.CreateConnection();
        await db.OpenAsync(ct);
        await using var cmd = new SqlCommand("""
            SELECT chr_cuencodigo, chr_monecodigo, dec_cuensaldo, vch_cuenestado, tipo_movil
            FROM dbo.Cuenta WHERE chr_cliecodigo=@cliente ORDER BY chr_cuencodigo
            """, db);
        cmd.Parameters.Add("@cliente", SqlDbType.Char, 5).Value = cliente;
        await using var r = await cmd.ExecuteReaderAsync(ct);
        var filas = new List<object>();
        while (await r.ReadAsync(ct))
        {
            var numero = r.GetString(0).Trim();
            var estado = r.GetString(3).Trim() switch { "ACTIVO" => "ACTIVA", "CANCELADO" => "CERRADA", _ => "INACTIVA" };
            filas.Add(new { idCuenta = numero, numeroCuenta = numero, moneda = Iso(r.GetString(1)),
                saldo = r.GetDecimal(2), estado, tipo = r.GetString(4) });
        }
        return Ok(filas);
    }

    [HttpGet("cuentas/{cuenta}/movimientos")]
    public async Task<IActionResult> Movimientos(string cuenta, CancellationToken ct)
    {
        var filas = await banco.ConsultarMovimientosAsync(Token, cuenta, ct);
        return filas is null ? Unauthorized() : Ok(filas.Select(m => new { idMovimiento = m.Numero,
            tipo = m.Tipo, valor = m.Importe, fecha = m.Fecha, descripcion = m.Accion }));
    }

    [HttpPost("cuentas/preparar")]
    public IActionResult PrepararCuenta() =>
        Cliente is null ? Unauthorized() : Ok(new { clave = Guid.NewGuid() });

    [HttpPost("cuentas")]
    public async Task<IActionResult> AbrirCuenta(Apertura datos, CancellationToken ct)
    {
        if (Cliente is not { } cliente) return Unauthorized();
        if (datos.Clave == Guid.Empty || datos.Tipo is not ("AHORROS" or "CORRIENTE"))
            return BadRequest(new { mensaje = "Tipo de cuenta o clave de apertura no válidos." });
        await using var db = conexiones.CreateConnection();
        await db.OpenAsync(ct);
        await using var cmd = new SqlCommand("""
            SET XACT_ABORT ON;
            BEGIN TRAN;
            IF NOT EXISTS (SELECT 1 FROM dbo.Cuenta WITH (UPDLOCK,HOLDLOCK)
                           WHERE chr_cliecodigo=@cliente AND clave_apertura=@clave)
            BEGIN
                UPDATE dbo.Sucursal SET int_sucucontcuenta=int_sucucontcuenta+1
                  WHERE chr_sucucodigo='001' AND int_sucucontcuenta<99999;
                IF @@ROWCOUNT<>1 THROW 50001,'Contador de cuentas no disponible',1;
                INSERT dbo.Cuenta (chr_cuencodigo, chr_monecodigo, chr_sucucodigo, chr_emplcreacuenta,
                  chr_cliecodigo, dec_cuensaldo, dtt_cuenfechacreacion, vch_cuenestado,
                  int_cuencontmov, chr_cuenclave, tipo_movil, clave_apertura)
                SELECT '001'+RIGHT('00000'+CONVERT(varchar(5),int_sucucontcuenta),5), '02','001','9999',
                  @cliente,0,CONVERT(date,SYSUTCDATETIME()),'INACTIVO',0,@pin,@tipo,@clave
                FROM dbo.Sucursal WHERE chr_sucucodigo='001';
            END;
            COMMIT;
            """, db);
        cmd.Parameters.Add("@cliente", SqlDbType.Char, 5).Value = cliente;
        cmd.Parameters.Add("@clave", SqlDbType.UniqueIdentifier).Value = datos.Clave;
        cmd.Parameters.Add("@tipo", SqlDbType.VarChar, 12).Value = datos.Tipo;
        cmd.Parameters.Add("@pin", SqlDbType.Char, 6).Value = System.Security.Cryptography.RandomNumberGenerator.GetInt32(1_000_000).ToString("D6");
        await cmd.ExecuteNonQueryAsync(ct);
        return Ok(new { mensaje = "Cuenta registrada." });
    }

    [HttpPost("cuentas/{cuenta}/activacion")]
    public Task<IActionResult> Activar(string cuenta, CancellationToken ct) => EstadoCuenta(cuenta, false, ct);

    [HttpPost("cuentas/{cuenta}/cierre")]
    public Task<IActionResult> Cerrar(string cuenta, CancellationToken ct) => EstadoCuenta(cuenta, true, ct);

    private async Task<IActionResult> EstadoCuenta(string cuenta, bool cerrar, CancellationToken ct)
    {
        if (Cliente is not { } cliente) return Unauthorized();
        if (cuenta.Length != 8 || !cuenta.All(char.IsAsciiDigit))
            return BadRequest(new { mensaje = "Número de cuenta no válido." });
        await using var db = conexiones.CreateConnection();
        await db.OpenAsync(ct);
        var condicion = cerrar
            ? "vch_cuenestado IN ('ACTIVO','INACTIVO') AND dec_cuensaldo=0 AND tipo_movil<>'COMERCIAL'"
            : "vch_cuenestado='INACTIVO'";
        await using var cmd = new SqlCommand($"""
            UPDATE dbo.Cuenta SET vch_cuenestado=@estado WHERE chr_cuencodigo=@cuenta
            AND chr_cliecodigo=@cliente AND {condicion}
            """, db);
        cmd.Parameters.Add("@estado", SqlDbType.VarChar, 15).Value = cerrar ? "CANCELADO" : "ACTIVO";
        cmd.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
        cmd.Parameters.Add("@cliente", SqlDbType.Char, 5).Value = cliente;
        return Resultado(await cmd.ExecuteNonQueryAsync(ct) == 1);
    }

    [HttpGet("agencias")]
    [HttpGet("/api/eureka/agencias")]
    public async Task<IActionResult> Agencias(CancellationToken ct)
    {
        if (Cliente is null) return Unauthorized();
        await using var db = conexiones.CreateConnection();
        await db.OpenAsync(ct);
        await using var cmd = new SqlCommand("""
            SELECT CONVERT(int,chr_sucucodigo), vch_sucunombre, COALESCE(vch_sucudireccion,''),
                   vch_sucuciudad, latitud, longitud,
                   COALESCE(vch_sucuprovincia,''), COALESCE(vch_sucutelefono,''),
                   COALESCE(vch_sucuhorario,''), COALESCE(vch_sucuservicios,'')
            FROM dbo.Sucursal WHERE latitud BETWEEN -90 AND 90 AND longitud BETWEEN -180 AND 180
            ORDER BY chr_sucucodigo
            """, db);
        await using var r = await cmd.ExecuteReaderAsync(ct);
        var filas = new List<object>();
        while (await r.ReadAsync(ct))
            filas.Add(new {
                idAgencia = r.GetInt32(0), nombre = r.GetString(1), direccion = r.GetString(2),
                ciudad = r.GetString(3), latitud = r.GetDecimal(4), longitud = r.GetDecimal(5),
                provincia = r.GetString(6), telefono = r.GetString(7), horario = r.GetString(8), servicios = r.GetString(9)
            });
        return Ok(filas);
    }

    [HttpPost("cuentas/{cuenta}/depositos")]
    public async Task<IActionResult> Deposito(string cuenta, Monto datos, CancellationToken ct) =>
        Resultado(await banco.RegistrarDepositoAsync(Token, cuenta, datos.Importe, ct));

    [HttpPost("cuentas/{cuenta}/retiros")]
    public async Task<IActionResult> Retiro(string cuenta, Monto datos, CancellationToken ct) =>
        Resultado(await banco.RegistrarRetiroAsync(Token, cuenta, datos.Importe, ct));

    [HttpPost("cuentas/{cuenta}/transferencias")]
    public async Task<IActionResult> Transferir(string cuenta, Transferencia datos, CancellationToken ct) =>
        Resultado((await banco.TransferirAsync(Token,
            new TransferenciaRequest(cuenta, datos.CuentaDestino, datos.Importe, datos.ClaveOperacion), ct))?.Registrada);

    private IActionResult Resultado(bool? ok) => ok is null ? Unauthorized() :
        ok.Value ? Ok(new { mensaje = "Operación registrada." }) : Conflict(new { mensaje = "No se pudo registrar la operación." });

    [HttpGet("conversion")]
    public async Task<IActionResult> Conversion(decimal importe, string origen, string destino, CancellationToken ct)
    {
        if (Cliente is null) return Unauthorized();
        origen = origen.Trim().ToUpperInvariant();
        destino = destino.Trim().ToUpperInvariant();
        static bool Valida(string s) => s.Length == 3 && s.All(c => c is >= 'A' and <= 'Z');
        if (importe < 0 || importe > 1_000_000_000m || !Valida(origen) || !Valida(destino))
            return BadRequest(new { mensaje = "Importe o moneda no válidos." });
        TasaCambio? tasa;
        try {
            tasa = origen == destino ? new(1m, null) :
                await http.CreateClient("divisas").GetFromJsonAsync<TasaCambio>($"rate/{origen}/{destino}", ct);
        } catch (Exception ex) when (ex is HttpRequestException or System.Text.Json.JsonException ||
                                          ex is OperationCanceledException && !ct.IsCancellationRequested) {
            tasa = null;
        }
        if (tasa is null || tasa.Rate <= 0m || tasa.Rate > 1_000_000_000m)
            return StatusCode(503, new { mensaje = "El proveedor de divisas no está disponible." });
        return Ok(new { monedaOrigen = origen, monedaDestino = destino, tasa = tasa.Rate, fechaReferencia = tasa.Date,
            importeOriginal = importe, importeConvertido = Math.Round(importe * tasa.Rate, 2, MidpointRounding.AwayFromZero) });
    }

    public sealed record Monto(decimal Importe);
    public sealed record Apertura(string Tipo, Guid Clave);
    public sealed record Transferencia(decimal Importe, string CuentaDestino, Guid ClaveOperacion);
    private sealed record TasaCambio(decimal Rate, string? Date);
}
