package com.eurekabank.service;

import com.eurekabank.config.JpaUtil;
import com.eurekabank.model.Cliente;
import com.eurekabank.model.Cuenta;
import com.eurekabank.model.Movimiento;
import com.eurekabank.repository.CuentaRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

/**
 * Servicio con reglas de negocio y control transaccional pesimista para cuentas bancarias.
 */
public class CuentaService {

    public static final int MAX_CUENTAS = 6;
    private static final Object REGISTRO_CUENTAS = new Object();
    private final CuentaRepository cuentaRepository;

    public CuentaService() {
        this(new CuentaRepository());
    }

    public CuentaService(CuentaRepository cuentaRepository) {
        this.cuentaRepository = cuentaRepository;
    }

    public List<Cuenta> listarPorCliente(Long idCliente) {
        return cuentaRepository.listarPorCliente(idCliente);
    }

    public List<Cuenta> listarActivasPorCliente(Long idCliente) {
        return cuentaRepository.listarActivasPorCliente(idCliente);
    }

    public void registrar(Long idCliente, String tipo) {
        if (idCliente == null) {
            throw new SecurityException("Debes iniciar sesión para registrar una cuenta");
        }
        if (!"AHORROS".equals(tipo) && !"CORRIENTE".equals(tipo)) {
            throw new IllegalArgumentException("Selecciona un tipo de cuenta válido");
        }

        synchronized (REGISTRO_CUENTAS) {
            registrarCuenta(idCliente, tipo);
        }
    }

    private void registrarCuenta(Long idCliente, String tipo) {
        enTransaccion(em -> {
            Cliente cliente = em.find(Cliente.class, idCliente);
            if (cliente == null) {
                throw new SecurityException("El titular de la sesión no existe");
            }
            long total = em.createQuery(
                "SELECT COUNT(c) FROM Cuenta c WHERE c.cliente.idCliente = :id AND c.estado <> 'CERRADA'", Long.class)
                .setParameter("id", idCliente)
                .getSingleResult();
            if (total >= MAX_CUENTAS) {
                throw new IllegalArgumentException("Puedes tener hasta " + MAX_CUENTAS + " cuentas bancarias");
            }
            Cuenta cuenta = new Cuenta();
            cuenta.setCliente(cliente);
            cuenta.setNumeroCuenta("22" + ThreadLocalRandom.current().nextInt(100_000_000, 1_000_000_000));
            cuenta.setTipo(tipo);
            cuenta.setSaldo(BigDecimal.ZERO);
            cuenta.setMoneda("USD");
            cuenta.setEstado("INACTIVA");
            em.persist(cuenta);
        });
    }

    public void activar(Long idCliente, Long idCuenta) {
        cambiarEstado(idCliente, idCuenta, false);
    }

    public void cerrar(Long idCliente, Long idCuenta) {
        cambiarEstado(idCliente, idCuenta, true);
    }

    private void cambiarEstado(Long idCliente, Long idCuenta, boolean cerrar) {
        if (idCuenta == null || idCuenta <= 0) {
            throw new IllegalArgumentException("Identificador de cuenta inválido");
        }

        enTransaccion(em -> {
            Cuenta cuenta = em.find(Cuenta.class, idCuenta, LockModeType.PESSIMISTIC_WRITE);
            if (cuenta == null || !cuenta.getCliente().getIdCliente().equals(idCliente)) {
                throw new SecurityException("La cuenta no está disponible para el titular de la sesión");
            }
            if (cerrar) {
                if ("CERRADA".equals(cuenta.getEstado())) {
                    return;
                }
                if (cuenta.getSaldo().signum() != 0 || "COMERCIAL".equals(cuenta.getTipo())) {
                    throw new IllegalArgumentException("Transfiere o retira el saldo antes de eliminar la cuenta");
                }
                cuenta.setEstado("CERRADA");
                return;
            }
            switch (cuenta.getEstado()) {
                case "INACTIVA" -> cuenta.setEstado("ACTIVA");
                case "ACTIVA" -> { }
                default -> throw new IllegalArgumentException("Esta cuenta no se puede activar");
            }
        });
    }

    private void enTransaccion(Consumer<EntityManager> operacion) {
        EntityManager em = JpaUtil.getEntityManager();
        var transaccion = em.getTransaction();
        try {
            transaccion.begin();
            operacion.accept(em);
            transaccion.commit();
        } catch (RuntimeException e) {
            if (transaccion.isActive()) {
                transaccion.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public void depositar(Long idCuenta, BigDecimal valor) {
        depositar(idCuenta, null, valor, "Depósito bancario");
    }

    public void depositar(Long idCuenta, Long idCliente, BigDecimal valor, String descripcion) {
        ejecutarOperacion(idCuenta, idCliente, valor, true, descripcion);
    }

    public void retirar(Long idCuenta, BigDecimal valor) {
        retirar(idCuenta, null, valor, "Retiro bancario");
    }

    public void retirar(Long idCuenta, Long idCliente, BigDecimal valor, String descripcion) {
        ejecutarOperacion(idCuenta, idCliente, valor, false, descripcion);
    }

    public void transferir(Long idOrigen, Long idCliente, String numeroDestino, BigDecimal valor) {
        validarValor(valor);
        if (idOrigen == null || idCliente == null || numeroDestino == null || numeroDestino.isBlank()) {
            throw new IllegalArgumentException("Datos de transferencia incompletos");
        }
        EntityManager em = JpaUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            List<Long> ids = em.createQuery("SELECT c.idCuenta FROM Cuenta c WHERE c.numeroCuenta = :numero", Long.class)
                .setParameter("numero", numeroDestino.trim()).getResultList();
            if (ids.isEmpty()) throw new IllegalArgumentException("Cuenta de destino inexistente");
            Long idDestino = ids.get(0);
            if (idOrigen.equals(idDestino)) throw new IllegalArgumentException("Seleccione una cuenta de destino distinta");
            Long primero = Math.min(idOrigen, idDestino);
            Long segundo = Math.max(idOrigen, idDestino);
            Cuenta cuentaPrimera = em.find(Cuenta.class, primero, LockModeType.PESSIMISTIC_WRITE);
            Cuenta cuentaSegunda = em.find(Cuenta.class, segundo, LockModeType.PESSIMISTIC_WRITE);
            Cuenta origen = idOrigen.equals(primero) ? cuentaPrimera : cuentaSegunda;
            Cuenta destino = idDestino.equals(primero) ? cuentaPrimera : cuentaSegunda;
            validarCuenta(origen);
            validarCuenta(destino);
            if (!origen.getCliente().getIdCliente().equals(idCliente)) throw new SecurityException("La cuenta no pertenece al cliente autenticado");
            if (!origen.getMoneda().equals(destino.getMoneda())) throw new IllegalArgumentException("Las monedas de las cuentas no coinciden");
            if (origen.getSaldo().compareTo(valor) < 0) throw new IllegalArgumentException("Saldo insuficiente");
            origen.setSaldo(origen.getSaldo().subtract(valor));
            destino.setSaldo(destino.getSaldo().add(valor));
            registrarTransferencia(em, origen, "TRANSFERENCIA_SALIDA", valor, "Transferencia a " + destino.getNumeroCuenta());
            registrarTransferencia(em, destino, "TRANSFERENCIA_ENTRADA", valor, "Transferencia de " + origen.getNumeroCuenta());
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    private void registrarTransferencia(EntityManager em, Cuenta cuenta, String tipo, BigDecimal valor, String descripcion) {
        Movimiento movimiento = new Movimiento();
        movimiento.setCuenta(cuenta);
        movimiento.setTipo(tipo);
        movimiento.setValor(valor);
        movimiento.setDescripcion(descripcion);
        movimiento.setSaldoResultante(cuenta.getSaldo());
        em.persist(movimiento);
    }

    private void ejecutarOperacion(
        Long idCuenta,
        Long idCliente,
        BigDecimal valor,
        boolean esDeposito,
        String descripcion
    ) {
        if (idCuenta == null) {
            throw new IllegalArgumentException("Cuenta inválida");
        }
        validarValor(valor);

        EntityManager em = JpaUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            Cuenta cuenta = em.find(Cuenta.class, idCuenta, LockModeType.PESSIMISTIC_WRITE);
            validarCuenta(cuenta);

            if (idCliente != null && !cuenta.getCliente().getIdCliente().equals(idCliente)) {
                throw new SecurityException("La cuenta no pertenece al cliente autenticado");
            }

            BigDecimal nuevoSaldo;
            if (esDeposito) {
                nuevoSaldo = cuenta.getSaldo().add(valor);
            } else {
                if (cuenta.getSaldo().compareTo(valor) < 0) {
                    throw new IllegalArgumentException("Saldo insuficiente");
                }
                nuevoSaldo = cuenta.getSaldo().subtract(valor);
            }
            cuenta.setSaldo(nuevoSaldo);

            Movimiento movimiento = new Movimiento();
            movimiento.setCuenta(cuenta);
            movimiento.setTipo(esDeposito ? "DEPOSITO" : "RETIRO");
            movimiento.setValor(valor);
            movimiento.setDescripcion(
                (descripcion == null || descripcion.isBlank())
                    ? (esDeposito ? "Depósito bancario" : "Retiro bancario")
                    : descripcion.trim()
            );
            movimiento.setSaldoResultante(nuevoSaldo);
            em.persist(movimiento);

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
            throw new RuntimeException("Error interno al procesar la operación bancaria", e);
        } finally {
            em.close();
        }
    }

    private void validarValor(BigDecimal valor) {
        if (valor == null || valor.compareTo(BigDecimal.ZERO) <= 0 || valor.scale() > 2) {
            throw new IllegalArgumentException("El valor debe ser mayor que cero y tener máximo 2 decimales");
        }
    }

    private void validarCuenta(Cuenta cuenta) {
        if (cuenta == null) {
            throw new IllegalArgumentException("La cuenta no existe");
        }
        if (!"ACTIVA".equals(cuenta.getEstado())) {
            throw new IllegalArgumentException("La cuenta no está activa");
        }
    }
}
