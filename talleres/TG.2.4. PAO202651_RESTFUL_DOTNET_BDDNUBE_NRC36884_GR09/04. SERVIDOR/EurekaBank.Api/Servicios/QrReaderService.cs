using SkiaSharp;
using ZXing;
using ZXing.Common;
using ZXing.SkiaSharp;

namespace EurekaBank.Api.Servicios;

/// <summary>Decodifica en el servidor el texto de un código QR a partir de una imagen PNG/JPEG/BMP/GIF/WebP.</summary>
public sealed class QrReaderService
{
    public const int TamanoMaximo = 5 * 1024 * 1024;

    public string? Decodificar(byte[] imagen)
    {
        if (imagen.Length == 0 || imagen.Length > TamanoMaximo)
            throw new ArgumentException("La imagen está vacía o supera 5 MB.");
        using var codec = SKCodec.Create(new MemoryStream(imagen))
            ?? throw new ArgumentException("El archivo no es una imagen válida.");
        if (codec.Info.Width * (long)codec.Info.Height > 40_000_000)
            throw new ArgumentException("La imagen es demasiado grande.");
        using var bitmap = SKBitmap.Decode(codec)
            ?? throw new ArgumentException("El archivo no es una imagen válida.");
        var lector = new BarcodeReader
        {
            AutoRotate = true,
            Options = new DecodingOptions { TryHarder = true, PossibleFormats = [BarcodeFormat.QR_CODE] }
        };
        return lector.Decode(bitmap)?.Text;
    }
}
