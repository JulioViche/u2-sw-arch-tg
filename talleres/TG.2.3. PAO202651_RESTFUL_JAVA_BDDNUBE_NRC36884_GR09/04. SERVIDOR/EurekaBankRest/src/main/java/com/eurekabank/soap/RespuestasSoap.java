package com.eurekabank.soap;

import com.eurekabank.dto.AgenciaDTO;
import com.eurekabank.dto.TasaCambioDTO;
import com.eurekabank.model.*;
import java.math.BigDecimal;
import java.util.Objects;

/** Tipos XML del contrato público, separados de las entidades JPA. */
public final class RespuestasSoap {
    private RespuestasSoap() {}

    public static class Sesion {
        public String nombre;
        public String rol;
        public String csrfToken;

        public Sesion() {}

        Sesion(String nombre, String rol, String csrfToken) {
            this.nombre = nombre;
            this.rol = rol;
            this.csrfToken = csrfToken;
        }
    }

    public static class Perfil {
        public String identificacion;
        public String nombre;
        public String correo;
        public String telefono;

        public Perfil() {}

        Perfil(Cliente cliente) {
            identificacion = cliente.getIdentificacion();
            nombre = cliente.getNombreCompleto();
            correo = cliente.getCorreo();
            telefono = cliente.getTelefono();
        }
    }

    public static class CuentaVista {
        public Long idCuenta;
        public String numeroCuenta;
        public String tipo;
        public BigDecimal saldo;
        public String moneda;
        public String estado;

        public CuentaVista() {}

        CuentaVista(Cuenta cuenta) {
            idCuenta = cuenta.getIdCuenta();
            numeroCuenta = cuenta.getNumeroCuenta();
            tipo = cuenta.getTipo();
            saldo = cuenta.getSaldo();
            moneda = cuenta.getMoneda();
            estado = cuenta.getEstado();
        }
    }

    public static class MovimientoVista {
        public Long idMovimiento;
        public String tipo;
        public BigDecimal valor;
        public String fecha;
        public String descripcion;
        public BigDecimal saldoResultante;

        public MovimientoVista() {}

        MovimientoVista(Movimiento movimiento) {
            idMovimiento = movimiento.getIdMovimiento();
            tipo = movimiento.getTipo();
            valor = movimiento.getValor();
            fecha = Objects.toString(movimiento.getFecha(), null);
            descripcion = movimiento.getDescripcion();
            saldoResultante = movimiento.getSaldoResultante();
        }
    }

    public static class Conversion {
        public String monedaOrigen;
        public String monedaDestino;
        public BigDecimal tasa;
        public String fechaReferencia;
        public BigDecimal importeOriginal;
        public BigDecimal importeConvertido;
        public boolean mismaMoneda;

        public Conversion() {}

        Conversion(TasaCambioDTO dto) {
            monedaOrigen = dto.monedaOrigen();
            monedaDestino = dto.monedaDestino();
            tasa = dto.tasa();
            fechaReferencia = dto.fechaReferencia();
            importeOriginal = dto.importeOriginal();
            importeConvertido = dto.importeConvertido();
            mismaMoneda = dto.mismaMoneda();
        }
    }

    public static class Comercio {
        public Long idEstablecimiento;
        public String nombre;
        public String ruc;
        public String direccion;

        public Comercio() {}

        Comercio(Establecimiento comercio) {
            idEstablecimiento = comercio.getIdEstablecimiento();
            nombre = comercio.getNombre();
            ruc = comercio.getRuc();
            direccion = comercio.getDireccion();
        }
    }

    public static class PagoPendiente {
        public Comercio comercio;
        public String claveIdempotencia;

        public PagoPendiente() {}

        PagoPendiente(Establecimiento comercio, String claveIdempotencia) {
            this.comercio = new Comercio(comercio);
            this.claveIdempotencia = claveIdempotencia;
        }
    }

    public static class CodigoQr {
        public Long idQr;
        public Comercio comercio;
        public String token;
        public String estado;
        public String fechaExpiracion;

        public CodigoQr() {}

        CodigoQr(CodigoQR codigo) {
            idQr = codigo.getIdQR();
            comercio = new Comercio(codigo.getEstablecimiento());
            token = codigo.getToken();
            estado = codigo.getEstado();
            fechaExpiracion = Objects.toString(codigo.getFechaExpiracion(), null);
        }
    }

    public static class PagoVista {
        public String referencia;
        public Comercio comercio;
        public String numeroCuenta;
        public BigDecimal importe;
        public String moneda;
        public String estado;
        public String fechaPago;

        public PagoVista() {}

        PagoVista(Pago pago) {
            referencia = pago.getReferencia();
            comercio = new Comercio(pago.getEstablecimiento());
            numeroCuenta = pago.getCuentaOrigen().getNumeroCuenta();
            importe = pago.getImporte();
            moneda = pago.getMoneda();
            estado = pago.getEstado();
            fechaPago = Objects.toString(pago.getFechaPago(), null);
        }
    }

    public static class AgenciaVista {
        public Long idAgencia;
        public String codigo;
        public String nombre;
        public String direccion;
        public String ciudad;
        public String provincia;
        public String telefono;
        public String correo;
        public BigDecimal latitud;
        public BigDecimal longitud;
        public String horario;
        public String servicios;
        public String estado;

        public AgenciaVista() {}

        AgenciaVista(AgenciaDTO dto) {
            idAgencia = dto.idAgencia();
            codigo = dto.codigo();
            nombre = dto.nombre();
            direccion = dto.direccion();
            ciudad = dto.ciudad();
            provincia = dto.provincia();
            telefono = dto.telefono();
            correo = dto.correo();
            latitud = dto.latitud();
            longitud = dto.longitud();
            horario = dto.horario();
            servicios = dto.servicios();
            estado = dto.estado();
        }
    }
}
