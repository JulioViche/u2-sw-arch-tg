package ec.edu.monster.persistencia;

import jakarta.persistence.*;

@Entity
@Table(name = "Sucursal")
public class Sucursal {
    @Id @Column(name = "chr_sucucodigo") String codigo;
    @Column(name = "int_sucucontcuenta") int contadorCuentas;
}
