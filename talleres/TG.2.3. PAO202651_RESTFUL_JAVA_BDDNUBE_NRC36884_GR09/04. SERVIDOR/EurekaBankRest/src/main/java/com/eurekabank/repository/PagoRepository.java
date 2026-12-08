package com.eurekabank.repository;

import com.eurekabank.model.Pago;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para consultar pagos QR e historial por cliente.
 */
public class PagoRepository extends BaseRepository {

    public List<Pago> listarPorCliente(Long idCliente) {
        return executeRead(em -> em.createQuery(
            "SELECT p FROM Pago p "
            + "JOIN FETCH p.establecimiento "
            + "JOIN FETCH p.cuentaOrigen "
            + "WHERE p.cliente.idCliente = :id "
            + "ORDER BY p.fechaPago DESC, p.idPago DESC",
            Pago.class)
            .setParameter("id", idCliente)
            .getResultList());
    }

    public Optional<Pago> buscarPorReferenciaYCliente(String referencia, Long idCliente) {
        return executeRead(em -> em.createQuery(
            "SELECT p FROM Pago p "
            + "JOIN FETCH p.cliente "
            + "JOIN FETCH p.establecimiento "
            + "JOIN FETCH p.cuentaOrigen "
            + "WHERE p.referencia = :referencia AND p.cliente.idCliente = :cliente",
            Pago.class)
            .setParameter("referencia", referencia)
            .setParameter("cliente", idCliente)
            .getResultStream()
            .findFirst());
    }
}
