package ec.edu.monster.vista;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import ec.edu.monster.controlador.EurekaControlador;
import ec.edu.monster.modelo.Cuenta;
import java.math.BigDecimal;

public final class RetirosActivity extends VistaBaseActivity {
    private final EurekaControlador controlador = new EurekaControlador();
    private Cuenta cuentaActiva;
    private String token;
    private TextView saldoTxt;
    private EditText importe;
    private Button retirar;
    private TextView resultado;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        token = getIntent().getStringExtra(MenuActivity.TOKEN);
        cuentaActiva = obtenerCuentaActiva();

        encabezado("Registrar retiro", "Debite fondos de la cuenta seleccionada.");
        saldoTxt = bannerCuenta(cuentaActiva);
        abrirTarjeta();
        importe = campo("Importe a retirar (" + cuentaActiva.simbolo() + ")", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        retirar = accion("Registrar retiro", this::registrar);
        resultado = salida();
        cerrarTarjeta();
        botonSecundario("‹ Volver a operaciones", this::finish);

        refrescarSaldo();
    }

    private void registrar() {
        String textoImporte = importe.getText().toString().trim();
        if (textoImporte.isEmpty()) {
            error(resultado, "Ingrese un importe a retirar.");
            return;
        }

        try {
            BigDecimal valor = new BigDecimal(textoImporte.replace(',', '.'));
            if (valor.compareTo(BigDecimal.ZERO) <= 0 || valor.scale() > 2) {
                error(resultado, ec.edu.monster.controlador.MensajeError.IMPORTE);
                return;
            }
            if (cuentaActiva.saldo() != null && valor.compareTo(cuentaActiva.saldo()) > 0) {
                error(resultado, "Saldo insuficiente: dispone de " + cuentaActiva.simbolo() + " " + cuentaActiva.saldoFormateado() + ".");
                return;
            }
        } catch (NumberFormatException e) {
            error(resultado, ec.edu.monster.controlador.MensajeError.IMPORTE);
            return;
        }

        esperar(retirar);
        info(resultado, "Registrando el retiro…");
        controlador.registrarRetiro(token, cuentaActiva.numero(), textoImporte, exito -> {
            if (exito) {
                // Actualizar inmediatamente montos en pantalla desde la base de datos
                controlador.traerCuentas(token, cuentas -> {
                    listo(retirar, "Registrar retiro");
                    for (Cuenta c : cuentas) {
                        if (c.numero().equals(cuentaActiva.numero())) {
                            cuentaActiva = c;
                            saldoTxt.setText("Saldo disponible: " + cuentaActiva.simbolo() + " " + cuentaActiva.saldoFormateado());
                            break;
                        }
                    }
                    exito(resultado, "Retiro registrado.\nNuevo saldo disponible: " + cuentaActiva.simbolo() + " " + cuentaActiva.saldoFormateado());
                    importe.setText("");
                }, null);
            } else {
                listo(retirar, "Registrar retiro");
                error(resultado, "El servidor rechazó el retiro. Verifique su saldo disponible.");
            }
        }, error -> {
            listo(retirar, "Registrar retiro");
            error(resultado, error);
            if (error.contains("sesión caducó")) {
                startActivity(new Intent(this, LoginActivity.class));
                finish();
            }
        });
    }

    private void refrescarSaldo() {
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
