using System.Text.Json;
using ec.edu.monster.Modelos;

namespace ec.edu.monster.Servicios;

public sealed class FrankfurterClient
{
    private const string BaseUrl = "https://api.frankfurter.dev/v2/rate/";
    private static readonly HttpClient Http = new() { Timeout = TimeSpan.FromSeconds(15) };

    public async Task<TasaCambio> ConvertirAsync(string origen, string destino, decimal monto)
    {
        if (string.IsNullOrWhiteSpace(origen) || string.IsNullOrWhiteSpace(destino))
            throw new ArgumentException("Las monedas origen y destino son obligatorias.");
        if (monto <= 0)
            throw new ArgumentException("El monto a convertir debe ser mayor que cero.");

        var orig = origen.Trim().ToUpperInvariant();
        var dest = destino.Trim().ToUpperInvariant();
        if (orig == dest)
        {
            var norm = Math.Round(monto, 2, MidpointRounding.AwayFromZero);
            return new TasaCambio(orig, dest, 1.0m, DateTime.UtcNow.ToString("yyyy-MM-dd"), norm, norm);
        }

        var url = $"{BaseUrl}{orig.ToLowerInvariant()}/{dest.ToLowerInvariant()}";
        using var response = await Http.GetAsync(url);
        if (!response.IsSuccessStatusCode)
            throw new InvalidOperationException($"Frankfurter API respondió con HTTP {(int)response.StatusCode}.");

        var json = await response.Content.ReadAsStringAsync();
        using var doc = JsonDocument.Parse(json);
        if (!doc.RootElement.TryGetProperty("rate", out var rateProp))
            throw new InvalidOperationException("Respuesta inválida de Frankfurter API.");

        var tasa = rateProp.GetDecimal();
        var fecha = doc.RootElement.TryGetProperty("date", out var dateProp) && dateProp.ValueKind == JsonValueKind.String
            ? dateProp.GetString() ?? DateTime.UtcNow.ToString("yyyy-MM-dd")
            : DateTime.UtcNow.ToString("yyyy-MM-dd");

        var convertido = Math.Round(monto * tasa, 2, MidpointRounding.AwayFromZero);
        return new TasaCambio(orig, dest, tasa, fecha, Math.Round(monto, 2, MidpointRounding.AwayFromZero), convertido);
    }
}
