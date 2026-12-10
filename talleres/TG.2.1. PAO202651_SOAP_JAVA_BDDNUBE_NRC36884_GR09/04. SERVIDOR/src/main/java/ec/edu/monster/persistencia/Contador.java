package ec.edu.monster.persistencia;

import jakarta.persistence.*;

@Entity
@Table(name = "Contador")
public class Contador {
    @Id @Column(name = "vch_conttabla") String tabla;
    @Column(name = "int_contitem") int item;
}
