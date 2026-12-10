package ec.edu.monster.persistencia;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "Cuenta")
public class Cuenta {
    @Id @Column(name = "chr_cuencodigo") String codigo;
    @Column(name = "chr_monecodigo") String moneda;
    @Column(name = "chr_sucucodigo") String sucursal;
    @Column(name = "chr_emplcreacuenta") String empleadoCreacion;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "chr_cliecodigo") Cliente cliente;
    @Column(name = "dec_cuensaldo") BigDecimal saldo;
    @Column(name = "dtt_cuenfechacreacion") LocalDate fechaCreacion;
    @Column(name = "vch_cuenestado") String estado;
    @Column(name = "int_cuencontmov") int contadorMovimientos;
    @Column(name = "chr_cuenclave") String clave;
}
