package ec.edu.monster.modelo;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PagoQrTest {
    @Test
    public void tokenDeQrQuitaPrefijoYEspacios() {
        assertEquals("ABC123", PagoQr.tokenDeQr("EUREKABANK|PAY|ABC123"));
        assertEquals("ABC123", PagoQr.tokenDeQr("  EUREKABANK|PAY| ABC123 \n"));
        assertEquals("ABC123", PagoQr.tokenDeQr(" ABC123 "));
        assertEquals("", PagoQr.tokenDeQr(null));
    }
}
