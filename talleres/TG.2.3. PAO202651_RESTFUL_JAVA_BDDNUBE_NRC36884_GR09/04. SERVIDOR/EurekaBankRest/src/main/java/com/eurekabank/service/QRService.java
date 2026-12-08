package com.eurekabank.service;

import com.eurekabank.config.JpaUtil;
import com.eurekabank.model.CodigoQR;
import com.eurekabank.model.Establecimiento;
import com.eurekabank.repository.CodigoQRRepository;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Servicio para generar y validar codigos QR unicos asociados a establecimientos comerciales.
 */
public class QRService {

    private static final String UUID_REGEX =
        "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}";

    private final CodigoQRRepository codigoQRRepository;

    public QRService() {
        this(new CodigoQRRepository());
    }

    public QRService(CodigoQRRepository codigoQRRepository) {
        this.codigoQRRepository = codigoQRRepository;
    }

    public Long generarCodigo(Long idEstablecimiento) {
        if (idEstablecimiento == null) {
            throw new IllegalArgumentException("Establecimiento inválido");
        }
        EntityManager em = JpaUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            Establecimiento establecimiento = em.find(Establecimiento.class, idEstablecimiento);
            if (establecimiento == null || !"ACTIVO".equals(establecimiento.getEstado())) {
                throw new IllegalArgumentException("Establecimiento no disponible");
            }
            CodigoQR qr = new CodigoQR();
            qr.setEstablecimiento(establecimiento);
            qr.setToken(UUID.randomUUID().toString());
            qr.setEstado("ACTIVO");
            em.persist(qr);
            em.getTransaction().commit();
            return qr.getIdQR();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw new RuntimeException("No se pudo generar el código QR", e);
        } finally {
            em.close();
        }
    }

    public CodigoQR validarCodigoParaPago(String token) {
        if (token == null || !token.matches(UUID_REGEX)) {
            throw new IllegalArgumentException("Formato de token QR inválido");
        }
        CodigoQR qr = codigoQRRepository.buscarPorToken(token)
            .orElseThrow(() -> new IllegalArgumentException("Código QR no encontrado"));
        if (!"ACTIVO".equals(qr.getEstado())) {
            throw new IllegalArgumentException("Código QR inactivo");
        }
        if (qr.getFechaExpiracion() != null && qr.getFechaExpiracion().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Código QR expirado");
        }
        if (qr.getEstablecimiento() == null || !"ACTIVO".equals(qr.getEstablecimiento().getEstado())) {
            throw new IllegalArgumentException("Establecimiento inactivo");
        }
        return qr;
    }

    public List<CodigoQR> listarActivos() {
        return codigoQRRepository.listarActivos();
    }
}
