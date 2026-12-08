package com.eurekabank.repository;

import com.eurekabank.model.Establecimiento;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para consultar establecimientos comerciales afiliados.
 */
public class EstablecimientoRepository extends BaseRepository {

    public Optional<Establecimiento> buscarPorId(Long id) {
        return executeRead(em -> Optional.ofNullable(em.find(Establecimiento.class, id)));
    }

    public List<Establecimiento> listarActivos() {
        return executeRead(em -> em.createQuery(
            "SELECT e FROM Establecimiento e WHERE e.estado = 'ACTIVO' ORDER BY e.nombre ASC",
            Establecimiento.class)
            .getResultList());
    }
}
