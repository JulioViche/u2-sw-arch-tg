package com.eurekabank.dto;

import com.eurekabank.model.Agencia;
import java.math.BigDecimal;

/**
 * Datos de una agencia disponible, sin dependencias de JPA en el contrato.
 */
public record AgenciaDTO(
    Long idAgencia,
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
    String estado
) {
    public static AgenciaDTO fromEntity(Agencia a) {
        return new AgenciaDTO(
            a.getIdAgencia(),
            a.getCodigo(),
            a.getNombre(),
            a.getDireccion(),
            a.getCiudad(),
            a.getProvincia(),
            a.getTelefono(),
            a.getCorreo(),
            a.getLatitud(),
            a.getLongitud(),
            a.getHorario(),
            a.getServicios(),
            a.getEstado()
        );
    }
}
