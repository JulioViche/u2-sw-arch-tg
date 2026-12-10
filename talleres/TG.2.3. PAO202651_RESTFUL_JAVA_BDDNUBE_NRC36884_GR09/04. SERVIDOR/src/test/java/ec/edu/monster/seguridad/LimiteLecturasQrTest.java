package ec.edu.monster.seguridad;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class LimiteLecturasQrTest {

    private static final long MINUTO = 60_000;

    @Test
    void rechazaLaLecturaQueSuperaElMaximoDelMinuto() {
        long t = 1_000 * MINUTO;
        for (int i = 0; i < LimiteLecturasQr.MAXIMO_POR_MINUTO; i++) {
            LimiteLecturasQr.registrar("prueba-max", t);
        }
        assertThrows(IllegalArgumentException.class, () -> LimiteLecturasQr.registrar("prueba-max", t + 30_000));
    }

    @Test
    void elMinutoSiguienteVuelveAPermitir() {
        long t = 2_000 * MINUTO;
        for (int i = 0; i < LimiteLecturasQr.MAXIMO_POR_MINUTO; i++) {
            LimiteLecturasQr.registrar("prueba-siguiente", t);
        }
        assertDoesNotThrow(() -> LimiteLecturasQr.registrar("prueba-siguiente", t + MINUTO));
    }

    @Test
    void noSeReiniciaAlCambiarElMinutoDelReloj() {
        long t = 4_000 * MINUTO - 1_000; // segundo :59
        for (int i = 0; i < LimiteLecturasQr.MAXIMO_POR_MINUTO; i++) {
            LimiteLecturasQr.registrar("prueba-borde", t);
        }
        assertThrows(IllegalArgumentException.class, () -> LimiteLecturasQr.registrar("prueba-borde", t + 2_000));
    }

    @Test
    void cadaUsuarioTieneSuPropioLimite() {
        long t = 3_000 * MINUTO;
        for (int i = 0; i < LimiteLecturasQr.MAXIMO_POR_MINUTO; i++) {
            LimiteLecturasQr.registrar("prueba-a", t);
        }
        assertDoesNotThrow(() -> LimiteLecturasQr.registrar("prueba-b", t));
    }
}
