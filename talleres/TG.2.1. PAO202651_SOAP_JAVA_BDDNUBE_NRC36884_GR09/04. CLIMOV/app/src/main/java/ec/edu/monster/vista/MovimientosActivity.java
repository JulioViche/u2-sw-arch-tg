package ec.edu.monster.vista;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import ec.edu.monster.controlador.EurekaControlador;
import ec.edu.monster.modelo.Cuenta;
import java.math.BigDecimal;

public final class MovimientosActivity extends VistaBaseActivity {
    private final EurekaControlador controlador = new EurekaControlador();
    private Cuenta cuentaActiva;
    private String token;
    private Button consultar;
    private TextView saldoTxt;
    private CheckBox todasLasCuentas;
    private LinearLayout contenedor;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        token = getIntent().getStringExtra(MenuActivity.TOKEN);
        cuentaActiva = obtenerCuentaActiva();

        encabezado("Movimientos", "Historial de transacciones de sus cuentas.");
        botonSecundario("‹ Volver a operaciones", this::finish);
        saldoTxt = bannerCuenta(cuentaActiva);
        abrirTarjeta();
        todasLasCuentas = new CheckBox(this);
        todasLasCuentas.setText("Todas mis cuentas");
        todasLasCuentas.setChecked(true);
        contenedor().addView(todasLasCuentas);
        consultar = accion("Actualizar movimientos", this::actualizar);
        contenedor = contenedorMovimientos();
        cerrarTarjeta();

        todasLasCuentas.setOnCheckedChangeListener((boton, marcado) -> actualizar());
        actualizar();
    }

    private void actualizar() {
        esperar(consultar);
        todasLasCuentas.setEnabled(false);
        contenedor.removeAllViews();
        boolean todas = todasLasCuentas.isChecked();
        controlador.traerHistorial(token, todas ? null : cuentaActiva, historial -> {
            if (isFinishing() || isDestroyed()) return;
            listo(consultar, "Actualizar movimientos");
            todasLasCuentas.setEnabled(true);
            int total = historial.values().stream().mapToInt(java.util.List::size).sum();
            String resumen = total == 0 ? "No hay movimientos registrados." : "Movimientos encontrados: " + total;
            contenedor.addView(rotulo(resumen, 14, texto, true), margen(dp(8)));
            historial.forEach((cuenta, movimientos) -> {
                if (todas) contenedor.addView(rotulo("Cuenta " + cuenta.numero() + " · " + cuenta.nombreMoneda(),
                        14, menta, true), margen(dp(8)));
                LinearLayout grupo = new LinearLayout(this);
                grupo.setOrientation(LinearLayout.VERTICAL);
                renderizarMovimientos(grupo, movimientos, cuenta);
                contenedor.addView(grupo, margen(dp(10)));
            });
        }, error -> {
            if (isFinishing() || isDestroyed()) return;
            listo(consultar, "Actualizar movimientos");
            todasLasCuentas.setEnabled(true);
            TextView aviso = new TextView(this);
            error(aviso, error);
            contenedor.addView(aviso);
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
