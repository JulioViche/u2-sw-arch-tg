package ec.edu.monster.persistencia;

import jakarta.persistence.*;

@Entity
@Table(name = "Establecimiento")
public class Establecimiento {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) @Column(name = "int_estid") Integer id;
    @Column(name = "vch_estnombre") String nombre;
    @Column(name = "vch_estruc") String ruc;
    @Column(name = "vch_estdireccion") String direccion;
    @Column(name = "vch_esttelefono") String telefono;
    @Column(name = "vch_estcorreo") String correo;
    @Column(name = "chr_cuencodigo") String cuentaReceptora;
    @Column(name = "vch_estestado") String estado;
}
