package ec.edu.monster.modelo;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "tasaCambio")
public class TasaCambioDto {
    private String origen;
    private String destino;
    private BigDecimal tasa;
    private String fecha;
    private BigDecimal montoOriginal;
    private BigDecimal montoConvertido;

    public TasaCambioDto() { }

    public TasaCambioDto(String origen, String destino, BigDecimal tasa, String fecha,
                         BigDecimal montoOriginal, BigDecimal montoConvertido) {
        this.origen = origen;
        this.destino = destino;
        this.tasa = tasa;
        this.fecha = fecha;
        this.montoOriginal = montoOriginal;
        this.montoConvertido = montoConvertido;
    }

    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }
    public String getDestino() { return destino; }
    public void setDestino(String destino) { this.destino = destino; }
    public BigDecimal getTasa() { return tasa; }
    public void setTasa(BigDecimal tasa) { this.tasa = tasa; }
    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }
    public BigDecimal getMontoOriginal() { return montoOriginal; }
    public void setMontoOriginal(BigDecimal montoOriginal) { this.montoOriginal = montoOriginal; }
    public BigDecimal getMontoConvertido() { return montoConvertido; }
    public void setMontoConvertido(BigDecimal montoConvertido) { this.montoConvertido = montoConvertido; }
}
