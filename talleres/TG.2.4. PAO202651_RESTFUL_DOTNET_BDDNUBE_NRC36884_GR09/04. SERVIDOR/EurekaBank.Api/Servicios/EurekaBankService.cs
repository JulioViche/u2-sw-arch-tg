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
        return new LoginResponse(true, sesiones.Crear(usuario.Trim(), credencial.CodigoCliente));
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
        if (string.IsNullOrWhiteSpace(solicitud.CuentaOrigen) || string.IsNullOrWhiteSpace(solicitud.TokenQr) || solicitud.Importe <= 0)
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

    private static string? NormalizarCuenta(string? cuenta)
    {
        var valor = cuenta?.Trim();
        return string.IsNullOrEmpty(valor) || valor.Length > 8 ? null : valor;
    }
}
