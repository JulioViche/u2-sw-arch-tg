using EurekaBank.Api.Modelos;
using EurekaBank.Api.Seguridad;

namespace EurekaBank.Api.Servicios;

public sealed class EurekaBankService(IEurekaBankRepository repositorio, ISecretHasher hasher, SesionesActivas sesiones) : IEurekaBankService
{
    public async Task<LoginResponse> IniciarSesionAsync(
        string usuario,
        string contrasena,
        CancellationToken cancellationToken)
    {
        if (string.IsNullOrWhiteSpace(usuario) || usuario.Length > 30
            || string.IsNullOrEmpty(contrasena) || contrasena.Length > 1024)
        {
            return new LoginResponse(false, null);
        }

        var credencial = await repositorio.ObtenerCredencialAsync(usuario.Trim(), cancellationToken);
        if (credencial is null || string.IsNullOrWhiteSpace(credencial.CodigoCliente)
            || !hasher.Verify(credencial.Hash, contrasena))
            return new LoginResponse(false, null);
        return new LoginResponse(true, sesiones.Crear(usuario.Trim(), credencial.CodigoCliente, credencial.Rol));
    }

    public async Task<IReadOnlyList<CuentaResponse>?> ConsultarCuentasAsync(string? token, CancellationToken cancellationToken)
    {
        if (!sesiones.TryObtener(token, out var sesion) || string.IsNullOrWhiteSpace(sesion.CodigoCliente)) return null;
        return await repositorio.ConsultarCuentasAsync(sesion.CodigoCliente, cancellationToken);
    }

    public async Task<IReadOnlyList<MovimientoResponse>?> ConsultarMovimientosAsync(
        string? token,
        string cuenta,
        CancellationToken cancellationToken)
    {
        if (!sesiones.TryObtener(token, out var sesion)) return null;
        var cuentaNormalizada = NormalizarCuenta(cuenta);
        return cuentaNormalizada is null || sesion.CodigoCliente is null
            ? Array.Empty<MovimientoResponse>()
            : await repositorio.ConsultarMovimientosAsync(cuentaNormalizada, sesion.CodigoCliente, cancellationToken);
    }

    public async Task<bool?> RegistrarDepositoAsync(
        string? token,
        string cuenta,
        decimal importe,
        CancellationToken cancellationToken)
    {
        if (!sesiones.TryObtener(token, out var sesion)) return null;
        var bits = decimal.GetBits(importe);
        var escala = (bits[3] >> 16) & 0x7F;
        var cuentaNormalizada = NormalizarCuenta(cuenta);
        if (cuentaNormalizada is null || importe <= 0m || importe > 9_999_999_999.99m || escala > 2)
        {
            return false;
        }

        return sesion.CodigoCliente is null
            ? false
            : await repositorio.RegistrarDepositoAsync(cuentaNormalizada, importe, sesion.CodigoCliente, cancellationToken);
    }

    
    public async Task<bool?> RegistrarRetiroAsync(
        string? token,
        string cuenta,
        decimal importe,
        CancellationToken cancellationToken)
    {
        if (!sesiones.TryObtener(token, out var sesion)) return null;
        var bits = decimal.GetBits(importe);
        var escala = (bits[3] >> 16) & 0x7F;
        var cuentaNormalizada = NormalizarCuenta(cuenta);
        if (cuentaNormalizada is null || importe <= 0m || importe > 9_999_999_999.99m || escala > 2)
        {
            return false;
        }

        return sesion.CodigoCliente is null
            ? false
            : await repositorio.RegistrarRetiroAsync(cuentaNormalizada, importe, sesion.CodigoCliente, cancellationToken);
    }

    public async Task<TransferenciaResponse?> TransferirAsync(
        string? token,
        TransferenciaRequest solicitud,
        CancellationToken cancellationToken)
    {
        if (!sesiones.TryObtener(token, out var sesion)) return null;
        if (sesion.CodigoCliente is null) return new TransferenciaResponse(false);
        if (!TransferenciaValidator.TryValidate(solicitud, out var normalizada))
            return new TransferenciaResponse(false);
        return new TransferenciaResponse(await repositorio.TransferirAsync(
            sesion.Usuario, sesion.CodigoCliente, normalizada, cancellationToken));
    }

    private readonly FrankfurterClient _frankfurter = new();
    private readonly QrGeneratorService _qrGenerator = new();
    private readonly QrReaderService _qrReader = new();

    public void CerrarSesion(string? token) => sesiones.Revocar(token);

    public async Task<TasaCambioResponse?> ConvertirMonedaAsync(string? token, string origen, string destino, decimal monto, CancellationToken cancellationToken)
    {
        if (!sesiones.TryObtener(token, out _)) return null;
        return await _frankfurter.ConvertirAsync(origen, destino, monto, cancellationToken);
    }

    public async Task<IReadOnlyList<AgenciaResponse>?> ListarAgenciasAsync(string? token, CancellationToken cancellationToken)
    {
        if (!sesiones.TryObtener(token, out _)) return null;
        return await repositorio.ListarAgenciasActivasAsync(cancellationToken);
    }

    public async Task<IReadOnlyList<EstablecimientoResponse>?> ListarEstablecimientosAsync(string? token, CancellationToken cancellationToken)
    {
        if (!sesiones.TryObtener(token, out _)) return null;
        return await repositorio.ListarEstablecimientosAsync(cancellationToken);
    }

    public string? GenerarQrBase64(string? token, string tokenQr)
    {
        if (!sesiones.TryObtener(token, out _)) return null;
        return _qrGenerator.GenerarPngBase64(tokenQr);
    }

    public async Task<PagoQrResponse?> PagarConQrAsync(string? token, PagoQrRequest solicitud, CancellationToken cancellationToken)
    {
        if (!sesiones.TryObtener(token, out var sesion)) return null;
        if (sesion.CodigoCliente is null) throw new InvalidOperationException("Cliente no asociado a la sesión.");
        // Importe 0 es válido solo para una solicitud de cobro (el repositorio toma su importe y exige > 0 en el QR fijo).
        if (string.IsNullOrWhiteSpace(solicitud.CuentaOrigen) || string.IsNullOrWhiteSpace(solicitud.TokenQr)
            || solicitud.Importe < 0 || solicitud.Importe > 9_999_999_999.99m)
            throw new ArgumentException("Cuenta origen, código QR e importe válido son obligatorios.");
        var idemp = string.IsNullOrWhiteSpace(solicitud.ClaveIdempotencia) ? Guid.NewGuid().ToString() : solicitud.ClaveIdempotencia.Trim();
        return await repositorio.PagarConQrAsync(sesion.CodigoCliente, solicitud.CuentaOrigen.Trim(), solicitud.TokenQr, Math.Round(solicitud.Importe, 2), idemp, cancellationToken);
    }

    public async Task<IReadOnlyList<PagoQrResponse>?> ListarPagosQrAsync(string? token, CancellationToken cancellationToken)
    {
        if (!sesiones.TryObtener(token, out var sesion)) return null;
        return sesion.CodigoCliente is null ? Array.Empty<PagoQrResponse>() : await repositorio.ListarPagosQrAsync(sesion.CodigoCliente, cancellationToken);
    }

    public async Task<bool?> AnularPagoQrAsync(string? token, string referencia, CancellationToken cancellationToken)
    {
        if (!sesiones.TryObtener(token, out var sesion)) return null;
        if (sesion.CodigoCliente is null || string.IsNullOrWhiteSpace(referencia)) return false;
        return await repositorio.AnularPagoQrAsync(sesion.CodigoCliente, referencia.Trim(), cancellationToken);
    }

    public async Task<PerfilResponse?> ObtenerPerfilAsync(string? token, CancellationToken cancellationToken)
    {
        if (!sesiones.TryObtener(token, out var sesion) || sesion.CodigoCliente is null) return null;
        return await repositorio.ObtenerPerfilAsync(sesion.CodigoCliente, sesion.Usuario, sesion.Rol, cancellationToken)
            ?? new PerfilResponse(sesion.CodigoCliente, sesion.Usuario, "", "", "", "", "", "", sesion.Rol);
    }

    public async Task<EstablecimientoResponse?> RegistrarEstablecimientoAsync(string? token, RegistrarEstablecimientoRequest s, CancellationToken cancellationToken)
    {
        if (!ExigirAdmin(token)) return null;
        var normalizada = new RegistrarEstablecimientoRequest(
            s.Nombre?.Trim(), s.Ruc?.Trim(), s.Direccion?.Trim(), s.Telefono?.Trim(), s.Correo?.Trim(), s.CuentaReceptora?.Trim());
        if (string.IsNullOrEmpty(normalizada.Nombre) || normalizada.Nombre.Length > 120)
            throw new ArgumentException("El nombre del comercio es obligatorio (máximo 120 caracteres).");
        if (normalizada.Ruc is not { Length: 13 } || !normalizada.Ruc.All(char.IsAsciiDigit))
            throw new ArgumentException("El RUC debe tener exactamente 13 dígitos.");
        if (string.IsNullOrEmpty(normalizada.Direccion) || normalizada.Direccion.Length > 200)
            throw new ArgumentException("La dirección es obligatoria (máximo 200 caracteres).");
        if (!string.IsNullOrEmpty(normalizada.Telefono) && (normalizada.Telefono.Length > 20 || !normalizada.Telefono.All(c => char.IsAsciiDigit(c) || c is '-' or ' ' or '+')))
            throw new ArgumentException("El teléfono solo admite dígitos, espacios, '+' y '-' (máximo 20).");
        if (!string.IsNullOrEmpty(normalizada.Correo) && (normalizada.Correo.Length > 120 || !System.Net.Mail.MailAddress.TryCreate(normalizada.Correo, out _)))
            throw new ArgumentException("El correo electrónico no es válido.");
        if (normalizada.CuentaReceptora is not { Length: 8 } || !normalizada.CuentaReceptora.All(char.IsAsciiDigit))
            throw new ArgumentException("La cuenta receptora debe tener 8 dígitos.");
        return await repositorio.RegistrarEstablecimientoAsync(normalizada, cancellationToken);
    }

    public async Task<CodigoQrResponse?> EmitirCodigoQrAsync(string? token, int idEstablecimiento, CancellationToken cancellationToken)
    {
        if (!ExigirAdmin(token)) return null;
        if (idEstablecimiento <= 0) throw new ArgumentException("Indique el comercio.");
        return await repositorio.EmitirCodigoQrAsync(idEstablecimiento, cancellationToken);
    }

    public async Task<IReadOnlyList<CodigoQrResponse>?> ListarCodigosQrAsync(string? token, CancellationToken cancellationToken)
    {
        if (!ExigirAdmin(token)) return null;
        return await repositorio.ListarCodigosQrAsync(cancellationToken);
    }

    public async Task<LecturaQrResponse?> LeerQrAsync(string? token, byte[] imagen, CancellationToken cancellationToken)
    {
        if (!sesiones.TryObtener(token, out var sesion)) return null;
        LimiteLecturasQr.Registrar(sesion.Usuario);
        var texto = _qrReader.Decodificar(imagen)
            ?? throw new ArgumentException("No se encontró un código QR legible en la imagen.");
        var establecimiento = await repositorio.BuscarEstablecimientoPorTokenAsync(texto, cancellationToken)
            ?? throw new InvalidOperationException("El código QR no pertenece a un comercio EurekaBank activo.");
        return new LecturaQrResponse(establecimiento.TokenQr, establecimiento);
    }

    public async Task<ComprobanteQrResponse?> ObtenerComprobanteQrAsync(string? token, string referencia, CancellationToken cancellationToken)
    {
        if (!sesiones.TryObtener(token, out var sesion)) return null;
        if (sesion.CodigoCliente is null || string.IsNullOrWhiteSpace(referencia) || referencia.Length > 50)
            throw new KeyNotFoundException("Pago no encontrado.");
        return await repositorio.ObtenerComprobanteQrAsync(sesion.CodigoCliente, referencia.Trim(), cancellationToken)
            ?? throw new KeyNotFoundException("Pago no encontrado.");
    }

    /// <summary>false sin sesión (401); lanza SinPermisoException si la sesión no es ADMIN (403).</summary>
    private bool ExigirAdmin(string? token)
    {
        if (!sesiones.TryObtener(token, out var sesion)) return false;
        return sesion.EsAdmin ? true : throw new SinPermisoException("Esta operación requiere el rol ADMIN.");
    }

    private static string? NormalizarCuenta(string? cuenta)
    {
        var valor = cuenta?.Trim();
        return string.IsNullOrEmpty(valor) || valor.Length > 8 ? null : valor;
    }
}
