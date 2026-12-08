package com.eurekabank.repository;

import com.eurekabank.model.CodigoQR;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para consultar codigos QR comerciales y sus establecimientos.
 */
public class CodigoQRRepository extends BaseRepository {

    public Optional<CodigoQR> buscarPorId(Long id) {
        return executeRead(em -> Optional.ofNullable(em.find(CodigoQR.class, id)));
    }

    public Optional<CodigoQR> buscarPorToken(String token) {
        return executeRead(em -> em.createQuery(
            "SELECT q FROM CodigoQR q "
            + "JOIN FETCH q.establecimiento e "
            + "JOIN FETCH e.cuentaReceptora "
            + "WHERE q.token = :token",
            CodigoQR.class)
            .setParameter("token", token)
            .getResultStream()
            .findFirst());
    }

    public List<CodigoQR> listarActivos() {
        return executeRead(em -> em.createQuery(
            "SELECT q FROM CodigoQR q JOIN FETCH q.establecimiento WHERE q.estado = 'ACTIVO' ORDER BY q.idQR ASC",
            CodigoQR.class)
            .getResultList());
    }
}
