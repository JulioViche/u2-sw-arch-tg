package ec.edu.monster.modelo;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Tipos SOAP del perfil, la administración de comercios/QR, los comprobantes y los clientes. */
public final class Administracion {
    private Administracion() { }

    @XmlAccessorType(XmlAccessType.FIELD) @XmlType(name = "perfil")
    public static class Perfil {
        public String codigoCliente, usuario, nombre, identificacion, ciudad, direccion, telefono, correo, rol;
    }

    @XmlAccessorType(XmlAccessType.FIELD) @XmlType(name = "codigoQr")
    public static class CodigoQr {
        public long idQr;
        public int idEstablecimiento;
        public String establecimiento, tokenQr, estado, creacion, expiracion;
    }

    @XmlAccessorType(XmlAccessType.FIELD) @XmlType(name = "comercioRegistrado")
    public static class ComercioRegistrado {
        public int idEstablecimiento;
        public String nombre, ruc, cuentaReceptora, tokenQr, estado;
    }

    @XmlAccessorType(XmlAccessType.FIELD) @XmlType(name = "comprobanteQr")
    public static class Comprobante {
        public String referencia, fecha, establecimiento, ruc, cuentaOrigen, cuentaDestino;
        public BigDecimal importe;
        public String moneda, estado;
    }

    /** QR dinámico: el importe lo fija el servidor; contenido es el texto que va dentro del QR. */
    @XmlAccessorType(XmlAccessType.FIELD) @XmlType(name = "solicitudPago")
    public static class SolicitudPago {
        public String token, contenido;
        public int idEstablecimiento;
        public String establecimiento, ruc;
        public BigDecimal importe;
        public String moneda, expira;
        public boolean pagada, vigente;
        public String qrBase64;
    }

    @XmlAccessorType(XmlAccessType.FIELD) @XmlType(name = "clienteResumen")
    public static class ClienteResumen {
        public String codigo, nombreCompleto, dni, ciudad, telefono, correo, usuario;
        public int cuentas;
    }

    @XmlAccessorType(XmlAccessType.FIELD) @XmlType(name = "clienteDetalle")
    public static class ClienteDetalle {
        public String codigo, paterno, materno, nombre, dni, ciudad, direccion, telefono, correo, usuario, rol;
        public List<CuentaDto> cuentas = new ArrayList<>();
    }

    @XmlAccessorType(XmlAccessType.FIELD) @XmlType(name = "clienteRegistrado")
    public static class ClienteRegistrado {
        public String codigo, nombreCompleto, cuenta, moneda, usuario;
    }

    /** Copia los valores del mapa (que arma el repositorio JPA) en los campos del mismo nombre. */
    @SuppressWarnings("unchecked")
    public static <T> T de(Map<String, Object> datos, T destino) {
        try {
            for (Field f : destino.getClass().getFields()) {
                Object v = datos.get(f.getName());
                if (v == null) continue;
                Class<?> t = f.getType();
                if (t == String.class) f.set(destino, String.valueOf(v));
                else if (t == int.class) f.setInt(destino, ((Number) v).intValue());
                else if (t == long.class) f.setLong(destino, ((Number) v).longValue());
                else if (t == boolean.class) f.setBoolean(destino, Boolean.parseBoolean(String.valueOf(v)));
                else if (t == BigDecimal.class) f.set(destino, v instanceof BigDecimal b ? b : new BigDecimal(String.valueOf(v)));
                else if (t == List.class) {
                    List<CuentaDto> cuentas = new ArrayList<>();
                    for (Map<String, Object> c : (List<Map<String, Object>>) v)
                        cuentas.add(new CuentaDto((String) c.get("numero"), (String) c.get("moneda"), (BigDecimal) c.get("saldo")));
                    f.set(destino, cuentas);
                }
            }
            return destino;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
