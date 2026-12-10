package ec.edu.monster.persistencia;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "CodigoQR")
public class CodigoQr {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) @Column(name = "int_qrid") Integer id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "int_estid") Establecimiento establecimiento;
    @Column(name = "chr_qrtoken") String token;
    @Column(name = "vch_qrestado") String estado;
    @Column(name = "dtt_qrcreacion", insertable = false, updatable = false) LocalDateTime creacion;
    @Column(name = "dtt_qrexpiracion") LocalDateTime expiracion;
}
