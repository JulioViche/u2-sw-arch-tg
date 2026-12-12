package ec.edu.monster.vista;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import ec.edu.monster.controlador.EurekaControlador;
import ec.edu.monster.modelo.Cuenta;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public final class MenuActivity extends VistaBaseActivity {
    static final String USUARIO = "usuario";
    static final String TOKEN = "token";
    static final String CUENTAS = "cuentas";
    static final String ETIQUETAS_CUENTAS = "etiquetasCuentas";
    static final String CUENTA_SELECCIONADA = "cuentaSeleccionada";
    private final EurekaControlador controlador = new EurekaControlador();

    private List<Cuenta> listaCuentas = new ArrayList<>();
    private Cuenta cuentaActiva;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        cargarCuentasDeIntent();

        if (state != null && state.containsKey(CUENTA_SELECCIONADA)) {
            String num = state.getString(CUENTA_SELECCIONADA);
            asignarCuentaActivaPorNumero(num);
        } else if (getIntent() != null && getIntent().hasExtra(CUENTA_SELECCIONADA)) {
            String num = getIntent().getStringExtra(CUENTA_SELECCIONADA);
            asignarCuentaActivaPorNumero(num);
        }

        renderizarVista();
    }

    @Override protected void onResume() {
        super.onResume();
        // Refrescar montos y saldos en tiempo real de todas las cuentas al regresar a pantalla
        String token = getIntent().getStringExtra(TOKEN);
        if (token != null && !token.isBlank()) {
            controlador.traerCuentas(token, cuentasActualizadas -> {
                listaCuentas = new ArrayList<>(cuentasActualizadas);
                if (cuentaActiva != null) {
                    asignarCuentaActivaPorNumero(cuentaActiva.numero());
                }
                actualizarVista();
            }, null);
        }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (cuentaActiva != null) {
            state.putString(CUENTA_SELECCIONADA, cuentaActiva.numero());
        }
    }

    private void renderizarVista() {
        String usuario = getIntent().getStringExtra(USUARIO);

        if (cuentaActiva == null) {
            // VISTA 1: DASHBOARD INICIAL DE SELECCIÓN DE CUENTAS
            encabezado("Mis Cuentas", listaCuentas.isEmpty()
                    ? "Hola, " + usuario + ". No hay cuentas activas asignadas."
                    : "Hola, " + usuario + ". Seleccione una cuenta para operar:");

            if (!listaCuentas.isEmpty()) {
                for (Cuenta c : listaCuentas) {
                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(LinearLayout.VERTICAL);
                    card.setPadding(dp(16), dp(14), dp(16), dp(14));
                    card.setBackground(fondo(Color.WHITE, Color.rgb(231, 224, 239)));
                    LinearLayout.LayoutParams lp = margen(dp(10));
                    card.setLayoutParams(lp);

                    LinearLayout filaSup = new LinearLayout(this);
                    filaSup.setOrientation(LinearLayout.HORIZONTAL);
                    filaSup.setGravity(android.view.Gravity.CENTER_VERTICAL);

                    TextView numTxt = new TextView(this);
                    numTxt.setText("Cuenta " + c.numero());
                    numTxt.setTextColor(texto);
                    numTxt.setTextSize(16);
                    numTxt.setTypeface(null, Typeface.BOLD);
                    filaSup.addView(numTxt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                    TextView divisaBadge = new TextView(this);
                    divisaBadge.setText(c.nombreMoneda().toUpperCase());
                    divisaBadge.setTextColor(menta);
                    divisaBadge.setTextSize(11);
                    divisaBadge.setTypeface(null, Typeface.BOLD);
                    divisaBadge.setBackground(fondo(Color.rgb(240, 233, 255), Color.rgb(220, 205, 247)));
                    divisaBadge.setPadding(dp(8), dp(2), dp(8), dp(2));
                    filaSup.addView(divisaBadge);
                    card.addView(filaSup);

                    TextView saldoTxt = new TextView(this);
                    saldoTxt.setText("Saldo: " + c.simbolo() + " " + c.saldoFormateado());
                    saldoTxt.setTextColor(azulOscuro);
                    saldoTxt.setTextSize(18);
                    saldoTxt.setTypeface(null, Typeface.BOLD);
                    saldoTxt.setPadding(0, dp(6), 0, dp(4));
                    card.addView(saldoTxt);

                    TextView link = new TextView(this);
                    link.setText("Toca para operar  ›");
                    link.setTextColor(menta);
                    link.setTextSize(13);
                    card.addView(link);

                    card.setClickable(true);
                    card.setFocusable(true);
                    card.setOnClickListener(v -> {
                        cuentaActiva = c;
                        if (getIntent() != null) {
                            getIntent().putExtra(CUENTA_SELECCIONADA, cuentaActiva.numero());
                        }
                        actualizarVista();
                    });

                    contenedor().addView(card);
                }
            }

            botonSecundario("Cerrar sesión", () -> {
                controlador.cerrarSesion(getIntent().getStringExtra(TOKEN));
                startActivity(new Intent(this, LoginActivity.class));
                finish();
            });
        } else {
            // VISTA 2: OPERACIONES DE LA CUENTA SELECCIONADA
            encabezado("Operaciones", "Gestión integral de la cuenta activa.");

            // Banner destacado de la cuenta activa con saldo en tiempo real
            bannerCuenta(cuentaActiva);

            abrirTarjeta();
            contenedor().addView(rotulo("Operaciones de cuenta", 17, texto, true));
            accion("Consultar movimientos", () -> abrir(MovimientosActivity.class));
            accion("Registrar depósito", () -> abrir(DepositosActivity.class));
            accion("Registrar retiro", () -> abrir(RetirosActivity.class));
            accion("Transferir", () -> abrir(TransferenciasActivity.class));
            cerrarTarjeta();

            abrirTarjeta();
            contenedor().addView(rotulo("Servicios", 17, texto, true));
            botonSecundario("Conversión monetaria", () -> abrir(ConversionActivity.class));
            botonSecundario("Pagos con código QR", () -> abrir(PagosQrActivity.class));
            botonSecundario("Agencias y rutas", () -> abrir(AgenciasActivity.class));
            cerrarTarjeta();

            botonSecundario("‹ Cambiar cuenta", () -> {
                cuentaActiva = null;
                if (getIntent() != null) {
                    getIntent().removeExtra(CUENTA_SELECCIONADA);
                }
                actualizarVista();
            });

            botonSecundario("Cerrar sesión", () -> {
                controlador.cerrarSesion(getIntent().getStringExtra(TOKEN));
                startActivity(new Intent(this, LoginActivity.class));
                finish();
            });
        }
    }

    private void actualizarVista() {
        limpiarContenido();
        renderizarVista();
    }

    @Override public void onBackPressed() {
        if (cuentaActiva != null) {
            cuentaActiva = null;
            if (getIntent() != null) {
                getIntent().removeExtra(CUENTA_SELECCIONADA);
            }
            actualizarVista();
        } else {
            super.onBackPressed();
        }
    }

    private void abrir(Class<?> vista) {
        startActivity(new Intent(this, vista)
                .putExtra(USUARIO, getIntent().getStringExtra(USUARIO))
                .putExtra(TOKEN, getIntent().getStringExtra(TOKEN))
                .putExtra(CUENTA_SELECCIONADA, cuentaActiva.numero())
                .putExtra("cuentaActiva", cuentaActiva)
                .putExtra("cuentaMoneda", cuentaActiva.moneda())
                .putExtra("cuentaSaldo", cuentaActiva.saldo() != null ? cuentaActiva.saldo().toPlainString() : "0.00")
                .putExtra("listaCuentas", new ArrayList<>(listaCuentas)));
    }

    @SuppressWarnings("unchecked")
    private void cargarCuentasDeIntent() {
        if (getIntent() != null && getIntent().hasExtra("listaCuentas")) {
            Object obj = getIntent().getSerializableExtra("listaCuentas");
            if (obj instanceof List<?> l) {
                listaCuentas = new ArrayList<>();
                for (Object item : l) {
                    if (item instanceof Cuenta c) listaCuentas.add(c);
                }
            }
        }
    }

    private void asignarCuentaActivaPorNumero(String numero) {
        if (numero == null) return;
        for (Cuenta c : listaCuentas) {
            if (numero.equals(c.numero())) {
                cuentaActiva = c;
                return;
            }
        }
    }
}
