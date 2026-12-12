package ec.edu.monster.modelo;

public record Establecimiento(
        int idEstablecimiento,
        String nombre,
        String ruc,
        String direccion,
        String telefono,
        String correo,
        String cuentaReceptora,
        String tokenQr,
        String estado) {

    /** qr-<nombre-slug>.png, o qr-<prefijo-token>.png si el nombre no deja nada. */
    public static String nombreArchivoQr(String nombre, String tokenQr) {
        String slug = nombre == null ? "" : java.text.Normalizer.normalize(nombre, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(java.util.Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        if (slug.isEmpty()) {
            String t = tokenQr == null ? "" : tokenQr.replaceAll("[^A-Za-z0-9]", "").toLowerCase(java.util.Locale.ROOT);
            slug = t.isEmpty() ? "comercio" : t.substring(0, Math.min(8, t.length()));
        }
        return "qr-" + (slug.length() > 60 ? slug.substring(0, 60).replaceAll("-+$", "") : slug) + ".png";
    }
}
