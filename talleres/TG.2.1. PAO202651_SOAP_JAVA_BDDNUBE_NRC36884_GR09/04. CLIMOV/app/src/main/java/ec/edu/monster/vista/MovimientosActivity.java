package ec.edu.monster.vista;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import ec.edu.monster.controlador.EurekaControlador;
import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.modelo.Movimiento;
import java.math.BigDecimal;
import java.util.List;

public final class MovimientosActivity extends VistaBaseActivity {
    private final EurekaControlador controlador = new EurekaControlador();
    private Cuenta cuentaActiva;
    private String token;
    private Button consultar;
    private TextView saldoTxt;
    private LinearLayout contenedor;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        token = getIntent().getStringExtra(MenuActivity.TOKEN);
        cuentaActiva = obtenerCuentaActiva();

        encabezado("Movimientos", "Historial de transacciones de la cuenta.");
        saldoTxt = bannerCuenta(cuentaActiva);
        consultar = accion("Actualizar movimientos", this::actualizar);
        contenedor = contenedorMovimientos();
        botonSecundario("Volver al menú", this::finish);

        actualizar();
    }

    private void actualizar() {
        esperar(consultar);

        // 1. Cargar movimientos actualizados
        controlador.traerMovimientos(token, cuentaActiva.numero(), movimientos -> {
            listo(consultar, "Actualizar movimientos");
            renderizarMovimientos(contenedor, movimientos, cuentaActiva);
        }, error -> {
            listo(consultar, "Actualizar movimientos");
            mensaje(error);
            if (error.contains("sesión caducó")) {
                startActivity(new Intent(this, LoginActivity.class));
                finish();
            }
        });

        // 2. Refrescar saldo en tiempo real desde la base de datos
        controlador.traerCuentas(token, cuentas -> {
            for (Cuenta c : cuentas) {
                if (c.numero().equals(cuentaActiva.numero())) {
                    cuentaActiva = c;
                    saldoTxt.setText("Saldo disponible: " + cuentaActiva.simbolo() + " " + cuentaActiva.saldoFormateado());
                    break;
                }
            }
        }, null);
    }

    private Cuenta obtenerCuentaActiva() {
        if (getIntent().hasExtra("cuentaActiva")) {
            Object obj = getIntent().getSerializableExtra("cuentaActiva");
            if (obj instanceof Cuenta c) return c;
        }
        String num = getIntent().getStringExtra(MenuActivity.CUENTA_SELECCIONADA);
        String mon = getIntent().getStringExtra("cuentaMoneda");
        String sal = getIntent().getStringExtra("cuentaSaldo");
        BigDecimal saldo = sal != null ? new BigDecimal(sal) : BigDecimal.ZERO;
        return new Cuenta(num != null ? num : "", mon != null ? mon : "02", saldo);
    }
}
