package ec.edu.monster.vista;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import ec.edu.monster.controlador.EurekaControlador;
import ec.edu.monster.modelo.Cuenta;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class TransferenciasActivity extends VistaBaseActivity {
    private final EurekaControlador controlador = new EurekaControlador();
    private Cuenta cuentaActiva;
    private String token;
    private TextView saldoTxt;
    private EditText campoDestino;
    private TextView ayudaDestino;
    private EditText importe;
    private Button enviar;
    private TextView resultado;
    private String huellaPendiente;
    private String clavePendiente;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        token = getIntent().getStringExtra(MenuActivity.TOKEN);
        cuentaActiva = obtenerCuentaActiva();

        encabezado("Transferir", "Transferencia a cualquier cuenta de la misma divisa.");

        // 1. CUENTA ORIGEN: FIJA (Sin desplegable)
        saldoTxt = bannerCuenta(cuentaActiva);
        abrirTarjeta();

        // 2. CUENTA DESTINO: se escribe a mano (puede ser de otro cliente); las propias solo se sugieren.
        campoDestino = campo("Cuenta destino · 8 dígitos (" + cuentaActiva.nombreMoneda() + ")", InputType.TYPE_CLASS_NUMBER);
        campoDestino.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(8)});
        campoDestino.setHint("Ej. 00100003");
        ayudaDestino = new TextView(this);
        ayudaDestino.setTextColor(muted);
        ayudaDestino.setTextSize(12);
        contenedor().addView(ayudaDestino, margen(dp(14)));

        // 3. IMPORTE A TRANSFERIR
        importe = campo("Importe a transferir (" + cuentaActiva.simbolo() + ")", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        // 4. ACCIÓN
        enviar = accion("Transferir", this::transferir);
        resultado = salida();
        cerrarTarjeta();
        botonSecundario("‹ Volver a operaciones", this::finish);

        if (state != null) {
            huellaPendiente = state.getString("huellaPendiente");
            clavePendiente = state.getString("clavePendiente");
        }

        // Cargar cuentas compatibles y saldo actualizado
        cargarCuentasCompatibles();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("huellaPendiente", huellaPendiente);
        state.putString("clavePendiente", clavePendiente);
        super.onSaveInstanceState(state);
    }

    private void cargarCuentasCompatibles() {
        controlador.traerCuentas(token, cuentas -> {
            List<String> propias = new ArrayList<>();
            for (Cuenta c : cuentas) {
                if (c.numero().equals(cuentaActiva.numero())) {
                    cuentaActiva = c;
                    saldoTxt.setText("Saldo disponible: " + cuentaActiva.simbolo() + " " + cuentaActiva.saldoFormateado());
                } else if (c.moneda().equals(cuentaActiva.moneda())) {
                    propias.add(c.numero());
                }
            }
            ayudaDestino.setText(propias.isEmpty() ? "Escribe el número de la cuenta de destino."
                    : "Tus otras cuentas en " + cuentaActiva.nombreMoneda() + ": " + String.join(", ", propias));
        }, null);
    }

    private void transferir() {
        String destino = campoDestino.getText().toString().trim();
        if (!destino.matches("[0-9]{8}")) { error(resultado, "La cuenta de destino debe tener exactamente 8 dígitos."); return; }
        if (destino.equals(cuentaActiva.numero())) { error(resultado, "La cuenta de destino debe ser distinta de la cuenta de origen."); return; }

        String valorTexto = importe.getText().toString().trim();
        if (valorTexto.isEmpty()) {
            error(resultado, "Ingrese el importe a transferir.");
            return;
        }

        try {
            BigDecimal valor = new BigDecimal(valorTexto.replace(',', '.'));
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

        String huella = cuentaActiva.numero() + "|" + destino + "|" + valorTexto;
        if (!huella.equals(huellaPendiente)) {
            huellaPendiente = huella;
            clavePendiente = UUID.randomUUID().toString();
        }

        confirmar("Confirmar transferencia", "¿Transferir " + cuentaActiva.simbolo() + " " + valorTexto + " desde la cuenta "
                + cuentaActiva.numero() + " a la cuenta " + destino + "?", "Transferir",
                () -> enviarTransferencia(destino, valorTexto),
                () -> info(resultado, "Transferencia cancelada. No se movió dinero."));
    }

    private void enviarTransferencia(String destino, String valorTexto) {
        info(resultado, "Registrando la transferencia…");
        esperar(enviar);
        controlador.transferir(token, cuentaActiva.numero(), destino, valorTexto,
                UUID.fromString(clavePendiente), exito -> {
                    listo(enviar, "Transferir");
                    if (exito) {
                        importe.setText("");
                        huellaPendiente = null;
                        clavePendiente = null;
                        exito(resultado, "Transferencia registrada a la cuenta " + destino + ".");
                        cargarCuentasCompatibles();
                    } else {
                        error(resultado, "Transferencia rechazada. Verifique que la cuenta de destino exista, esté activa y sea de la misma moneda.");
                    }
                }, error -> {
                    listo(enviar, "Transferir");
                    error(resultado, error);
                    if (error.contains("sesión caducó")) {
                        startActivity(new Intent(this, LoginActivity.class));
                        finish();
                    }
                });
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
