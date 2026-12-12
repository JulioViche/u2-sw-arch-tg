package ec.edu.monster.seguridad;

import java.util.concurrent.ConcurrentHashMap;

/** Limita las lecturas de QR por usuario: cada imagen decodificada cuesta CPU y memoria del servidor. */
public final class LimiteLecturasQr {

    public static final int MAXIMO_POR_MINUTO = 20;

    // shortcut: una entrada por usuario que haya leído un QR, sin limpieza; basta para los usuarios del banco, usar caché con expiración si fueran miles.
    private static final ConcurrentHashMap<String, long[]> VENTANAS = new ConcurrentHashMap<>();

    private LimiteLecturasQr() {
    }

    /** Registra una lectura del usuario; rechaza la petición si ya hizo el máximo en el minuto actual. */
    public static void registrar(String usuario) {
        registrar(usuario, System.currentTimeMillis());
    }

    /** La ventana empieza con la primera lectura del usuario y dura un minuto. */
    static void registrar(String usuario, long ahoraMs) {
        long[] ventana = VENTANAS.compute(usuario, (k, v) ->
                v == null || ahoraMs - v[0] >= 60_000 ? new long[] {ahoraMs, 1} : new long[] {v[0], v[1] + 1});
        if (ventana[1] > MAXIMO_POR_MINUTO) {
            throw new IllegalArgumentException("Demasiadas lecturas de QR; espere un minuto e intente de nuevo.");
        }
    }
}
