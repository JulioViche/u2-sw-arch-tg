package ec.edu.monster.modelo;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "pagoQr")
public class PagoQrDto {
    private String referencia;
    private String cuentaOrigen;
    private String establecimiento;
    private BigDecimal importe;
    private String moneda;
    private String estado;
    private String fecha;

    public PagoQrDto() { }

    public PagoQrDto(String referencia, String cuentaOrigen, String establecimiento,
                     BigDecimal importe, String moneda, String estado, String fecha) {
        this.referencia = referencia;
        this.cuentaOrigen = cuentaOrigen;
        this.establecimiento = establecimiento;
        this.importe = importe;
        this.moneda = moneda;
        this.estado = estado;
        this.fecha = fecha;
    }

    public String getReferencia() { return referencia; }
    public void setReferencia(String referencia) { this.referencia = referencia; }
    public String getCuentaOrigen() { return cuentaOrigen; }
    public void setCuentaOrigen(String cuentaOrigen) { this.cuentaOrigen = cuentaOrigen; }
    public String getEstablecimiento() { return establecimiento; }
    public void setEstablecimiento(String establecimiento) { this.establecimiento = establecimiento; }
    public BigDecimal getImporte() { return importe; }
    public void setImporte(BigDecimal importe) { this.importe = importe; }
    public String getMoneda() { return moneda; }
    public void setMoneda(String moneda) { this.moneda = moneda; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }
}
