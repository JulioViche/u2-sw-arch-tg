package com.eurekabank.service;

import com.eurekabank.config.JpaUtil;
import com.eurekabank.model.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.NoResultException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Servicio transaccional ACID para procesar y anular pagos mediante codigos QR.
 */
public class PagoService {

    public String procesarPago(
        Long idCliente,
        Long idCuentaOrigen,
        String tokenQR,
        BigDecimal importe,
        String claveIdempotencia
    ) {
        validarImporte(importe);
        if (idCliente == null || idCuentaOrigen == null || tokenQR == null || tokenQR.isBlank()
            || claveIdempotencia == null || claveIdempotencia.isBlank()) {
            throw new IllegalArgumentException("Datos del pago incompletos");
        }

        EntityManager em = JpaUtil.getEntityManager();
        try {
            em.getTransaction().begin();

            // 1. Verificar idempotencia antes de ejecutar la transferencia
            Pago pagoExistente = em.createQuery(
                "SELECT p FROM Pago p WHERE p.claveIdempotencia = :clave",
                Pago.class)
                .setParameter("clave", claveIdempotencia)
                .getResultStream()
                .findFirst()
                .orElse(null);
            if (pagoExistente != null) {
                throw new IllegalStateException("La solicitud de pago ya fue procesada");
            }

            // 2. Recuperar y validar el codigo QR y su establecimiento
            CodigoQR qr;
            try {
                qr = em.createQuery(
                    "SELECT q FROM CodigoQR q "
                    + "JOIN FETCH q.establecimiento e "
                    + "WHERE q.token = :token",
                    CodigoQR.class)
                    .setParameter("token", tokenQR)
                    .getSingleResult();
            } catch (NoResultException e) {
                throw new IllegalArgumentException("Código QR inexistente");
            }

            if (!"ACTIVO".equals(qr.getEstado())) {
                throw new IllegalArgumentException("Código QR inactivo");
            }
            if (qr.getFechaExpiracion() != null && qr.getFechaExpiracion().isBefore(LocalDateTime.now())) {
                throw new IllegalArgumentException("Código QR expirado");
            }
            Establecimiento comercio = qr.getEstablecimiento();
            if (!"ACTIVO".equals(comercio.getEstado())) {
                throw new IllegalArgumentException("Establecimiento inactivo");
            }

            Long idCuentaDestino = comercio.getCuentaReceptora().getIdCuenta();
            if (idCuentaOrigen.equals(idCuentaDestino)) {
                throw new IllegalArgumentException("Las cuentas de origen y destino no pueden ser iguales");
            }

            // 3. Bloqueo pesimista en orden ascendente para evitar deadlocks
            Cuenta[] bloqueadas = bloquearCuentasEnOrden(em, idCuentaOrigen, idCuentaDestino);
            Cuenta origen = bloqueadas[0];
            Cuenta destino = bloqueadas[1];

            // 4. Validaciones bancarias y de propiedad
            if (origen == null || destino == null) {
                throw new IllegalArgumentException("No se encontraron las cuentas");
            }
            if (!origen.getCliente().getIdCliente().equals(idCliente)) {
                throw new SecurityException("La cuenta seleccionada no pertenece al cliente autenticado");
            }
            if (!"ACTIVA".equals(origen.getEstado()) || !"ACTIVA".equals(destino.getEstado())) {
                throw new IllegalArgumentException("Alguna de las cuentas está inactiva");
            }
            if (!origen.getMoneda().equals(destino.getMoneda())) {
                throw new IllegalArgumentException("Las monedas de origen y destino no coinciden");
            }
            if (!"USD".equals(origen.getMoneda())) {
                throw new IllegalArgumentException("Moneda no habilitada para pagos QR");
            }
            if (origen.getSaldo().compareTo(importe) < 0) {
                throw new IllegalArgumentException("Saldo insuficiente");
            }

            // 5. Debito y credito atomicos
            BigDecimal saldoOrigen = origen.getSaldo().subtract(importe);
            BigDecimal saldoDestino = destino.getSaldo().add(importe);
            origen.setSaldo(saldoOrigen);
            destino.setSaldo(saldoDestino);

            String referencia = "EB-" + UUID.randomUUID().toString().substring(0, 18).toUpperCase();

            Pago pago = new Pago();
            pago.setReferencia(referencia);
            pago.setCliente(em.getReference(Cliente.class, idCliente));
            pago.setCuentaOrigen(origen);
            pago.setEstablecimiento(comercio);
            pago.setCodigoQR(qr);
            pago.setImporte(importe);
            pago.setMoneda(origen.getMoneda());
            pago.setEstado("CONFIRMADO");
            pago.setClaveIdempotencia(claveIdempotencia);
            pago.setFechaPago(LocalDateTime.now());
            em.persist(pago);

            registrarMovimiento(em, origen, "PAGO_QR_SALIDA", importe, "Pago QR a " + comercio.getNombre(), saldoOrigen);
            registrarMovimiento(em, destino, "PAGO_QR_ENTRADA", importe, "Pago recibido: " + referencia, saldoDestino);

            em.getTransaction().commit();
            return referencia;
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw new RuntimeException("Error interno al procesar el pago QR", e);
        } finally {
            em.close();
        }
    }

    /**
     * RF21: Anulacion/reversion autorizada y auditada de un pago QR confirmado.
     */
    public void anularPago(String referencia, Long idCliente) {
        if (referencia == null || referencia.isBlank() || idCliente == null) {
            throw new IllegalArgumentException("Referencia de pago inválida");
        }

        EntityManager em = JpaUtil.getEntityManager();
        try {
            em.getTransaction().begin();

            Pago pago;
            try {
                pago = em.createQuery(
                    "SELECT p FROM Pago p WHERE p.referencia = :ref AND p.cliente.idCliente = :cliente",
                    Pago.class)
                    .setParameter("ref", referencia.trim())
                    .setParameter("cliente", idCliente)
                    .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                    .getSingleResult();
            } catch (NoResultException e) {
                throw new SecurityException("No está autorizado para anular este pago");
            }
            if (!"CONFIRMADO".equals(pago.getEstado())) {
                throw new IllegalStateException("Solo se pueden anular pagos en estado CONFIRMADO");
            }

            Long idCuentaCliente = pago.getCuentaOrigen().getIdCuenta();
            Long idCuentaComercio = pago.getEstablecimiento().getCuentaReceptora().getIdCuenta();

            Cuenta[] bloqueadas = bloquearCuentasEnOrden(em, idCuentaCliente, idCuentaComercio);
            Cuenta cuentaCliente = bloqueadas[0];
            Cuenta cuentaComercio = bloqueadas[1];

            if (!"ACTIVA".equals(cuentaCliente.getEstado()) || !"ACTIVA".equals(cuentaComercio.getEstado())) {
                throw new IllegalArgumentException("Las cuentas deben estar activas para ejecutar la anulación");
            }
            if (cuentaComercio.getSaldo().compareTo(pago.getImporte()) < 0) {
                throw new IllegalStateException("El establecimiento no dispone de saldo para revertir el pago");
            }

            BigDecimal nuevoSaldoCliente = cuentaCliente.getSaldo().add(pago.getImporte());
            BigDecimal nuevoSaldoComercio = cuentaComercio.getSaldo().subtract(pago.getImporte());

            cuentaCliente.setSaldo(nuevoSaldoCliente);
            cuentaComercio.setSaldo(nuevoSaldoComercio);
            pago.setEstado("ANULADO");

            registrarMovimiento(
                em,
                cuentaComercio,
                "REVERSO_QR_SALIDA",
                pago.getImporte(),
                "Anulación pago QR: " + pago.getReferencia(),
                nuevoSaldoComercio
            );
            registrarMovimiento(
                em,
                cuentaCliente,
                "REVERSO_QR_ENTRADA",
                pago.getImporte(),
                "Reverso pago QR: " + pago.getReferencia(),
                nuevoSaldoCliente
            );

            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw new RuntimeException("Error interno al anular el pago QR", e);
        } finally {
            em.close();
        }
    }

    private Cuenta[] bloquearCuentasEnOrden(EntityManager em, Long idOrigen, Long idDestino) {
        Long primero = Math.min(idOrigen, idDestino);
        Long segundo = Math.max(idOrigen, idDestino);
        Cuenta cuentaPrimera = em.find(Cuenta.class, primero, LockModeType.PESSIMISTIC_WRITE);
        Cuenta cuentaSegunda = em.find(Cuenta.class, segundo, LockModeType.PESSIMISTIC_WRITE);
        Cuenta origen = idOrigen.equals(primero) ? cuentaPrimera : cuentaSegunda;
        Cuenta destino = idDestino.equals(primero) ? cuentaPrimera : cuentaSegunda;
        return new Cuenta[]{origen, destino};
    }

    private void registrarMovimiento(
        EntityManager em,
        Cuenta cuenta,
        String tipo,
        BigDecimal valor,
        String descripcion,
        BigDecimal saldoResultante
    ) {
        Movimiento movimiento = new Movimiento();
        movimiento.setCuenta(cuenta);
        movimiento.setTipo(tipo);
        movimiento.setValor(valor);
        movimiento.setDescripcion(descripcion);
        movimiento.setSaldoResultante(saldoResultante);
        em.persist(movimiento);
    }

    private void validarImporte(BigDecimal importe) {
        if (importe == null || importe.compareTo(BigDecimal.ZERO) <= 0 || importe.scale() > 2) {
            throw new IllegalArgumentException("Importe inválido");
        }
    }
}
