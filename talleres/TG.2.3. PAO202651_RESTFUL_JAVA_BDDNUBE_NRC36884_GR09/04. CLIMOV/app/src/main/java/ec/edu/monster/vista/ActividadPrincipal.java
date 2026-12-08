package ec.edu.monster.vista;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import ec.edu.monster.controlador.ControladorCliente;
import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.Cuenta;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ActividadPrincipal extends Activity {
    private static final int FONDO = Color.rgb(247, 245, 251);
    private static final int PANEL = Color.WHITE;
    private static final int CAMPO = Color.WHITE;
    private static final int TEXTO = Color.rgb(33, 25, 51);
    private static final int MUTED = Color.rgb(101, 93, 116);
    private static final int TURQUESA = Color.rgb(92, 53, 178);
    private static final int AZUL_OSCURO = Color.rgb(33, 17, 57);
    private static final int BORDE = Color.rgb(231, 224, 239);
    private static final int SUAVE = Color.rgb(240, 233, 255);

    private ControladorCliente controlador;
    private PantallasMashup mashup;
    private EditText servidor;
    private final ExecutorService tareas = Executors.newSingleThreadExecutor();
    private final Handler principal = new Handler(Looper.getMainLooper());

    LinearLayout raiz;
    private EditText usuario;
    private EditText contrasena;
    TextView estado;
    private Button botonAccion;

    // Estado de la cuenta actualmente seleccionada para operar
    private Cuenta cuentaActiva;

    @Override protected void onCreate(Bundle estadoGuardado) {
        super.onCreate(estadoGuardado);
        controlador = new ControladorCliente(new ec.edu.monster.servicios.ClienteEurekaRest(
                preferencias().getString("servidor", ec.edu.monster.BuildConfig.API_BASE_URL),
                getResources().openRawResource(ec.edu.monster.R.raw.payara_eureka)));
        getWindow().setStatusBarColor(FONDO);
        getWindow().setNavigationBarColor(FONDO);
        mostrarLogin();
    }

    private void mostrarLogin() {
        cuentaActiva = null;
        iniciarContenido();
        LinearLayout tarjeta = tarjeta();
        raiz.addView(tarjeta);

        android.widget.ImageView hero = new android.widget.ImageView(this);
        hero.setImageResource(ec.edu.monster.R.drawable.login_hero);
        hero.setContentDescription("EurekaBank");
        hero.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        hero.setBackground(redondeado(Color.WHITE, 14));
        hero.setClipToOutline(true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(132));
        p.bottomMargin = dp(16);
        hero.setLayoutParams(p);
        tarjeta.addView(hero);

        tarjeta.addView(texto("EUREKABANK  /  GRUPO 09", 12, TURQUESA, true));
        tarjeta.addView(texto("Tu banca digital", 28, TEXTO, true));
        tarjeta.addView(texto("Consulta cuentas, paga con QR y revisa movimientos.", 14, MUTED, false));

        usuario = campo("Usuario", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        contrasena = campo("Contraseña", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        servidor = campo("URL de la API (https://IP:8181/EurekaBankRest/api)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        servidor.setText(controlador.cliente().getBaseUrl());
        tarjeta.addView(usuario);
        tarjeta.addView(contrasena);
        tarjeta.addView(servidor);

        botonAccion = boton("Iniciar sesión", true);
        tarjeta.addView(botonAccion);

        estado = texto("", 14, MUTED, false);
        estado.setContentDescription("Estado del acceso");
        tarjeta.addView(estado);

        botonAccion.setOnClickListener(v -> autenticar());
    }

    private void autenticar() {
        String nombre = usuario.getText().toString().trim();
        String clave = contrasena.getText().toString();
        try {
            controlador.cliente().setBaseUrl(servidor.getText().toString());
            preferencias().edit().putString("servidor", controlador.cliente().getBaseUrl()).apply();
        } catch (IllegalArgumentException e) {
            estado.setText(e.getMessage());
            return;
        }
        ejecutar(() -> controlador.iniciarSesion(nombre, clave), resultado -> {
            if (Boolean.TRUE.equals(resultado)) {
                mostrarDashboardCuentas();
            } else {
                estado.setText("Credenciales incorrectas o cuenta sin acceso habilitado.");
            }
            contrasena.setText("");
        });
    }

    /**
     * DASHBOARD INICIAL:
     * Muestra únicamente la lista de cuentas (tarjetas interactivas).
     * Al hacer click sobre una cuenta, se abre el panel de operaciones de dicha cuenta.
     */
    private void mostrarDashboardCuentas() {
        iniciarContenido();
        LinearLayout tarjeta = tarjeta();
        raiz.addView(tarjeta);

        LinearLayout encabezado = new LinearLayout(this);
        encabezado.setOrientation(LinearLayout.HORIZONTAL);
        encabezado.setGravity(android.view.Gravity.CENTER_VERTICAL);
        encabezado.addView(texto("EurekaBank", 24, TEXTO, true), new LinearLayout.LayoutParams(0, -2, 1));

        Button salir = boton("Salir", false);
        salir.setContentDescription("Cerrar sesión");
        salir.setOnClickListener(v -> {
            botonAccion = salir;
            ejecutar(() -> { controlador.cerrarSesion(); return true; }, r -> mostrarLogin());
        });
        encabezado.addView(salir);
        tarjeta.addView(encabezado);

        tarjeta.addView(texto("Sesión de " + controlador.usuarioActual(), 14, MUTED, false));
        estado = texto("", 14, MUTED, false);
        tarjeta.addView(estado);
        tarjeta.addView(texto("MASHUP", 13, TURQUESA, true));
        mashup = new PantallasMashup(this, controlador, this::mostrarDashboardCuentas);
        Button perfil = boton("Mi perfil", false), divisas = boton("Conversión de divisas", false), qr = boton("Pagar con código QR", false),
                historial = boton("Historial de pagos QR", false), agencias = boton("Agencias cercanas", false);
        perfil.setOnClickListener(v -> mashup.perfil());
        divisas.setOnClickListener(v -> mashup.conversion());
        qr.setOnClickListener(v -> mashup.pagarQr());
        historial.setOnClickListener(v -> mashup.historial());
        agencias.setOnClickListener(v -> mashup.agencias());
        tarjeta.addView(perfil);
        tarjeta.addView(divisas);
        tarjeta.addView(qr);
        tarjeta.addView(historial);
        tarjeta.addView(agencias);
        if (mashup.esAdmin()) {
            tarjeta.addView(texto("ADMINISTRACIÓN", 13, TURQUESA, true));
            Button emitir = boton("Emitir códigos QR (comercios)", false);
            emitir.setOnClickListener(v -> mashup.emitirQr());
            tarjeta.addView(emitir);
        }
        tarjeta.addView(texto("MIS CUENTAS", 13, TURQUESA, true));
        tarjeta.addView(texto("Selecciona una cuenta para realizar operaciones:", 14, MUTED, false));

        List<Cuenta> cuentas = controlador.cuentas();
        if (cuentas.isEmpty()) {
            tarjeta.addView(texto("No hay cuentas activas asignadas a este usuario.", 14, Color.RED, false));
            return;
        }

        LinearLayout listaCuentas = new LinearLayout(this);
        listaCuentas.setOrientation(LinearLayout.VERTICAL);
        tarjeta.addView(listaCuentas);

        for (Cuenta c : cuentas) {
            Cuenta cuentaFija = c;
            LinearLayout fila = new LinearLayout(this);
            fila.setOrientation(LinearLayout.VERTICAL);
            fila.setPadding(dp(16), dp(14), dp(16), dp(14));
            fila.setBackground(redondeado(Color.WHITE, 16));
            fila.setElevation(dp(4));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = dp(10);
            fila.setLayoutParams(lp);

            LinearLayout cabeceraFila = new LinearLayout(this);
            cabeceraFila.setOrientation(LinearLayout.HORIZONTAL);
            cabeceraFila.addView(texto("Cuenta " + cuentaFija.numero(), 15, TEXTO, true), new LinearLayout.LayoutParams(0, -2, 1));
            cabeceraFila.addView(texto(cuentaFija.nombreMoneda(), 12, TURQUESA, true));
            fila.addView(cabeceraFila);

            TextView saldoTxt = texto("Saldo: " + cuentaFija.simbolo() + " " + cuentaFija.saldoFormateado(), 18, AZUL_OSCURO, true);
            fila.addView(saldoTxt);

            TextView instruccion = texto("Toca para operar ›", 12, TURQUESA, false);
            instruccion.setGravity(android.view.Gravity.END);
            fila.addView(instruccion);

            fila.setClickable(true);
            fila.setFocusable(true);
            fila.setOnClickListener(v -> mostrarOperacionesCuenta(cuentaFija));

            listaCuentas.addView(fila);
        }
    }

    /**
     * VISTA DE OPERACIONES DE LA CUENTA SELECCIONADA:
     * La cuenta seleccionada queda fijada como el origen/sujeto de las 4 operaciones.
     */
    private void mostrarOperacionesCuenta(Cuenta cuenta) {
        this.cuentaActiva = cuenta;
        iniciarContenido();
        LinearLayout tarjeta = tarjeta();
        raiz.addView(tarjeta);

        // Barra superior con botón para cambiar cuenta
        LinearLayout barraSuperior = new LinearLayout(this);
        barraSuperior.setOrientation(LinearLayout.HORIZONTAL);
        barraSuperior.setGravity(android.view.Gravity.CENTER_VERTICAL);

        Button volver = boton("‹ Cambiar cuenta", false);
        volver.setOnClickListener(v -> mostrarDashboardCuentas());
        barraSuperior.addView(volver, new LinearLayout.LayoutParams(0, -2, 1));

        Button salir = boton("Salir", false);
        salir.setOnClickListener(v -> {
            botonAccion = salir;
            ejecutar(() -> { controlador.cerrarSesion(); return true; }, r -> mostrarLogin());
        });
        barraSuperior.addView(salir);
        tarjeta.addView(barraSuperior);

        // Banner informativo de la cuenta activa
        LinearLayout bannerCuenta = new LinearLayout(this);
        bannerCuenta.setOrientation(LinearLayout.VERTICAL);
        bannerCuenta.setPadding(dp(16), dp(14), dp(16), dp(14));
        bannerCuenta.setBackground(redondeado(Color.rgb(71, 35, 143), 14));
        LinearLayout.LayoutParams pBanner = new LinearLayout.LayoutParams(-1, -2);
        pBanner.topMargin = dp(12);
        bannerCuenta.setLayoutParams(pBanner);

        bannerCuenta.addView(texto("CUENTA ACTIVA SELECCIONADA", 11, Color.rgb(214, 199, 244), true));
        bannerCuenta.addView(texto(cuentaActiva.numero() + " · " + cuentaActiva.nombreMoneda(), 17, Color.WHITE, true));
        TextView saldoBanner = texto("Saldo disponible: " + cuentaActiva.simbolo() + " " + cuentaActiva.saldoFormateado(), 16, Color.WHITE, false);
        saldoBanner.setTag("saldo-banner");
        bannerCuenta.addView(saldoBanner);
        tarjeta.addView(bannerCuenta);

        estado = texto("", 13, MUTED, false);
        tarjeta.addView(estado);

        // 1. CONSULTA DE MOVIMIENTOS
        tarjeta.addView(texto("MOVIMIENTOS DE LA CUENTA", 12, TURQUESA, true));
        Button btnActualizar = boton("Actualizar movimientos", false);
        LinearLayout vistaMovimientos = new LinearLayout(this);
        vistaMovimientos.setOrientation(LinearLayout.VERTICAL);
        vistaMovimientos.setTag("vista-movimientos");
        tarjeta.addView(btnActualizar);
        tarjeta.addView(vistaMovimientos);

        btnActualizar.setOnClickListener(v -> {
            botonAccion = btnActualizar;
            cargarMovimientos(vistaMovimientos);
        });

        // 2. REGISTRAR DEPÓSITO
        tarjeta.addView(texto("REGISTRAR DEPÓSITO", 12, TURQUESA, true));
        tarjeta.addView(texto("Acreditar a cuenta " + cuentaActiva.numero(), 13, MUTED, false));
        EditText importeDeposito = campo("Importe a depositar", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        tarjeta.addView(importeDeposito);
        Button btnDepositar = boton("Registrar depósito", true);
        tarjeta.addView(btnDepositar);

        btnDepositar.setOnClickListener(v -> {
            botonAccion = btnDepositar;
            BigDecimal valor;
            try { valor = new BigDecimal(importeDeposito.getText().toString().trim().replace(',', '.')); }
            catch (NumberFormatException e) { estado.setText("Ingrese un importe decimal válido."); return; }
            if (valor.signum() <= 0 || valor.scale() > 2) { estado.setText("Use un importe positivo de hasta dos decimales."); return; }

            ejecutar(() -> controlador.registrarDeposito(cuentaActiva.numero(), valor), res -> {
                if (Boolean.TRUE.equals(res)) {
                    estado.setText("Depósito registrado con éxito.");
                    importeDeposito.setText("");
                    recargarYActualizarUI(saldoBanner, vistaMovimientos);
                } else {
                    estado.setText("No se pudo registrar el depósito.");
                }
            });
        });

        // 3. REGISTRAR RETIRO
        tarjeta.addView(texto("REGISTRAR RETIRO", 12, TURQUESA, true));
        tarjeta.addView(texto("Débito desde cuenta " + cuentaActiva.numero(), 13, MUTED, false));
        EditText importeRetiro = campo("Importe a retirar", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        tarjeta.addView(importeRetiro);
        Button btnRetirar = boton("Registrar retiro", true);
        tarjeta.addView(btnRetirar);

        btnRetirar.setOnClickListener(v -> {
            botonAccion = btnRetirar;
            BigDecimal valor;
            try { valor = new BigDecimal(importeRetiro.getText().toString().trim().replace(',', '.')); }
            catch (NumberFormatException e) { estado.setText("Ingrese un importe decimal válido."); return; }
            if (valor.signum() <= 0 || valor.scale() > 2) { estado.setText("Use un importe positivo de hasta dos decimales."); return; }

            ejecutar(() -> controlador.registrarRetiro(cuentaActiva.numero(), valor), res -> {
                if (Boolean.TRUE.equals(res)) {
                    estado.setText("Retiro registrado con éxito.");
                    importeRetiro.setText("");
                    recargarYActualizarUI(saldoBanner, vistaMovimientos);
                } else {
                    estado.setText("No se pudo registrar el retiro. Verifique saldo suficiente.");
                }
            });
        });

        // 4. TRANSFERENCIA ENTRE CUENTAS
        tarjeta.addView(texto("TRANSFERENCIA ENTRE CUENTAS", 12, TURQUESA, true));
        tarjeta.addView(texto("Origen: " + cuentaActiva.numero() + " (" + cuentaActiva.nombreMoneda() + ")", 13, MUTED, true));

        // Filtrar destinos aptos (misma moneda, diferente cuenta)
        List<Cuenta> destinos = controlador.cuentas().stream()
                .filter(c -> !c.numero().equals(cuentaActiva.numero()) && c.moneda().equals(cuentaActiva.moneda()))
                .toList();

        Spinner selectorDestino = new Spinner(this);
        tarjeta.addView(texto("Cuenta de destino (Misma moneda):", 12, MUTED, false));
        tarjeta.addView(selectorDestino);

        if (destinos.isEmpty()) {
            selectorDestino.setEnabled(false);
            tarjeta.addView(texto("No existen otras cuentas en la misma moneda (" + cuentaActiva.nombreMoneda() + ").", 12, Color.RED, false));
        } else {
            var adaptadorDestinos = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, destinos);
            adaptadorDestinos.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            selectorDestino.setAdapter(adaptadorDestinos);
        }

        EditText importeTransferencia = campo("Importe a transferir", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        tarjeta.addView(importeTransferencia);
        Button btnTransferir = boton("Transferir", true);
        tarjeta.addView(btnTransferir);

        btnTransferir.setOnClickListener(v -> {
            if (destinos.isEmpty()) {
                estado.setText("No hay cuenta destino disponible en la misma moneda.");
                return;
            }
            botonAccion = btnTransferir;
            Cuenta destinoSeleccionado = (Cuenta) selectorDestino.getSelectedItem();
            if (destinoSeleccionado == null) {
                estado.setText("Seleccione una cuenta de destino válida.");
                return;
            }

            BigDecimal valor;
            try { valor = new BigDecimal(importeTransferencia.getText().toString().trim().replace(',', '.')); }
            catch (NumberFormatException e) { estado.setText("Ingrese un importe decimal válido."); return; }
            if (valor.signum() <= 0 || valor.scale() > 2) { estado.setText("Use un importe positivo de hasta dos decimales."); return; }

            ejecutar(() -> controlador.transferir(cuentaActiva.numero(), destinoSeleccionado.numero(), valor), res -> {
                if (Boolean.TRUE.equals(res)) {
                    estado.setText("Transferencia registrada: débito y crédito confirmados.");
                    importeTransferencia.setText("");
                    recargarYActualizarUI(saldoBanner, vistaMovimientos);
                } else {
                    estado.setText("Transferencia rechazada. Revise saldo e importe.");
                }
            });
        });

        // Cargar movimientos iniciales automáticamente
        cargarMovimientos(vistaMovimientos);
    }

    private void cargarMovimientos(LinearLayout contenedorMovimientos) {
        if (cuentaActiva == null) return;
        ejecutar(() -> controlador.traerMovimientos(cuentaActiva.numero()), resultado -> {
            @SuppressWarnings("unchecked") List<Movimiento> lista = (List<Movimiento>) resultado;
            contenedorMovimientos.removeAllViews();
            if (lista == null || lista.isEmpty()) {
                contenedorMovimientos.addView(texto("No hay movimientos registrados para esta cuenta.", 13, MUTED, false));
                return;
            }
            for (Movimiento m : lista) {
                boolean esIngreso = m.accion() != null && (m.accion().toUpperCase().contains("INGRESO") || m.accion().toUpperCase().contains("CREDITO") || m.accion().toUpperCase().contains("DEP"));
                int colorMonto = esIngreso ? Color.rgb(15, 118, 110) : Color.rgb(220, 38, 38);
                String signo = esIngreso ? "+ " : "- ";

                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(dp(14), dp(10), dp(14), dp(10));
                card.setBackground(redondeado(Color.WHITE, 12));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.topMargin = dp(8);
                card.setLayoutParams(lp);

                LinearLayout fila1 = new LinearLayout(this);
                fila1.setOrientation(LinearLayout.HORIZONTAL);
                fila1.setGravity(android.view.Gravity.CENTER_VERTICAL);
                fila1.addView(texto(m.tipo() != null ? m.tipo().toUpperCase() : "MOVIMIENTO", 14, TEXTO, true), new LinearLayout.LayoutParams(0, -2, 1));
                fila1.addView(texto(signo + cuentaActiva.simbolo() + " " + String.format(java.util.Locale.US, "%,.2f", m.importe()), 15, colorMonto, true));
                card.addView(fila1);

                LinearLayout fila2 = new LinearLayout(this);
                fila2.setOrientation(LinearLayout.HORIZONTAL);
                fila2.setGravity(android.view.Gravity.CENTER_VERTICAL);
                LinearLayout.LayoutParams lpFila2 = new LinearLayout.LayoutParams(-1, -2);
                lpFila2.topMargin = dp(4);
                fila2.setLayoutParams(lpFila2);
                fila2.addView(texto(m.fecha() + "  ·  Mov. #" + m.numero(), 12, MUTED, false), new LinearLayout.LayoutParams(0, -2, 1));

                TextView badge = texto(m.accion() != null ? m.accion().toUpperCase() : "", 11, esIngreso ? Color.rgb(15, 118, 110) : Color.rgb(185, 28, 28), true);
                badge.setBackground(redondeado(esIngreso ? Color.rgb(240, 253, 250) : Color.rgb(254, 242, 242), 6));
                badge.setPadding(dp(6), dp(2), dp(6), dp(2));
                fila2.addView(badge);
                card.addView(fila2);

                contenedorMovimientos.addView(card);
            }
        });
    }

    private void recargarYActualizarUI(TextView saldoBanner, LinearLayout vistaMovimientos) {
        ejecutar(() -> {
            controlador.refrescarCuentas();
            return true;
        }, r -> {
            var reloaded = controlador.cuentas().stream()
                    .filter(c -> c.numero().equals(cuentaActiva.numero()))
                    .findFirst()
                    .orElse(null);
            if (reloaded != null) {
                cuentaActiva = reloaded;
                saldoBanner.setText("Saldo disponible: " + cuentaActiva.simbolo() + " " + cuentaActiva.saldoFormateado());
            }
            cargarMovimientos(vistaMovimientos);
        });
    }

    void ejecutar(Tarea tarea, java.util.function.Consumer<Object> alCompletar) {
        if (botonAccion != null) botonAccion.setEnabled(false);
        estado.setText("Conectando con EurekaBank…");
        tareas.execute(() -> {
            Object valor = null;
            Exception error = null;
            try { valor = tarea.ejecutar(); }
            catch (Exception e) { error = e; }
            Object resultado = valor;
            Exception fallo = error;
            principal.post(() -> {
                if (botonAccion != null) botonAccion.setEnabled(true);
                if (fallo != null) {
                    String detalle = fallo.getMessage();
                    estado.setText(detalle != null && !detalle.isBlank()
                            ? detalle
                            : "No se pudo completar la solicitud. Revise la conexión.");
                } else {
                    estado.setText("Operación completada.");
                    alCompletar.accept(resultado);
                }
            });
        });
    }

    void iniciarContenido() {
        raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setPadding(dp(18), dp(24), dp(18), dp(20));
        raiz.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(247, 245, 251), Color.rgb(240, 233, 255), Color.rgb(247, 245, 251)}));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setContentDescription("Pantalla de EurekaBank");
        scroll.addView(raiz, new ScrollView.LayoutParams(-1, -2));
        setContentView(scroll);
    }

    LinearLayout tarjeta() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), dp(22), dp(20), dp(22));
        panel.setBackground(redondeado(PANEL, 20));
        panel.setElevation(dp(8));
        return panel;
    }

    EditText campo(String etiqueta, int tipo) {
        EditText edit = new EditText(this);
        edit.setSingleLine(true);
        edit.setHint(etiqueta);
        edit.setContentDescription(etiqueta);
        edit.setInputType(tipo);
        edit.setTextColor(TEXTO);
        edit.setHintTextColor(MUTED);
        edit.setTextSize(15);
        edit.setPadding(dp(14), dp(10), dp(14), dp(10));
        edit.setBackground(redondeado(CAMPO, 12));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(10);
        edit.setLayoutParams(p);
        return edit;
    }

    Button boton(String titulo, boolean primario) {
        Button boton = new Button(this);
        boton.setText(titulo);
        boton.setAllCaps(false);
        boton.setTextSize(15);
        boton.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        boton.setTextColor(primario ? Color.WHITE : TURQUESA);
        boton.setMinHeight(dp(48));
        boton.setBackground(redondeado(primario ? TURQUESA : PANEL, 12));
        boton.setContentDescription(titulo);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(10);
        boton.setLayoutParams(p);
        return boton;
    }

    TextView texto(String valor, int tamano, int color, boolean negrita) {
        TextView texto = new TextView(this);
        texto.setText(valor);
        texto.setTextSize(tamano);
        texto.setTextColor(color);
        if (negrita) texto.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        texto.setPadding(0, dp(3), 0, dp(3));
        return texto;
    }

    private GradientDrawable redondeado(int color, int radio) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radio));
        drawable.setStroke(dp(1), BORDE);
        return drawable;
    }

    int dp(int valor) { return (int) (valor * getResources().getDisplayMetrics().density + 0.5f); }

    private android.content.SharedPreferences preferencias() { return getSharedPreferences("eurekabank", MODE_PRIVATE); }

    @Override protected void onActivityResult(int solicitud, int resultado, android.content.Intent datos) {
        super.onActivityResult(solicitud, resultado, datos);
        if (mashup != null) mashup.alSeleccionarImagen(solicitud, resultado, datos);
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (mashup != null) mashup.alResultadoPermiso(requestCode, grantResults);
    }

    @Override public void onBackPressed() {
        if (mashup != null && mashup.enPantalla()) {
            mashup.salir();
            mostrarDashboardCuentas();
        } else if (cuentaActiva != null) {
            mostrarDashboardCuentas();
        } else {
            super.onBackPressed();
        }
    }
    @Override protected void onDestroy() { tareas.shutdownNow(); super.onDestroy(); }
    @FunctionalInterface interface Tarea { Object ejecutar() throws Exception; }
}
