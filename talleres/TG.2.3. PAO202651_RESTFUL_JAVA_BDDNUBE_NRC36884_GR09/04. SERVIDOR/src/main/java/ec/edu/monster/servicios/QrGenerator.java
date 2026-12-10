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

    /** Decodifica el texto de un QR contenido en una imagen (PNG/JPG). */
    public String decodificar(byte[] imagen) {
        java.awt.image.BufferedImage img = leerImagenAcotada(imagen);
        if (img == null) throw new IllegalArgumentException("El archivo no es una imagen válida (PNG o JPG).");
        Map<com.google.zxing.DecodeHintType, Object> hints = new EnumMap<>(com.google.zxing.DecodeHintType.class);
        hints.put(com.google.zxing.DecodeHintType.TRY_HARDER, Boolean.TRUE);
        hints.put(com.google.zxing.DecodeHintType.POSSIBLE_FORMATS, java.util.List.of(BarcodeFormat.QR_CODE));
        try {
            com.google.zxing.BinaryBitmap bitmap = new com.google.zxing.BinaryBitmap(new com.google.zxing.common.HybridBinarizer(
                    new com.google.zxing.client.j2se.BufferedImageLuminanceSource(img)));
            return new com.google.zxing.MultiFormatReader().decode(bitmap, hints).getText();
        } catch (com.google.zxing.NotFoundException e) {
            throw new IllegalArgumentException("No se encontró un código QR legible en la imagen.");
        }
    }

    /** Máximo de píxeles a decodificar (igual que los servidores .NET): un PNG de pocos KB puede declarar dimensiones enormes. */
    static final long MAX_PIXELES = 40_000_000L;

    /** Lee la imagen solo si su cabecera declara un tamaño razonable; null si no es una imagen legible. */
    static java.awt.image.BufferedImage leerImagenAcotada(byte[] imagen) {
        try (javax.imageio.stream.ImageInputStream in = javax.imageio.ImageIO.createImageInputStream(new java.io.ByteArrayInputStream(imagen))) {
            if (in == null) return null;
            java.util.Iterator<javax.imageio.ImageReader> lectores = javax.imageio.ImageIO.getImageReaders(in);
            if (!lectores.hasNext()) return null;
            javax.imageio.ImageReader lector = lectores.next();
            try {
                lector.setInput(in, true, true);
                if ((long) lector.getWidth(0) * lector.getHeight(0) > MAX_PIXELES) {
                    throw new IllegalArgumentException("La imagen es demasiado grande; envíe una foto de menor resolución.");
                }
                return lector.read(0);
            } finally {
                lector.dispose();
            }
        } catch (java.io.IOException e) {
            return null;
        }
    }
}
