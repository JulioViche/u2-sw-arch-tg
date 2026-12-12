using System.Globalization;
using System.Text;

namespace EurekaBank.Cliente.Modelos;

/// <summary>Nombre de archivo para descargar el PNG del QR: qr-&lt;comercio-slug&gt;.png (o qr-&lt;token&gt;.png).</summary>
public static class ArchivoQr
{
    public static string Nombre(string? comercio, string? tokenQr)
    {
        var slug = new StringBuilder();
        foreach (var c in (comercio ?? "").Normalize(NormalizationForm.FormD).ToLowerInvariant())
        {
            if (CharUnicodeInfo.GetUnicodeCategory(c) == UnicodeCategory.NonSpacingMark) continue;
            if (c is >= 'a' and <= 'z' or >= '0' and <= '9') slug.Append(c);
            else if (slug.Length > 0 && slug[^1] != '-') slug.Append('-');
        }
        var texto = slug.ToString().Trim('-');
        if (texto.Length == 0)
            texto = new string((tokenQr ?? "").Where(char.IsAsciiLetterOrDigit).Take(8).ToArray()).ToLowerInvariant();
        return "qr-" + (texto.Length == 0 ? "comercio" : texto) + ".png";
    }
}
