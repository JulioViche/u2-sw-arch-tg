package ec.edu.monster.modelo;

import java.math.BigDecimal;

/** Agencia con su ubicación, tal como la devuelve listarAgencias: solo los campos que usa el mapa. */
public record Agencia(String codigo, String nombre, String direccion, String ciudad, String provincia,
                      String telefono, String horario, String servicios, BigDecimal latitud, BigDecimal longitud) {
}
