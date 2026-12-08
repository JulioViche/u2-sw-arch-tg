package com.eurekabank.service;

import com.eurekabank.model.Cuenta;
import com.eurekabank.model.Movimiento;
import com.eurekabank.repository.CuentaRepository;
import com.eurekabank.repository.MovimientoRepository;
import java.util.List;

/**
 * Servicio para consultar movimientos asegurando que la cuenta pertenezca al cliente autenticado.
 */
public class MovimientoService {

    private final CuentaRepository cuentaRepository;
    private final MovimientoRepository movimientoRepository;

    public MovimientoService() {
        this(new CuentaRepository(), new MovimientoRepository());
    }

    public MovimientoService(CuentaRepository cuentaRepository, MovimientoRepository movimientoRepository) {
        this.cuentaRepository = cuentaRepository;
        this.movimientoRepository = movimientoRepository;
    }

    public Cuenta obtenerCuentaAutorizada(Long idCuenta, Long idCliente) {
        if (idCuenta == null || idCliente == null) {
            throw new IllegalArgumentException("Parámetros de cuenta inválidos");
        }
        Cuenta cuenta = cuentaRepository.buscarPorId(idCuenta)
            .orElseThrow(() -> new IllegalArgumentException("La cuenta solicitada no existe"));
        if (!cuentaRepository.perteneceACliente(idCuenta, idCliente)) {
            throw new SecurityException("No tiene autorización para consultar esta cuenta");
        }
        return cuenta;
    }

    public List<Movimiento> listarPorCuentaDeCliente(Long idCuenta, Long idCliente) {
        obtenerCuentaAutorizada(idCuenta, idCliente);
        return movimientoRepository.listarPorCuenta(idCuenta);
    }
}
