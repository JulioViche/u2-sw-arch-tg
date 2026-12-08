package ec.edu.monster.servicios;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.EnumMap;
import java.util.Map;

/**
 * Generador de códigos QR en formato PNG (Base64) mediante ZXing.
 */
public final class QrGenerator {
    private static final int DEFAULT_SIZE = 280;

    public String generarPngBase64(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("El token QR no puede estar vacío.");
        }
        String contenido = token.startsWith("EUREKABANK|PAY|") ? token : "EUREKABANK|PAY|" + token.trim();
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.MARGIN, 2);
            hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());

            BitMatrix matrix = new MultiFormatWriter().encode(
                    contenido, BarcodeFormat.QR_CODE, DEFAULT_SIZE, DEFAULT_SIZE, hints);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", output);
            return Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (Exception e) {
            throw new IllegalStateException("Error al generar la imagen QR.", e);
        }
    }
}
