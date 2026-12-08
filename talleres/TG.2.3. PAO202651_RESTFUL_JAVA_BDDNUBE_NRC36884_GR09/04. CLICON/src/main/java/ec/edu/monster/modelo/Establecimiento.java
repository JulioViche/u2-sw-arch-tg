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
}
