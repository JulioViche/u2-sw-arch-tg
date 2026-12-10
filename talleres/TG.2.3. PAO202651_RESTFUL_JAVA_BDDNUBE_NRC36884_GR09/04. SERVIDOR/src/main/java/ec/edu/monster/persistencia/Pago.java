package ec.edu.monster.persistencia;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Pago QR (tabla PagoQR). Se registra con JDBC dentro de la transacción del pago; aquí se consulta. */
@Entity
@Table(name = "PagoQR")
public class Pago {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) @Column(name = "int_pagoid") Integer id;
    @Column(name = "vch_pagoreferencia") String referencia;
    @Column(name = "chr_cliecodigo") String codigoCliente;
    @Column(name = "chr_cuenorigen") String cuentaOrigen;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "int_estid") Establecimiento establecimiento;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "int_qrid") CodigoQr codigoQr;
    @Column(name = "dec_pagoimporte") BigDecimal importe;
    @Column(name = "vch_pagomoneda") String moneda;
    @Column(name = "vch_pagoestado") String estado;
    @Column(name = "dtt_pagofecha", insertable = false, updatable = false) LocalDateTime fecha;
}
