package ec.edu.monster.vista;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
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
    private Spinner spinnerDestino;
    private EditText importe;
    private Button enviar;
    private TextView resultado;
    private final List<Cuenta> cuentasCompatibles = new ArrayList<>();
    private ArrayAdapter<String> adaptadorDestino;
    private final List<String> etiquetasDestino = new ArrayList<>();
    private String huellaPendiente;
    private String clavePendiente;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        token = getIntent().getStringExtra(MenuActivity.TOKEN);
        cuentaActiva = obtenerCuentaActiva();

        encabezado("Transferir", "Transferencia entre cuentas de la misma divisa.");

        // 1. CUENTA ORIGEN: FIJA (Sin desplegable)
        saldoTxt = bannerCuenta(cuentaActiva);

        // 2. CUENTA DESTINO: EL ÚNICO DESPLEGABLE (Filtrado por divisa compatible)
        TextView labelDestino = new TextView(this);
        labelDestino.setText("Cuenta destino (únicamente divisa compatible: " + cuentaActiva.nombreMoneda() + ")");
        labelDestino.setTextColor(texto);
        labelDestino.setTextSize(14);
        labelDestino.setTypeface(null, Typeface.BOLD);
        contenedor().addView(labelDestino, margen(dp(6)));

        spinnerDestino = new Spinner(this);
        adaptadorDestino = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, etiquetasDestino);
        adaptadorDestino.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDestino.setAdapter(adaptadorDestino);
        spinnerDestino.setContentDescription("Seleccionar cuenta destino compatible");
        contenedor().addView(spinnerDestino, margen(dp(14)));

        // 3. IMPORTE A TRANSFERIR
        importe = campo("Importe a transferir (" + cuentaActiva.simbolo() + ")", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        // 4. ACCIÓN
        enviar = accion("Transferir", this::transferir);
        resultado = salida();
        botonSecundario("Volver al menú", this::finish);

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
            cuentasCompatibles.clear();
            etiquetasDestino.clear();

            for (Cuenta c : cuentas) {
                if (c.numero().equals(cuentaActiva.numero())) {
                    cuentaActiva = c;
                    saldoTxt.setText("Saldo disponible: " + cuentaActiva.simbolo() + " " + cuentaActiva.saldoFormateado());
                } else if (c.moneda().equals(cuentaActiva.moneda())) {
                    // Filtrar SOLO divisas compatibles con la cuenta de origen
                    cuentasCompatibles.add(c);
                    etiquetasDestino.add("Cuenta " + c.numero() + " · " + c.nombreMoneda() + " (Saldo: " + c.simbolo() + " " + c.saldoFormateado() + ")");
                }
            }

            if (cuentasCompatibles.isEmpty()) {
                etiquetasDestino.add("No hay otras cuentas en " + cuentaActiva.nombreMoneda() + " disponibles");
                spinnerDestino.setEnabled(false);
                enviar.setEnabled(false);
                resultado.setText("Aviso: Requiere al menos dos cuentas en la misma divisa (" + cuentaActiva.nombreMoneda() + ") para transferir.");
            } else {
                spinnerDestino.setEnabled(true);
                enviar.setEnabled(true);
                resultado.setText("");
            }
            adaptadorDestino.notifyDataSetChanged();
        }, null);
    }

    private void transferir() {
        if (cuentasCompatibles.isEmpty()) {
            resultado.setText("No hay una cuenta destino compatible seleccionada.");
            return;
        }

        int pos = spinnerDestino.getSelectedItemPosition();
        if (pos < 0 || pos >= cuentasCompatibles.size()) {
            resultado.setText("Seleccione una cuenta destino válida.");
            return;
        }

        Cuenta destino = cuentasCompatibles.get(pos);
        String valorTexto = importe.getText().toString().trim();
        if (valorTexto.isEmpty()) {
            resultado.setText("Ingrese el importe a transferir.");
            return;
        }

        try {
            BigDecimal valor = new BigDecimal(valorTexto);
            if (valor.compareTo(BigDecimal.ZERO) <= 0) {
                resultado.setText("El importe debe ser mayor a cero.");
                return;
            }
            if (cuentaActiva.saldo() != null && valor.compareTo(cuentaActiva.saldo()) > 0) {
                resultado.setText("Saldo insuficiente en origen. Saldo disponible: " + cuentaActiva.simbolo() + " " + cuentaActiva.saldoFormateado());
                return;
            }
        } catch (NumberFormatException e) {
            resultado.setText("Ingrese un importe numérico decimal válido.");
            return;
        }

        String huella = cuentaActiva.numero() + "|" + destino.numero() + "|" + valorTexto;
        if (!huella.equals(huellaPendiente)) {
            huellaPendiente = huella;
            clavePendiente = UUID.randomUUID().toString();
        }

        esperar(enviar);
        controlador.transferir(token, cuentaActiva.numero(), destino.numero(), valorTexto,
                UUID.fromString(clavePendiente), exito -> {
                    listo(enviar, "Transferir");
                    if (exito) {
                        importe.setText("");
                        huellaPendiente = null;
                        clavePendiente = null;
                        mensaje("Transferencia registrada con éxito.");

                        // Actualizar saldos en tiempo real de origen y destinos
                        controlador.traerCuentas(token, cuentas -> {
                            cuentasCompatibles.clear();
                            etiquetasDestino.clear();
                            for (Cuenta c : cuentas) {
                                if (c.numero().equals(cuentaActiva.numero())) {
                                    cuentaActiva = c;
                                    saldoTxt.setText("Saldo disponible: " + cuentaActiva.simbolo() + " " + cuentaActiva.saldoFormateado());
                                } else if (c.moneda().equals(cuentaActiva.moneda())) {
                                    cuentasCompatibles.add(c);
                                    etiquetasDestino.add("Cuenta " + c.numero() + " · " + c.nombreMoneda() + " (Saldo: " + c.simbolo() + " " + c.saldoFormateado() + ")");
                                }
                            }
                            adaptadorDestino.notifyDataSetChanged();
                            resultado.setText("¡Transferencia registrada con éxito!\nNuevo saldo origen: " + cuentaActiva.simbolo() + " " + cuentaActiva.saldoFormateado());
                        }, null);
                    } else {
                        mensaje("El servidor rechazó la transferencia.");
                    }
                }, error -> {
                    listo(enviar, "Transferir");
                    mensaje(error);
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
