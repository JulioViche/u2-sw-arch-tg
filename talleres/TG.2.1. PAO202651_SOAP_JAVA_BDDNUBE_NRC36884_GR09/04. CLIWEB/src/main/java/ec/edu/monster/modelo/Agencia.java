package ec.edu.monster.modelo;

import java.math.BigDecimal;

public record Agencia(
        String codigo,
        String nombre,
        String direccion,
        String ciudad,
        String provincia,
        String telefono,
        String correo,
        BigDecimal latitud,
        BigDecimal longitud,
        String horario,
        String servicios,
        String estado) {
}
