using System.Data;
using System.Security.Cryptography;
using System.Text.RegularExpressions;
using EurekaBank.Api.Datos;
using EurekaBank.Api.Modelos;
using EurekaBank.Api.Seguridad;
using Microsoft.EntityFrameworkCore;

namespace EurekaBank.Api.Servicios;

/// <summary>RF02/RF03 (clientes, solo ADMIN) y solicitudes de cobro QR, con Entity Framework Core.</summary>
public sealed class AdministracionService(EurekaBankContext db, SesionesActivas sesiones, ISecretHasher hasher)
{
    private const string SucursalApertura = "001";
    private const string EmpleadoApertura = "0001";
    private static readonly TimeSpan VigenciaSolicitud = TimeSpan.FromMinutes(10);
    private readonly QrGeneratorService _qr = new();

    public async Task<IReadOnlyList<ClienteResumenResponse>?> ListarClientesAsync(string? token, string? filtro, CancellationToken ct)
    {
        if (!ExigirAdmin(token)) return null;
        var f = filtro?.Trim().ToUpperInvariant();
        var consulta = db.Clientes.AsNoTracking();
        if (!string.IsNullOrEmpty(f))
            consulta = consulta.Where(c => c.Codigo.Contains(f) || c.Dni.Contains(f) || c.Paterno.Contains(f)
                || c.Materno.Contains(f) || c.Nombre.Contains(f));
        return await consulta
            .OrderBy(c => c.Codigo)
            .Select(c => new ClienteResumenResponse(c.Codigo, c.Nombre.Trim() + " " + c.Paterno.Trim() + " " + c.Materno.Trim(),
                c.Dni, c.Ciudad, c.Telefono ?? "", c.Correo ?? "",
                db.Credenciales.Where(u => u.CodigoCliente == c.Codigo).Select(u => u.Usuario).FirstOrDefault() ?? "",
                c.Cuentas.Count(k => k.Estado == "ACTIVO")))
            .ToListAsync(ct);
    }

    public async Task<ClienteDetalleResponse?> ObtenerClienteAsync(string? token, string codigo, CancellationToken ct)
    {
        if (!ExigirAdmin(token)) return null;
        var c = await db.Clientes.AsNoTracking().Include(x => x.Cuentas)
            .FirstOrDefaultAsync(x => x.Codigo == codigo, ct) ?? throw new KeyNotFoundException("Cliente no encontrado.");
        var usuario = await db.Credenciales.AsNoTracking().FirstOrDefaultAsync(u => u.CodigoCliente == codigo, ct);
        return new ClienteDetalleResponse(c.Codigo, c.Paterno.Trim(), c.Materno.Trim(), c.Nombre.Trim(), c.Dni, c.Ciudad,
            c.Direccion, c.Telefono ?? "", c.Correo ?? "", usuario?.Usuario ?? "", usuario?.Rol ?? "",
            c.Cuentas.OrderBy(k => k.Codigo).Select(k => new CuentaResponse(k.Codigo, k.Moneda, k.Saldo)).ToList());
    }

    public async Task<ClienteRegistradoResponse?> RegistrarClienteAsync(string? token, RegistrarClienteRequest s, CancellationToken ct)
    {
        if (!ExigirAdmin(token)) return null;
        var paterno = Texto(s.Paterno, 25, "El apellido paterno");
        var materno = Texto(s.Materno, 25, "El apellido materno");
        var nombre = Texto(s.Nombre, 30, "El nombre");
        var dni = s.Dni?.Trim() ?? "";
        if (!Regex.IsMatch(dni, "^[0-9]{8}$")) throw new ArgumentException("El documento debe tener 8 dígitos.");
        var ciudad = Texto(s.Ciudad, 30, "La ciudad");
        var direccion = Texto(s.Direccion, 50, "La dirección");
        var telefono = string.IsNullOrWhiteSpace(s.Telefono) ? null : s.Telefono.Trim();
        if (telefono is not null && !Regex.IsMatch(telefono, "^[0-9 +-]{6,20}$"))
            throw new ArgumentException("El teléfono solo admite dígitos, espacios, '+' y '-' (6 a 20).");
        var correo = string.IsNullOrWhiteSpace(s.Correo) ? null : s.Correo.Trim();
        if (correo is not null && (correo.Length > 50 || !System.Net.Mail.MailAddress.TryCreate(correo, out _)))
            throw new ArgumentException("El correo electrónico no es válido (máximo 50 caracteres).");
        var usuario = s.Usuario?.Trim() ?? "";
        if (!Regex.IsMatch(usuario, "^[A-Za-z0-9._-]{3,30}$"))
            throw new ArgumentException("El usuario debe tener de 3 a 30 letras, dígitos, '.', '_' o '-'.");
        var contrasena = s.Contrasena ?? "";
        if (contrasena.Length is < 8 or > 128 || !contrasena.Any(char.IsLetter) || !contrasena.Any(char.IsDigit))
            throw new ArgumentException("La contraseña debe tener al menos 8 caracteres, con letras y dígitos.");
        if (s.Moneda is not ("01" or "02" or "03")) throw new ArgumentException("Moneda no válida (01 soles, 02 dólares, 03 euros).");

        // Serializable: los códigos de cliente y de cuenta se calculan a partir de los existentes.
        await using var tx = await db.Database.BeginTransactionAsync(IsolationLevel.Serializable, ct);
        if (await db.Credenciales.AnyAsync(u => u.Usuario == usuario, ct))
            throw new InvalidOperationException("El usuario ya existe.");
        if (await db.Clientes.AnyAsync(c => c.Dni == dni, ct))
            throw new InvalidOperationException("Ya existe un cliente con ese documento.");

        var codigos = await db.Clientes.Select(c => c.Codigo).ToListAsync(ct);
        var numero = codigos.Select(c => int.TryParse(c, out var n) ? n : 0).DefaultIfEmpty(0).Max() + 1;
        var codigo = numero.ToString("D5");
        var contador = await db.Contadores.FirstOrDefaultAsync(c => c.Tabla == "Cliente", ct);
        if (contador is not null) contador.Item = Math.Max(contador.Item, numero);

        var cuentasSucursal = await db.Cuentas.Where(k => k.Sucursal == SucursalApertura).Select(k => k.Codigo).ToListAsync(ct);
        var correlativo = cuentasSucursal.Select(k => int.TryParse(k[3..], out var n) ? n : 0).DefaultIfEmpty(0).Max() + 1;
        var sucursal = await db.Sucursales.FirstAsync(x => x.Codigo == SucursalApertura, ct);
        sucursal.ContadorCuentas = Math.Max(sucursal.ContadorCuentas, correlativo);
        var numeroCuenta = SucursalApertura + correlativo.ToString("D5");

        db.Clientes.Add(new Cliente
        {
            Codigo = codigo, Paterno = paterno, Materno = materno, Nombre = nombre, Dni = dni,
            Ciudad = ciudad, Direccion = direccion, Telefono = telefono, Correo = correo
        });
        db.Cuentas.Add(new Cuenta
        {
            Codigo = numeroCuenta, Moneda = s.Moneda, Sucursal = SucursalApertura, EmpleadoCreacion = EmpleadoApertura,
            CodigoCliente = codigo, Saldo = 0m, FechaCreacion = DateTime.Today, Estado = "ACTIVO", ContadorMovimientos = 0,
            Clave = RandomNumberGenerator.GetInt32(0, 1_000_000).ToString("D6")
        });
        db.Credenciales.Add(new Credencial { Usuario = usuario, Contrasena = hasher.Hash(contrasena), CodigoCliente = codigo, Rol = "CLIENTE" });
        await db.SaveChangesAsync(ct);
        await tx.CommitAsync(ct);
        return new ClienteRegistradoResponse(codigo, nombre + " " + paterno + " " + materno, numeroCuenta, s.Moneda, usuario);
    }

    public async Task<SolicitudPagoResponse?> CrearSolicitudPagoAsync(string? token, CrearSolicitudPagoRequest s, CancellationToken ct)
    {
        if (!ExigirAdmin(token)) return null;
        if (s.Importe <= 0m || s.Importe > 9_999_999_999.99m || decimal.Round(s.Importe, 2) != s.Importe)
            throw new ArgumentException("El importe debe ser mayor que cero y tener como máximo dos decimales.");
        var est = await db.Establecimientos.AsNoTracking()
            .FirstOrDefaultAsync(e => e.Id == s.IdEstablecimiento && e.Estado == "ACTIVO", ct)
            ?? throw new InvalidOperationException("Establecimiento no disponible.");
        var moneda = await db.Cuentas.Where(k => k.Codigo == est.CuentaReceptora).Select(k => k.Moneda).FirstAsync(ct);
        // La hora sale de SQL Server, la misma que usa el pago para decidir si la solicitud venció.
        var ahora = await db.Database.SqlQuery<DateTime>($"SELECT SYSDATETIME() AS Value").SingleAsync(ct);
        var solicitud = new SolicitudPagoQr
        {
            Token = Convert.ToHexString(RandomNumberGenerator.GetBytes(32)),
            IdEstablecimiento = est.Id, Importe = s.Importe, Moneda = CodigoMoneda(moneda),
            Creacion = ahora, Expiracion = ahora.Add(VigenciaSolicitud), Pagada = false
        };
        db.SolicitudesPagoQr.Add(solicitud);
        await db.SaveChangesAsync(ct);
        return Respuesta(solicitud, est, ahora, _qr.GenerarPngBase64(solicitud.Token));
    }

    public async Task<SolicitudPagoResponse?> ResolverSolicitudPagoAsync(string? token, string tokenSolicitud, CancellationToken ct)
    {
        if (!sesiones.TryObtener(token, out _)) return null;
        var t = tokenSolicitud.Trim();
        if (t.StartsWith("EUREKABANK|PAY|", StringComparison.Ordinal)) t = t["EUREKABANK|PAY|".Length..];
        var solicitud = await db.SolicitudesPagoQr.AsNoTracking().Include(x => x.Establecimiento)
            .FirstOrDefaultAsync(x => x.Token == t, ct) ?? throw new KeyNotFoundException("Solicitud de pago no encontrada.");
        var ahora = await db.Database.SqlQuery<DateTime>($"SELECT SYSDATETIME() AS Value").SingleAsync(ct);
        return Respuesta(solicitud, solicitud.Establecimiento!, ahora, null);
    }

    private static SolicitudPagoResponse Respuesta(SolicitudPagoQr s, Establecimiento e, DateTime ahora, string? qr) =>
        new(s.Token, "EUREKABANK|PAY|" + s.Token, e.Id, e.Nombre, e.Ruc, s.Importe, s.Moneda,
            s.Expiracion.ToString("yyyy-MM-ddTHH:mm:ss"), s.Pagada, !s.Pagada && s.Expiracion > ahora, qr);

    private bool ExigirAdmin(string? token)
    {
        if (!sesiones.TryObtener(token, out var sesion)) return false;
        return sesion.EsAdmin ? true : throw new SinPermisoException("Esta operación requiere el rol ADMIN.");
    }

    private static string Texto(string? valor, int maximo, string campo)
    {
        var v = valor?.Trim().ToUpperInvariant() ?? "";
        if (v.Length == 0 || v.Length > maximo) throw new ArgumentException($"{campo} es obligatorio (máximo {maximo} caracteres).");
        return v;
    }

    private static string CodigoMoneda(string codigo) => codigo switch { "01" => "PEN", "02" => "USD", "03" => "EUR", _ => codigo };
}
