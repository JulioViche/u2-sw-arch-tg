using System.Data;
using System.Security.Cryptography;
using System.Text.RegularExpressions;
using ec.edu.monster.Datos;
using ec.edu.monster.Seguridad;
using Microsoft.EntityFrameworkCore;
using M = ec.edu.monster.Modelos;

namespace ec.edu.monster.Servicios;

public sealed class SinPermisoException() : Exception("Esta operación requiere el rol ADMIN.");

/// <summary>
/// Perfil, comercios y QR, comprobantes, clientes (RF02/RF03) y solicitudes de cobro, con Entity Framework Core.
/// Los pagos (débito y crédito con bloqueos) siguen en EurekaBankRepository con ADO.NET.
/// </summary>
public sealed class AdministracionService(EurekaBankContext db, SesionesActivas sesiones)
{
    private const string SucursalApertura = "001";
    private const string EmpleadoApertura = "0001";
    private static readonly TimeSpan VigenciaSolicitud = TimeSpan.FromMinutes(10);
    private readonly QrGeneratorService _qr = new();

    public async Task<M.Perfil> ObtenerPerfilAsync(string? token)
    {
        var sesion = Sesion(token);
        var c = await db.Clientes.AsNoTracking().FirstOrDefaultAsync(x => x.Codigo == sesion.CodigoCliente);
        return c is null
            ? new M.Perfil(sesion.CodigoCliente ?? "", sesion.Usuario, "", "", "", "", "", "", sesion.Rol)
            : new M.Perfil(c.Codigo, sesion.Usuario, c.NombreCompleto, c.Dni.Trim(), c.Ciudad.Trim(), c.Direccion.Trim(),
                c.Telefono?.Trim() ?? "", c.Correo?.Trim() ?? "", sesion.Rol);
    }

    public async Task<M.ComprobanteQr> ObtenerComprobanteQrAsync(string? token, string? referencia)
    {
        var sesion = Sesion(token);
        var r = referencia?.Trim() ?? "";
        var p = await db.PagosQr.AsNoTracking().Include(x => x.Establecimiento)
            .FirstOrDefaultAsync(x => x.Referencia == r && x.CodigoCliente == sesion.CodigoCliente)
            ?? throw new InvalidOperationException("Pago no encontrado.");
        return new M.ComprobanteQr(p.Referencia, p.Fecha.ToString("yyyy-MM-ddTHH:mm:ss"), p.Establecimiento!.Nombre,
            p.Establecimiento.Ruc, p.CuentaOrigen, p.Establecimiento.CuentaReceptora, p.Importe, p.Moneda, p.Estado);
    }

    public async Task<M.Establecimiento> RegistrarEstablecimientoAsync(string? token, string? nombre, string? ruc, string? direccion,
        string? telefono, string? correo, string? cuentaReceptora)
    {
        ExigirAdmin(token);
        nombre = nombre?.Trim(); ruc = ruc?.Trim(); direccion = direccion?.Trim(); cuentaReceptora = cuentaReceptora?.Trim();
        telefono = string.IsNullOrWhiteSpace(telefono) ? null : telefono.Trim();
        correo = string.IsNullOrWhiteSpace(correo) ? null : correo.Trim();
        if (string.IsNullOrEmpty(nombre) || nombre.Length > 120) throw new ArgumentException("El nombre del comercio es obligatorio (máximo 120 caracteres).");
        if (ruc is null || !Regex.IsMatch(ruc, "^[0-9]{13}$")) throw new ArgumentException("El RUC debe tener exactamente 13 dígitos.");
        if (string.IsNullOrEmpty(direccion) || direccion.Length > 200) throw new ArgumentException("La dirección es obligatoria (máximo 200 caracteres).");
        if (telefono is not null && !Regex.IsMatch(telefono, "^[0-9 +-]{1,20}$")) throw new ArgumentException("El teléfono solo admite dígitos, espacios, '+' y '-' (máximo 20).");
        if (correo is not null && (correo.Length > 120 || !System.Net.Mail.MailAddress.TryCreate(correo, out _))) throw new ArgumentException("El correo electrónico no es válido.");
        if (cuentaReceptora is null || !Regex.IsMatch(cuentaReceptora, "^[0-9]{8}$")) throw new ArgumentException("La cuenta receptora debe tener 8 dígitos.");

        await using var tx = await db.Database.BeginTransactionAsync(IsolationLevel.Serializable);
        if (!await db.Cuentas.AnyAsync(k => k.Codigo == cuentaReceptora && k.Estado == "ACTIVO"))
            throw new ArgumentException("La cuenta receptora no existe o no está ACTIVA.");
        if (await db.Establecimientos.AnyAsync(e => e.Ruc == ruc)) throw new ArgumentException("Ya existe un comercio con ese RUC.");
        if (await db.Establecimientos.AnyAsync(e => e.CuentaReceptora == cuentaReceptora))
            throw new ArgumentException("La cuenta receptora ya está asignada a otro comercio.");
        var est = new Establecimiento
        {
            Nombre = nombre, Ruc = ruc, Direccion = direccion, Telefono = telefono, Correo = correo,
            CuentaReceptora = cuentaReceptora, Estado = "ACTIVO"
        };
        var qr = new CodigoQr { Establecimiento = est, Token = Guid.NewGuid().ToString(), Estado = "ACTIVO" };
        db.CodigosQr.Add(qr);
        await db.SaveChangesAsync();
        await tx.CommitAsync();
        return new M.Establecimiento(est.Id, est.Nombre, est.Ruc, est.Direccion, est.Telefono ?? "", est.Correo ?? "",
            est.CuentaReceptora, qr.Token, est.Estado);
    }

    /// <summary>Un comercio tiene un solo QR fijo activo: el nuevo reemplaza al anterior.</summary>
    public async Task<M.CodigoQrEmitido> EmitirCodigoQrAsync(string? token, int idEstablecimiento)
    {
        ExigirAdmin(token);
        await using var tx = await db.Database.BeginTransactionAsync(IsolationLevel.Serializable);
        var est = await db.Establecimientos.FirstOrDefaultAsync(e => e.Id == idEstablecimiento && e.Estado == "ACTIVO")
            ?? throw new ArgumentException("El comercio no existe o no está activo.");
        await db.CodigosQr.Where(q => q.IdEstablecimiento == idEstablecimiento && q.Estado == "ACTIVO")
            .ExecuteUpdateAsync(q => q.SetProperty(x => x.Estado, "INACTIVO"));
        var qr = new CodigoQr { IdEstablecimiento = est.Id, Token = Guid.NewGuid().ToString(), Estado = "ACTIVO" };
        db.CodigosQr.Add(qr);
        await db.SaveChangesAsync();
        await tx.CommitAsync();
        return new M.CodigoQrEmitido(qr.Id, est.Id, est.Nombre, qr.Token, qr.Estado, qr.Creacion.ToString("yyyy-MM-ddTHH:mm:ss"), "");
    }

    public async Task<List<M.CodigoQrEmitido>> ListarCodigosQrAsync(string? token)
    {
        ExigirAdmin(token);
        var lista = await db.CodigosQr.AsNoTracking().Include(q => q.Establecimiento).OrderByDescending(q => q.Id).ToListAsync();
        return lista.Select(q => new M.CodigoQrEmitido(q.Id, q.IdEstablecimiento, q.Establecimiento!.Nombre, q.Token.Trim(), q.Estado,
            q.Creacion.ToString("yyyy-MM-ddTHH:mm:ss"), q.Expiracion?.ToString("yyyy-MM-ddTHH:mm:ss") ?? "")).ToList();
    }

    public async Task<List<M.ClienteResumen>> ListarClientesAsync(string? token, string? filtro)
    {
        ExigirAdmin(token);
        var f = filtro?.Trim().ToUpperInvariant();
        var consulta = db.Clientes.AsNoTracking();
        if (!string.IsNullOrEmpty(f))
            consulta = consulta.Where(c => c.Codigo.Contains(f) || c.Dni.Contains(f) || c.Paterno.Contains(f)
                || c.Materno.Contains(f) || c.Nombre.Contains(f));
        return await consulta.OrderBy(c => c.Codigo)
            .Select(c => new M.ClienteResumen(c.Codigo, c.Nombre.Trim() + " " + c.Paterno.Trim() + " " + c.Materno.Trim(),
                c.Dni, c.Ciudad, c.Telefono ?? "", c.Correo ?? "",
                db.Credenciales.Where(u => u.CodigoCliente == c.Codigo).Select(u => u.Usuario).FirstOrDefault() ?? "",
                c.Cuentas.Count(k => k.Estado == "ACTIVO")))
            .ToListAsync();
    }

    public async Task<M.ClienteDetalle> ObtenerClienteAsync(string? token, string? codigo)
    {
        ExigirAdmin(token);
        var cod = codigo?.Trim() ?? "";
        var c = await db.Clientes.AsNoTracking().Include(x => x.Cuentas).FirstOrDefaultAsync(x => x.Codigo == cod)
            ?? throw new InvalidOperationException("Cliente no encontrado.");
        var usuario = await db.Credenciales.AsNoTracking().FirstOrDefaultAsync(u => u.CodigoCliente == cod);
        return new M.ClienteDetalle(c.Codigo, c.Paterno.Trim(), c.Materno.Trim(), c.Nombre.Trim(), c.Dni, c.Ciudad.Trim(),
            c.Direccion.Trim(), c.Telefono?.Trim() ?? "", c.Correo?.Trim() ?? "", usuario?.Usuario ?? "", usuario?.Rol ?? "",
            c.Cuentas.OrderBy(k => k.Codigo).Select(k => new M.Cuenta(k.Codigo, k.Moneda, k.Saldo)).ToList());
    }

    public async Task<M.ClienteRegistrado> RegistrarClienteAsync(string? token, string? paterno, string? materno, string? nombre,
        string? dni, string? ciudad, string? direccion, string? telefono, string? correo, string? usuario, string? contrasena, string? moneda)
    {
        ExigirAdmin(token);
        paterno = Texto(paterno, 25, "El apellido paterno");
        materno = Texto(materno, 25, "El apellido materno");
        nombre = Texto(nombre, 30, "El nombre");
        dni = dni?.Trim() ?? "";
        if (!Regex.IsMatch(dni, "^[0-9]{8}$")) throw new ArgumentException("El documento debe tener 8 dígitos.");
        ciudad = Texto(ciudad, 30, "La ciudad");
        direccion = Texto(direccion, 50, "La dirección");
        telefono = string.IsNullOrWhiteSpace(telefono) ? null : telefono.Trim();
        if (telefono is not null && !Regex.IsMatch(telefono, "^[0-9 +-]{6,20}$"))
            throw new ArgumentException("El teléfono solo admite dígitos, espacios, '+' y '-' (6 a 20).");
        correo = string.IsNullOrWhiteSpace(correo) ? null : correo.Trim();
        if (correo is not null && (correo.Length > 50 || !System.Net.Mail.MailAddress.TryCreate(correo, out _)))
            throw new ArgumentException("El correo electrónico no es válido (máximo 50 caracteres).");
        usuario = usuario?.Trim() ?? "";
        if (!Regex.IsMatch(usuario, "^[A-Za-z0-9._-]{3,30}$"))
            throw new ArgumentException("El usuario debe tener de 3 a 30 letras, dígitos, '.', '_' o '-'.");
        contrasena ??= "";
        if (contrasena.Length is < 8 or > 128 || !contrasena.Any(char.IsLetter) || !contrasena.Any(char.IsDigit))
            throw new ArgumentException("La contraseña debe tener al menos 8 caracteres, con letras y dígitos.");
        if (moneda is not ("01" or "02" or "03")) throw new ArgumentException("Moneda no válida (01 soles, 02 dólares, 03 euros).");

        // Serializable: los códigos de cliente y de cuenta se calculan a partir de los existentes.
        await using var tx = await db.Database.BeginTransactionAsync(IsolationLevel.Serializable);
        if (await db.Credenciales.AnyAsync(u => u.Usuario == usuario)) throw new InvalidOperationException("El usuario ya existe.");
        if (await db.Clientes.AnyAsync(c => c.Dni == dni)) throw new InvalidOperationException("Ya existe un cliente con ese documento.");

        var codigos = await db.Clientes.Select(c => c.Codigo).ToListAsync();
        var numero = codigos.Select(c => int.TryParse(c, out var n) ? n : 0).DefaultIfEmpty(0).Max() + 1;
        var codigo = numero.ToString("D5");
        var contador = await db.Contadores.FirstOrDefaultAsync(c => c.Tabla == "Cliente");
        if (contador is not null) contador.Item = Math.Max(contador.Item, numero);

        var cuentasSucursal = await db.Cuentas.Where(k => k.Sucursal == SucursalApertura).Select(k => k.Codigo).ToListAsync();
        var correlativo = cuentasSucursal.Select(k => int.TryParse(k[3..], out var n) ? n : 0).DefaultIfEmpty(0).Max() + 1;
        var sucursal = await db.Sucursales.FirstAsync(x => x.Codigo == SucursalApertura);
        sucursal.ContadorCuentas = Math.Max(sucursal.ContadorCuentas, correlativo);
        var numeroCuenta = SucursalApertura + correlativo.ToString("D5");

        db.Clientes.Add(new Cliente
        {
            Codigo = codigo, Paterno = paterno, Materno = materno, Nombre = nombre, Dni = dni,
            Ciudad = ciudad, Direccion = direccion, Telefono = telefono, Correo = correo
        });
        db.Cuentas.Add(new Cuenta
        {
            Codigo = numeroCuenta, Moneda = moneda, Sucursal = SucursalApertura, EmpleadoCreacion = EmpleadoApertura,
            CodigoCliente = codigo, Saldo = 0m, FechaCreacion = DateTime.Today, Estado = "ACTIVO", ContadorMovimientos = 0,
            Clave = RandomNumberGenerator.GetInt32(0, 1_000_000).ToString("D6")
        });
        db.Credenciales.Add(new Credencial { Usuario = usuario, Contrasena = PasswordHasher.CrearHash(contrasena), CodigoCliente = codigo, Rol = "CLIENTE" });
        await db.SaveChangesAsync();
        await tx.CommitAsync();
        return new M.ClienteRegistrado(codigo, nombre + " " + paterno + " " + materno, numeroCuenta, moneda, usuario);
    }

    public async Task<M.SolicitudPago> CrearSolicitudPagoAsync(string? token, int idEstablecimiento, decimal importe)
    {
        ExigirAdmin(token);
        if (importe <= 0m || importe > 9_999_999_999.99m || decimal.Round(importe, 2) != importe)
            throw new ArgumentException("El importe debe ser mayor que cero y tener como máximo dos decimales.");
        var est = await db.Establecimientos.AsNoTracking()
            .FirstOrDefaultAsync(e => e.Id == idEstablecimiento && e.Estado == "ACTIVO")
            ?? throw new InvalidOperationException("Establecimiento no disponible.");
        var moneda = await db.Cuentas.Where(k => k.Codigo == est.CuentaReceptora).Select(k => k.Moneda).FirstAsync();
        // La hora sale de SQL Server, la misma que usa el pago para decidir si la solicitud venció.
        var ahora = await db.Database.SqlQuery<DateTime>($"SELECT SYSDATETIME() AS Value").SingleAsync();
        var solicitud = new SolicitudPagoQr
        {
            Token = Convert.ToHexString(RandomNumberGenerator.GetBytes(32)),
            IdEstablecimiento = est.Id, Importe = importe, Moneda = CodigoMoneda(moneda),
            Creacion = ahora, Expiracion = ahora.Add(VigenciaSolicitud), Pagada = false
        };
        db.SolicitudesPagoQr.Add(solicitud);
        await db.SaveChangesAsync();
        return Respuesta(solicitud, est, ahora, _qr.GenerarPngBase64(solicitud.Token));
    }

    public async Task<M.SolicitudPago> ResolverSolicitudPagoAsync(string? token, string? tokenSolicitud)
    {
        Sesion(token);
        var t = tokenSolicitud?.Trim() ?? "";
        if (t.StartsWith("EUREKABANK|PAY|", StringComparison.Ordinal)) t = t["EUREKABANK|PAY|".Length..];
        var solicitud = await db.SolicitudesPagoQr.AsNoTracking().Include(x => x.Establecimiento)
            .FirstOrDefaultAsync(x => x.Token == t) ?? throw new InvalidOperationException("Solicitud de pago no encontrada.");
        var ahora = await db.Database.SqlQuery<DateTime>($"SELECT SYSDATETIME() AS Value").SingleAsync();
        return Respuesta(solicitud, solicitud.Establecimiento!, ahora, "");
    }

    private static M.SolicitudPago Respuesta(SolicitudPagoQr s, Establecimiento e, DateTime ahora, string qr) =>
        new(s.Token, "EUREKABANK|PAY|" + s.Token, e.Id, e.Nombre, e.Ruc, s.Importe, s.Moneda,
            s.Expiracion.ToString("yyyy-MM-ddTHH:mm:ss"), s.Pagada, !s.Pagada && s.Expiracion > ahora, qr);

    private SesionUsuario Sesion(string? token) =>
        sesiones.TryObtener(token, out var sesion) && sesion.CodigoCliente is not null
            ? sesion
            : throw new UnauthorizedAccessException("Token ausente, inválido o caducado.");

    private void ExigirAdmin(string? token)
    {
        if (!Sesion(token).EsAdmin) throw new SinPermisoException();
    }

    private static string Texto(string? valor, int maximo, string campo)
    {
        var v = valor?.Trim().ToUpperInvariant() ?? "";
        if (v.Length == 0 || v.Length > maximo) throw new ArgumentException($"{campo} es obligatorio (máximo {maximo} caracteres).");
        return v;
    }

    private static string CodigoMoneda(string codigo) => codigo switch { "01" => "PEN", "02" => "USD", "03" => "EUR", _ => codigo };
}
