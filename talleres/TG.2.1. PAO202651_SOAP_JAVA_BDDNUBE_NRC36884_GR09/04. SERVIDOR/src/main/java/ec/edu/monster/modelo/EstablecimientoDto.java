package ec.edu.monster.modelo;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "establecimiento")
public class EstablecimientoDto {
    private int idEstablecimiento;
    private String nombre;
    private String ruc;
    private String direccion;
    private String telefono;
    private String correo;
    private String cuentaReceptora;
    private String tokenQr;
    private String estado;

    public EstablecimientoDto() { }

    public EstablecimientoDto(int idEstablecimiento, String nombre, String ruc, String direccion,
                              String telefono, String correo, String cuentaReceptora,
                              String tokenQr, String estado) {
        this.idEstablecimiento = idEstablecimiento;
        this.nombre = nombre;
        this.ruc = ruc;
        this.direccion = direccion;
        this.telefono = telefono;
        this.correo = correo;
        this.cuentaReceptora = cuentaReceptora;
        this.tokenQr = tokenQr;
        this.estado = estado;
    }

    public int getIdEstablecimiento() { return idEstablecimiento; }
    public void setIdEstablecimiento(int idEstablecimiento) { this.idEstablecimiento = idEstablecimiento; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getRuc() { return ruc; }
    public void setRuc(String ruc) { this.ruc = ruc; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getCuentaReceptora() { return cuentaReceptora; }
    public void setCuentaReceptora(String cuentaReceptora) { this.cuentaReceptora = cuentaReceptora; }
    public String getTokenQr() { return tokenQr; }
    public void setTokenQr(String tokenQr) { this.tokenQr = tokenQr; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
