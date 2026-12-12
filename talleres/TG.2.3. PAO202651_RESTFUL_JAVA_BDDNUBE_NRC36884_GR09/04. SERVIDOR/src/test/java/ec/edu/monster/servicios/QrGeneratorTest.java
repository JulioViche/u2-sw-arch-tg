package ec.edu.monster.servicios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.Base64;
import java.util.zip.CRC32;
import org.junit.jupiter.api.Test;

class QrGeneratorTest {

    private final QrGenerator qr = new QrGenerator();

    @Test
    void leeElQrQueGenera() {
        byte[] png = Base64.getDecoder().decode(qr.generarPngBase64("a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0"));
        assertTrue(qr.decodificar(png).endsWith("a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0"));
    }

    @Test
    void rechazaImagenQueDeclaraDemasiadosPixeles() {
        // PNG de pocos bytes cuya cabecera declara 50 000 x 50 000 px: decodificarlo agotaría la memoria.
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> qr.decodificar(pngConCabecera(50_000, 50_000)));
        assertTrue(e.getMessage().contains("demasiado grande"));
    }

    @Test
    void rechazaBytesQueNoSonImagen() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> qr.decodificar("no es una imagen".getBytes()));
        assertEquals("El archivo no es una imagen válida (PNG o JPG).", e.getMessage());
    }

    private static byte[] pngConCabecera(int ancho, int alto) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n'});
        bloque(out, "IHDR", ByteBuffer.allocate(13).putInt(ancho).putInt(alto).put((byte) 8).put((byte) 0)
                .put((byte) 0).put((byte) 0).put((byte) 0).array());
        bloque(out, "IEND", new byte[0]);
        return out.toByteArray();
    }

    private static void bloque(ByteArrayOutputStream out, String tipo, byte[] datos) throws Exception {
        CRC32 crc = new CRC32();
        crc.update(tipo.getBytes());
        crc.update(datos);
        out.write(ByteBuffer.allocate(4).putInt(datos.length).array());
        out.write(tipo.getBytes());
        out.write(datos);
        out.write(ByteBuffer.allocate(4).putInt((int) crc.getValue()).array());
    }
}
