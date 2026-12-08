package com.eurekabank.repository;

import com.eurekabank.model.Movimiento;
import java.util.List;

/**
 * Repositorio JPA para consultar el historial de movimientos de una cuenta.
 */
public class MovimientoRepository extends BaseRepository {

    public List<Movimiento> listarPorCuenta(Long idCuenta) {
        return executeRead(em -> em.createQuery(
            "SELECT m FROM Movimiento m WHERE m.cuenta.idCuenta = :id ORDER BY m.fecha DESC, m.idMovimiento DESC",
            Movimiento.class)
            .setParameter("id", idCuenta)
            .getResultList());
    }
}
