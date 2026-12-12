package ec.edu.monster.modelo;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class EstablecimientoTest {
    @Test
    public void nombreArchivoQrUsaSlugDelComercioOPrefijoDelToken() {
        assertEquals("qr-cafeteria-el-nandu-s-a.png", Establecimiento.nombreArchivoQr("Cafetería «El Ñandú» S.A.", "abc"));
        assertEquals("qr-3f2a91bc.png", Establecimiento.nombreArchivoQr("  ", "3F2A-91bc-ffff"));
        assertEquals("qr-comercio.png", Establecimiento.nombreArchivoQr(null, null));
    }
}
