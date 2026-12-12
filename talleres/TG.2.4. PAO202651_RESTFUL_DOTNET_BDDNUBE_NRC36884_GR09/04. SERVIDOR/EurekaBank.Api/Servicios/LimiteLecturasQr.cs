using System.Collections.Concurrent;

namespace EurekaBank.Api.Servicios;

/// <summary>Limita las lecturas de QR por usuario: cada imagen decodificada cuesta CPU y memoria del servidor.</summary>
public static class LimiteLecturasQr
{
    public const int MaximoPorMinuto = 20;

    // shortcut: una entrada por usuario que haya leído un QR, sin limpieza; basta para los usuarios del banco, usar caché con expiración si fueran miles.
    private static readonly ConcurrentDictionary<string, (DateTimeOffset Inicio, int Cuenta)> Ventanas = new();

    /// <summary>Registra una lectura del usuario; rechaza la petición si ya hizo el máximo en el minuto actual.</summary>
    public static void Registrar(string usuario) => Registrar(usuario, DateTimeOffset.UtcNow);

    /// <summary>La ventana empieza con la primera lectura del usuario y dura un minuto.</summary>
    internal static void Registrar(string usuario, DateTimeOffset ahora)
    {
        var ventana = Ventanas.AddOrUpdate(usuario, (ahora, 1),
            (_, v) => ahora - v.Inicio >= TimeSpan.FromMinutes(1) ? (ahora, 1) : (v.Inicio, v.Cuenta + 1));
        if (ventana.Cuenta > MaximoPorMinuto)
            throw new ArgumentException("Demasiadas lecturas de QR; espere un minuto e intente de nuevo.");
    }
}
