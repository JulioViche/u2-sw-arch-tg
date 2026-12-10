using ec.edu.monster.Repositorios;
using ec.edu.monster.Seguridad;
using ec.edu.monster.Modelos;

namespace ec.edu.monster.Servicios;

public sealed class EurekaBankService(EurekaBankRepository repositorio, SesionesActivas sesiones)
{
    public async Task<bool> IniciarSesionAsync(string? usuario, string? contrasena)
    {
        if (string.IsNullOrWhiteSpace(usuario) || usuario.Length > 30 || string.IsNullOrEmpty(contrasena) || contrasena.Length > 1024)
            return false;
        var hash = await repositorio.ObtenerHashAsync(usuario.Trim());
        return PasswordHasher.Verificar(contrasena, hash);
    }

    public async Task<string?> CrearSesionAsync(string? usuario, string? contrasena)
    {
        if (string.IsNullOrWhiteSpace(usuario) || usuario.Length > 30 || string.IsNullOrEmpty(contrasena) || contrasena.Length > 1024)
            return null;
        var credencial = await repositorio.ObtenerCredencialAsync(usuario.Trim());
        if (credencial is null || !PasswordHasher.Verificar(contrasena, credencial.Hash)) return null;
        return credencial.CodigoCliente is null ? null : sesiones.Crear(usuario.Trim(), credencial.CodigoCliente, credencial.Rol);
    }

    public Task<List<Cuenta>> TraerCuentasAsync(string? token)
    {
        if (!sesiones.TryObtener(token, out var sesion) || sesion.CodigoCliente is null)
            throw new UnauthorizedAccessException();
        return repositorio.TraerCuentasAsync(sesion.CodigoCliente);
    }

    public Task<List<Movimiento>> TraerMovimientosAsync(string? token, string? cuenta)
    {
        if (!sesiones.TryObtener(token, out var sesion) || sesion.CodigoCliente is null)
            throw new UnauthorizedAccessException();
        if (string.IsNullOrWhiteSpace(cuenta) || cuenta.Trim().Length > 8)
            return Task.FromResult(new List<Movimiento>());
        return repositorio.TraerMovimientosAsync(cuenta.Trim(), sesion.CodigoCliente);
    }

    public async Task<bool> RegistrarDepositoAsync(string? token, string? cuenta, decimal importe)
    {
        if (!sesiones.TryObtener(token, out var sesion) || sesion.CodigoCliente is null)
            throw new UnauthorizedAccessException();
        if (string.IsNullOrWhiteSpace(cuenta) || cuenta.Trim().Length > 8 || importe <= 0
            || importe > 9_999_999_999.99m || decimal.Round(importe, 2) != importe)
            return false;
        await repositorio.RegistrarDepositoAsync(cuenta.Trim(), importe, sesion.CodigoCliente);
        return true;
    }

    
    public async Task<bool> RegistrarRetiroAsync(string? token, string? cuenta, decimal importe)
    {
        if (!sesiones.TryObtener(token, out var sesion) || sesion.CodigoCliente is null)
            throw new UnauthorizedAccessException();
        if (string.IsNullOrWhiteSpace(cuenta) || cuenta.Trim().Length > 8 || importe <= 0
            || importe > 9_999_999_999.99m || decimal.Round(importe, 2) != importe)
            return false;
        await repositorio.RegistrarRetiroAsync(cuenta.Trim(), importe, sesion.CodigoCliente);
        return true;
    }

    public async Task<bool> TransferirAsync(string? token, string? origen, string? destino,
        decimal importe, string? claveOperacion)
    {
        if (!sesiones.TryObtener(token, out var sesion)) throw new UnauthorizedAccessException();
        if (sesion.CodigoCliente is null
            || !TransferenciaValidator.TryValidate(origen, destino, importe, claveOperacion, out var solicitud))
            return false;
        return await repositorio.TransferirAsync(sesion.Usuario, sesion.CodigoCliente, solicitud);
    }

    private readonly FrankfurterClient _frankfurter = new();
    private readonly QrGeneratorService _qrGenerator = new();
    private readonly QrReaderService _qrReader = new();

    public void CerrarSesion(string? token) => sesiones.Revocar(token);

    public Task<ec.edu.monster.Modelos.TasaCambio> ConvertirMonedaAsync(string? token, string origen, string destino, decimal monto)
    {
        ExigirSesion(token);
        return _frankfurter.ConvertirAsync(origen, destino, monto);
    }

    public Task<List<ec.edu.monster.Modelos.Agencia>> ListarAgenciasAsync(string? token)
    {
        ExigirSesion(token);
        return repositorio.ListarAgenciasActivasAsync();
    }

    public Task<List<ec.edu.monster.Modelos.Establecimiento>> ListarEstablecimientosAsync(string? token)
    {
        ExigirSesion(token);
        return repositorio.ListarEstablecimientosAsync();
    }

    public string GenerarQrBase64(string? token, string tokenQr)
    {
        ExigirSesion(token);
        return _qrGenerator.GenerarPngBase64(tokenQr);
    }

    /// <summary>Decodifica la imagen (Base64, admite prefijo data:image/...;base64,) y devuelve el token QR del comercio.</summary>
    public string LeerQr(string? token, string? imagenBase64)
    {
        LimiteLecturasQr.Registrar(ExigirSesion(token).Sesion.Usuario);
        var texto = imagenBase64?.Trim() ?? "";
        var coma = texto.StartsWith("data:", StringComparison.OrdinalIgnoreCase) ? texto.IndexOf(',') : -1;
        if (coma >= 0) texto = texto[(coma + 1)..];
        byte[] imagen;
        try { imagen = Convert.FromBase64String(texto); }
        catch (FormatException) { imagen = []; }
        var contenido = _qrReader.Decodificar(imagen)?.Trim();
        if (string.IsNullOrEmpty(contenido)) throw new ArgumentException("No se encontró un código QR en la imagen.");
        return contenido.StartsWith("EUREKABANK|PAY|", StringComparison.Ordinal) ? contenido["EUREKABANK|PAY|".Length..].Trim() : contenido;
    }

    public Task<ec.edu.monster.Modelos.PagoQr> PagarConQrAsync(string? token, string cuentaOrigen, string tokenQr,
        decimal importe, string? claveIdempotencia)
    {
        var (_, codigoCliente) = ExigirSesion(token);
        // Importe 0 es válido solo para una solicitud de cobro (el repositorio toma su importe y exige > 0 en el QR fijo).
        if (string.IsNullOrWhiteSpace(cuentaOrigen) || string.IsNullOrWhiteSpace(tokenQr) || importe < 0 || importe > 9_999_999_999.99m)
            throw new ArgumentException("Cuenta origen, código QR e importe válido son obligatorios.");
        var idemp = string.IsNullOrWhiteSpace(claveIdempotencia) ? Guid.NewGuid().ToString() : claveIdempotencia.Trim();
        return repositorio.PagarConQrAsync(codigoCliente, cuentaOrigen.Trim(), tokenQr, Math.Round(importe, 2), idemp);
    }

    public Task<List<ec.edu.monster.Modelos.PagoQr>> ListarPagosQrAsync(string? token)
    {
        var (_, codigoCliente) = ExigirSesion(token);
        return repositorio.ListarPagosQrAsync(codigoCliente);
    }

    public Task<bool> AnularPagoQrAsync(string? token, string referencia)
    {
        var (_, codigoCliente) = ExigirSesion(token);
        if (string.IsNullOrWhiteSpace(referencia)) return Task.FromResult(false);
        return repositorio.AnularPagoQrAsync(codigoCliente, referencia.Trim());
    }

    private (SesionUsuario Sesion, string CodigoCliente) ExigirSesion(string? token)
    {
        if (!sesiones.TryObtener(token, out var sesion) || sesion.CodigoCliente is null)
            throw new UnauthorizedAccessException("Token ausente, inválido o caducado.");
        return (sesion, sesion.CodigoCliente);
    }
}
