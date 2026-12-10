package ec.edu.monster.persistencia;

import jakarta.persistence.*;

@Entity
@Table(name = "Credenciales")
public class Credencial {
    @Id @Column(name = "usuario") String usuario;
    @Column(name = "contrasena") String contrasena;
    @Column(name = "chr_cliecodigo") String codigoCliente;
    @Column(name = "vch_rol") String rol;
}
