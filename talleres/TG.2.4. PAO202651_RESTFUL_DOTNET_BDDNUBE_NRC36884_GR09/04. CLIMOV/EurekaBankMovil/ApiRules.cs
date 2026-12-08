using System.Globalization;

namespace EurekaBankMovil;

public static class ApiRules
{
    public static Uri Servidor(string valor)
    {
        if (!Uri.TryCreate(valor?.Trim(), UriKind.Absolute, out var uri) ||
            !string.IsNullOrEmpty(uri.UserInfo) || !string.IsNullOrEmpty(uri.Query) ||
            !string.IsNullOrEmpty(uri.Fragment))
            throw new ArgumentException("Ingresa una URL de servidor válida.");

        var segura = uri.Scheme == Uri.UriSchemeHttps;
#if DEBUG
        // Laboratorio: la API de TG2.4 en AWS ECS solo expone HTTP en una IP pública. Se acepta HTTP solo hacia
        // direcciones IP (no dominios) y solo en Debug; Release sigue exigiendo HTTPS.
        segura |= uri.Scheme == Uri.UriSchemeHttp &&
                  (uri.HostNameType is UriHostNameType.IPv4 or UriHostNameType.IPv6 || uri.Host == "localhost");
#endif
        if (!segura) throw new ArgumentException("Usa HTTPS para conectar con el servidor.");
        return new Uri(uri.AbsoluteUri.TrimEnd('/') + "/");
    }

    public static string TokenQr(string? contenido)
    {
        var valor = contenido?.Trim() ?? "";
        const string prefijo = "EUREKABANK|PAY|";
        if (valor.StartsWith(prefijo, StringComparison.Ordinal)) valor = valor[prefijo.Length..];
        if (!Guid.TryParseExact(valor, "D", out var token))
            throw new ArgumentException("El código QR de EurekaBank no es válido.");
        return token.ToString();
    }

    public static decimal Importe(string? texto, bool permitirCero = false)
    {
        var valor = (texto ?? "").Trim().Replace(',', '.');
        if (!decimal.TryParse(valor, NumberStyles.AllowDecimalPoint, CultureInfo.InvariantCulture, out var importe) ||
            importe < 0 || (!permitirCero && importe == 0) || ((decimal.GetBits(importe)[3] >> 16) & 0xff) > 2)
            throw new ArgumentException("Ingresa un importe válido con hasta dos decimales.");
        return importe;
    }
}
