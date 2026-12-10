package ec.edu.monster.persistencia;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

/** Tabla Cliente (mapeo ORM del esquema existente; no se generan tablas). */
@Entity
@Table(name = "Cliente")
public class Cliente {
    @Id @Column(name = "chr_cliecodigo") String codigo;
    @Column(name = "vch_cliepaterno") String paterno;
    @Column(name = "vch_cliematerno") String materno;
    @Column(name = "vch_clienombre") String nombre;
    @Column(name = "chr_cliedni") String dni;
    @Column(name = "vch_clieciudad") String ciudad;
    @Column(name = "vch_cliedireccion") String direccion;
    @Column(name = "vch_clietelefono") String telefono;
    @Column(name = "vch_clieemail") String correo;
    @OneToMany(mappedBy = "cliente") @OrderBy("codigo") List<Cuenta> cuentas = new ArrayList<>();

    String nombreCompleto() { return (nombre.strip() + " " + paterno.strip() + " " + materno.strip()).strip(); }
}
