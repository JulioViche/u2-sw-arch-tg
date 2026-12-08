namespace EurekaBank.Cliente.Configuracion;

public static class EurekaBankApiConfiguration
{
    public static string HotspotServerIp => Environment.GetEnvironmentVariable("HOTSPOT_SERVER_IP")?.Trim() is { Length: > 0 } host ? host : "localhost";

    public static Uri GetBaseAddress()
    {
        var configuredAddress = Environment.GetEnvironmentVariable("EUREKABANK_REST_DOTNET_URL");
        var address = string.IsNullOrWhiteSpace(configuredAddress)
            ? $"http://{HotspotServerIp}:5081/"
            : configuredAddress.Trim();
        if (!Uri.TryCreate(address, UriKind.Absolute, out var baseAddress)
            || (baseAddress.Scheme != Uri.UriSchemeHttp && baseAddress.Scheme != Uri.UriSchemeHttps))
        {
            throw new InvalidOperationException("EUREKABANK_REST_DOTNET_URL debe ser una URL HTTP o HTTPS absoluta.");
        }

        return new Uri(baseAddress.AbsoluteUri.EndsWith('/') ? baseAddress.AbsoluteUri : baseAddress.AbsoluteUri + "/");
    }

}
