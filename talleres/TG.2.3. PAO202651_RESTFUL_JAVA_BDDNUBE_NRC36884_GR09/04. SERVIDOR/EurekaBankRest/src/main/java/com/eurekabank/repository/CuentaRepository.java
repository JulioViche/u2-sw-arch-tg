package com.eurekabank.repository;

import com.eurekabank.model.Cuenta;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para consultar cuentas bancarias y validar propiedad.
 */
public class CuentaRepository extends BaseRepository {

    public Optional<Cuenta> buscarPorId(Long id) {
        return executeRead(em -> Optional.ofNullable(em.find(Cuenta.class, id)));
    }

    public List<Cuenta> listarPorCliente(Long idCliente) {
        return executeRead(em -> em.createQuery(
            "SELECT c FROM Cuenta c WHERE c.cliente.idCliente = :id AND c.estado <> 'CERRADA' ORDER BY c.idCuenta ASC",
            Cuenta.class)
            .setParameter("id", idCliente)
            .getResultList());
    }

    public List<Cuenta> listarActivasPorCliente(Long idCliente) {
        return executeRead(em -> em.createQuery(
            "SELECT c FROM Cuenta c WHERE c.cliente.idCliente = :id AND c.estado = 'ACTIVA' ORDER BY c.idCuenta ASC",
            Cuenta.class)
            .setParameter("id", idCliente)
            .getResultList());
    }

    public boolean perteneceACliente(Long idCuenta, Long idCliente) {
        return executeRead(em -> em.createQuery(
            "SELECT COUNT(c) FROM Cuenta c WHERE c.idCuenta = :cuenta AND c.cliente.idCliente = :cliente",
            Long.class)
            .setParameter("cuenta", idCuenta)
            .setParameter("cliente", idCliente)
            .getSingleResult() > 0);
    }
}
