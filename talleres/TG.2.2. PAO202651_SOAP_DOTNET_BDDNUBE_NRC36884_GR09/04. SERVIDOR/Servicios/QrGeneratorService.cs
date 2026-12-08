using QRCoder;

namespace ec.edu.monster.Servicios;

public sealed class QrGeneratorService
{
    public string GenerarPngBase64(string token)
    {
        if (string.IsNullOrWhiteSpace(token))
            throw new ArgumentException("El token QR no puede estar vacío.");

        var contenido = token.StartsWith("EUREKABANK|PAY|", StringComparison.Ordinal)
            ? token.Trim()
            : $"EUREKABANK|PAY|{token.Trim()}";

        using var generator = new QRCodeGenerator();
        using var data = generator.CreateQrCode(contenido, QRCodeGenerator.ECCLevel.M);
        var png = new PngByteQRCode(data);
        var bytes = png.GetGraphic(8);
        return Convert.ToBase64String(bytes);
    }
}
