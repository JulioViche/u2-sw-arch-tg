package ec.edu.monster.seguridad;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PasswordHasher {
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String PREFIX = "pbkdf2-sha256";
    private static final int ITERATIONS = 600_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;

    private static final java.security.SecureRandom ALEATORIO = new java.security.SecureRandom();

    private PasswordHasher() { }

    /** Hash para guardar en Credenciales: pbkdf2-sha256$iteraciones$sal$hash (base64url). */
    public static String crear(char[] contrasena) {
        byte[] sal = new byte[SALT_BYTES];
        ALEATORIO.nextBytes(sal);
        Base64.Encoder b64 = Base64.getUrlEncoder().withoutPadding();
        return PREFIX + "$" + ITERATIONS + "$" + b64.encodeToString(sal) + "$" + b64.encodeToString(derivar(contrasena, sal, ITERATIONS));
    }

    public static boolean verificar(char[] contrasena, String hashGuardado) {
        if (contrasena == null || hashGuardado == null) return false;
        String[] partes = hashGuardado.trim().split("\\$", -1);
        if (partes.length != 4 || !PREFIX.equals(partes[0])) return false;
        try {
            int iteraciones = Integer.parseInt(partes[1]);
            byte[] sal = Base64.getUrlDecoder().decode(partes[2]);
            byte[] hashEsperado = Base64.getUrlDecoder().decode(partes[3].trim());
            if (iteraciones != ITERATIONS || sal.length != SALT_BYTES || hashEsperado.length != KEY_BITS / 8) return false;
            return MessageDigest.isEqual(hashEsperado, derivar(contrasena, sal, iteraciones));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derivar(char[] contrasena, byte[] sal, int iteraciones) {
        PBEKeySpec spec = new PBEKeySpec(contrasena, sal, iteraciones, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo procesar la credencial.", e);
        } finally {
            spec.clearPassword();
        }
    }
}
