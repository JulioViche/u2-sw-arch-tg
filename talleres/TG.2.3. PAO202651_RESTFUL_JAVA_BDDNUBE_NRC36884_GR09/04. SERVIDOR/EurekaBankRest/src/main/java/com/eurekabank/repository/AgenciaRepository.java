package com.eurekabank.repository;

import com.eurekabank.model.Agencia;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para consultar agencias bancarias activas en MySQL.
 */
public class AgenciaRepository extends BaseRepository {

    public List<Agencia> listarAgenciasActivas() {
        return executeRead(em -> em.createQuery(
            "SELECT a FROM Agencia a WHERE a.estado = :estado ORDER BY a.nombre",
            Agencia.class)
            .setParameter("estado", "ACTIVA")
            .getResultList());
    }

    public Optional<Agencia> buscarPorId(Long id) {
        return executeRead(em -> Optional.ofNullable(em.find(Agencia.class, id)));
    }
}
