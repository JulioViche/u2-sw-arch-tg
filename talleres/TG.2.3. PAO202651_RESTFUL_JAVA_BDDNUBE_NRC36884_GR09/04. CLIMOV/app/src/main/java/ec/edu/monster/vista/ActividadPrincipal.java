package ec.edu.monster.vista;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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
    private static final int TEXTO = Color.rgb(33, 25, 51);
    private static final int MUTED = Color.rgb(101, 93, 116);
    private static final int TURQUESA = Color.rgb(92, 53, 178);
    private static final int AZUL_OSCURO = Color.rgb(33, 17, 57);
    private static final int BORDE = Color.rgb(231, 224, 239);

    private final ControladorCliente controlador = new ControladorCliente();
    private final ExecutorService tareas = Executors.newSingleThreadExecutor();
    private final Handler principal = new Handler(Looper.getMainLooper());

    private PantallasMashup mashup;
    LinearLayout raiz;
    private EditText usuario;
    private EditText contrasena;
    TextView estado;
    private static final int EXITO = Color.rgb(21, 128, 61);
    private static final int ERROR = Color.rgb(185, 28, 28);

    /** Avisos al usuario: verde si salió bien, rojo si falló, gris si solo informa. */
    void exito(String texto) { avisar("\u2713 " + texto, EXITO); }
    void error(String texto) { avisar("\u26A0 " + texto, ERROR); }
    void info(String texto) { avisar(texto, MUTED); }
    private void avisar(String texto, int color) { estado.setTextColor(color); estado.setText(texto); }

    /** Pide confirmación antes de mover dinero; {@code alConfirmar} solo corre si el usuario acepta. */
    void confirmar(String titulo, String mensaje, String accion, Runnable alConfirmar) {
        new android.app.AlertDialog.Builder(this).setTitle(titulo).setMessage(mensaje)
                .setPositiveButton(accion, (d, w) -> alConfirmar.run())
                .setNegativeButton("Cancelar", (d, w) -> info("Operación cancelada. No se movió dinero."))
                .show();
    }

    /** Importe positivo con hasta dos decimales (acepta coma o punto), o null si no es válido. */
    static BigDecimal leerImporte(String texto) {
        try {
            BigDecimal valor = new BigDecimal(texto.trim().replace(',', '.'));
            return valor.signum() > 0 && valor.scale() <= 2 ? valor : null;
        } catch (NumberFormatException e) { return null; }
    }

    private String saldoInsuficiente(BigDecimal valor) {
        return cuentaActiva.saldo() != null && valor.compareTo(cuentaActiva.saldo()) > 0
                ? "Saldo insuficiente: dispone de " + cuentaActiva.simbolo() + " " + cuentaActiva.saldoFormateado() + "." : null;
    }
    private Button botonAccion;
    private boolean enDetalleCuenta;

    // Estado de la cuenta actualmente seleccionada para operar
    private Cuenta cuentaActiva;

    @Override protected void onCreate(Bundle estadoGuardado) {
        super.onCreate(estadoGuardado);
        getWindow().setStatusBarColor(FONDO);
        getWindow().setNavigationBarColor(FONDO);
        mostrarLogin();
    }

    private void mostrarLogin() {
        cuentaActiva = null;
        enDetalleCuenta = false;
        iniciarContenido();
        encabezado("Banca Móvil", "Inicie sesión para continuar");
        LinearLayout tarjeta = tarjeta();
        raiz.addView(tarjeta);

        android.widget.ImageView hero = new android.widget.ImageView(this);
        hero.setImageResource(ec.edu.monster.R.drawable.login_hero);
        hero.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        hero.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        hero.setBackground(redondeado(Color.WHITE, 14));
        hero.setClipToOutline(true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(132));
        p.bottomMargin = dp(10);
        tarjeta.addView(hero, p);

        tarjeta.addView(texto("Usuario", 13, TEXTO, true));
        usuario = campo("Usuario", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        usuario.setHint("Ingrese su usuario");
        tarjeta.addView(usuario);
        tarjeta.addView(texto("Contraseña", 13, TEXTO, true));
        contrasena = campo("Contraseña", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        contrasena.setHint("Ingrese su contraseña");
        tarjeta.addView(contrasena);

        Button visibilidad = boton("Mostrar contraseña", false);
        visibilidad.setOnClickListener(v -> {
            boolean mostrar = contrasena.getTransformationMethod() instanceof PasswordTransformationMethod;
            contrasena.setTransformationMethod(mostrar ? null : PasswordTransformationMethod.getInstance());
            contrasena.setSelection(contrasena.length());
            visibilidad.setText(mostrar ? "Ocultar contraseña" : "Mostrar contraseña");
        });
        tarjeta.addView(visibilidad);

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
        if (nombre.isEmpty() || clave.isEmpty()) {
            error(nombre.isEmpty() ? "Ingrese su usuario." : "Ingrese su contraseña.");
            return;
        }
        ejecutar(() -> {
            try { return controlador.iniciarSesion(nombre, clave) ? null : "Usuario o contraseña incorrectos."; }
            catch (java.io.IOException e) { return ec.edu.monster.controlador.MensajeError.de(e, ec.edu.monster.controlador.MensajeError.SIN_CONEXION); }
        }, error -> {
            if (error == null) {
                mostrarDashboardCuentas();
            } else {
                error((String) error);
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
        cuentaActiva = null;
        enDetalleCuenta = false;
        iniciarContenido();
        encabezado("Mis Cuentas", "Hola, " + controlador.usuarioActual() + ". Seleccione una cuenta para operar:");
        estado = texto("", 14, MUTED, false);
        raiz.addView(estado);

        List<Cuenta> cuentas = controlador.cuentas();
        if (cuentas.isEmpty()) {
            raiz.addView(texto("No hay cuentas activas asignadas a este usuario.", 14, MUTED, false));
            mostrarServicios(raiz, this::mostrarDashboardCuentas);
        }

        for (Cuenta c : cuentas) {
            Cuenta cuentaFija = c;
            LinearLayout fila = new LinearLayout(this);
            fila.setOrientation(LinearLayout.VERTICAL);
            fila.setPadding(dp(16), dp(14), dp(16), dp(14));
            fila.setBackground(redondeado(Color.WHITE, 16));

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

            raiz.addView(fila);
        }
        agregarSalir(raiz);
    }

    private void mostrarOperacionesCuenta(Cuenta cuenta) {
        cuentaActiva = cuenta;
        enDetalleCuenta = false;
        iniciarContenido();
        encabezado("Operaciones", "Gestión integral de la cuenta activa.");
        agregarBanner();

        LinearLayout operaciones = tarjeta();
        operaciones.addView(texto("Operaciones de cuenta", 17, TEXTO, true));
        agregarBoton(operaciones, "Consultar movimientos", true, this::mostrarMovimientos);
        agregarBoton(operaciones, "Registrar depósito", true, this::mostrarDeposito);
        agregarBoton(operaciones, "Registrar retiro", true, this::mostrarRetiro);
        agregarBoton(operaciones, "Transferir", true, this::mostrarTransferencia);
        raiz.addView(operaciones);

        mostrarServicios(raiz, this::volverAOperaciones);
        agregarBoton(raiz, "‹ Cambiar cuenta", false, this::mostrarDashboardCuentas);
        agregarSalir(raiz);
    }

    private void mostrarServicios(LinearLayout destino, Runnable volver) {
        LinearLayout servicios = tarjeta();
        servicios.addView(texto("Servicios", 17, TEXTO, true));
        mashup = new PantallasMashup(this, controlador, volver);
        agregarBoton(servicios, "Conversión monetaria", false, mashup::conversion);
        agregarBoton(servicios, "Pagos con código QR", false, mashup::pagarQr);
        agregarBoton(servicios, "Agencias y rutas", false, mashup::agencias);
        agregarBoton(servicios, "Mi perfil", false, mashup::perfil);
        if (controlador.esAdmin()) {
            agregarBoton(servicios, "Comercios y QR (Admin)", false, mashup::emitirQr);
        }
        destino.addView(servicios);
    }

    private void agregarSalir(LinearLayout destino) {
        Button salir = boton("Cerrar sesión", false);
        salir.setOnClickListener(v -> {
            botonAccion = salir;
            ejecutar(() -> { controlador.cerrarSesion(); return true; }, r -> mostrarLogin());
        });
        destino.addView(salir);
    }

    boolean tieneCuentaActiva() { return cuentaActiva != null; }

    private void volverAOperaciones() {
        mostrarOperacionesCuenta(cuentaActiva);
    }

    private TextView agregarBanner() {
        LinearLayout banner = tarjeta();
        banner.setBackground(redondeado(TURQUESA, 18));
        banner.addView(texto("CUENTA SELECCIONADA", 11, Color.rgb(231, 219, 255), true));
        banner.addView(texto("Cuenta " + cuentaActiva.numero() + " · " + cuentaActiva.nombreMoneda(), 19, Color.WHITE, true));
        TextView saldo = texto(textoSaldo(), 16, Color.WHITE, false);
        banner.addView(saldo);
        raiz.addView(banner);
        return saldo;
    }

    private String textoSaldo() {
        return "Saldo disponible: " + cuentaActiva.simbolo() + " " + cuentaActiva.saldoFormateado();
    }

    private void agregarVolver() {
        agregarBoton(raiz, "‹ Volver a operaciones", false, this::volverAOperaciones);
    }

    private void iniciarDetalle(String titulo, String detalle) {
        enDetalleCuenta = true;
        iniciarContenido();
        encabezado(titulo, detalle);
    }

    private LinearLayout formulario() {
        LinearLayout tarjeta = tarjeta();
        estado = texto("", 14, MUTED, false);
        tarjeta.addView(estado);
        raiz.addView(tarjeta);
        return tarjeta;
    }

    private void mostrarMovimientos() {
        iniciarDetalle("Movimientos", "Historial de transacciones de sus cuentas.");
        agregarVolver();
        agregarBanner();
        LinearLayout tarjeta = formulario();
        CheckBox todasLasCuentas = new CheckBox(this);
        todasLasCuentas.setText("Todas mis cuentas");
        todasLasCuentas.setChecked(true);
        tarjeta.addView(todasLasCuentas);
        Button btnActualizar = boton("Actualizar movimientos", false);
        LinearLayout vistaMovimientos = new LinearLayout(this);
        vistaMovimientos.setOrientation(LinearLayout.VERTICAL);
        tarjeta.addView(btnActualizar);
        tarjeta.addView(vistaMovimientos);

        Runnable actualizar = () -> {
            botonAccion = btnActualizar;
            cargarMovimientos(vistaMovimientos, todasLasCuentas);
        };
        btnActualizar.setOnClickListener(v -> actualizar.run());
        todasLasCuentas.setOnCheckedChangeListener((boton, marcado) -> actualizar.run());
        actualizar.run();
    }

    private void mostrarDeposito() {
        iniciarDetalle("Registrar depósito", "Acredite fondos a la cuenta seleccionada.");
        TextView saldoBanner = agregarBanner();
        LinearLayout tarjeta = formulario();
        EditText importeDeposito = campo("Importe a depositar", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        tarjeta.addView(importeDeposito);
        Button btnDepositar = boton("Registrar depósito", true);
        tarjeta.addView(btnDepositar);

        btnDepositar.setOnClickListener(v -> {
            botonAccion = btnDepositar;
            BigDecimal valor = leerImporte(importeDeposito.getText().toString());
            if (valor == null) { error(ec.edu.monster.controlador.MensajeError.IMPORTE); return; }

            String numeroCuenta = cuentaActiva.numero();
            ejecutar(() -> controlador.registrarDeposito(numeroCuenta, valor), res -> {
                if (Boolean.TRUE.equals(res)) {
                    exito("Depósito registrado.");
                    importeDeposito.setText("");
                    recargarSaldo(saldoBanner);
                } else {
                    error("El servidor rechazó el depósito. Verifique que la cuenta esté activa.");
                }
            });
        });
        agregarVolver();
    }

    private void mostrarRetiro() {
        iniciarDetalle("Registrar retiro", "Debite fondos de la cuenta seleccionada.");
        TextView saldoBanner = agregarBanner();
        LinearLayout tarjeta = formulario();
        EditText importeRetiro = campo("Importe a retirar", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        tarjeta.addView(importeRetiro);
        Button btnRetirar = boton("Registrar retiro", true);
        tarjeta.addView(btnRetirar);

        btnRetirar.setOnClickListener(v -> {
            botonAccion = btnRetirar;
            BigDecimal valor = leerImporte(importeRetiro.getText().toString());
            if (valor == null) { error(ec.edu.monster.controlador.MensajeError.IMPORTE); return; }
            String sinSaldo = saldoInsuficiente(valor);
            if (sinSaldo != null) { error(sinSaldo); return; }

            String numeroCuenta = cuentaActiva.numero();
            ejecutar(() -> controlador.registrarRetiro(numeroCuenta, valor), res -> {
                if (Boolean.TRUE.equals(res)) {
                    exito("Retiro registrado.");
                    importeRetiro.setText("");
                    recargarSaldo(saldoBanner);
                } else {
                    error("El servidor rechazó el retiro. Verifique su saldo disponible.");
                }
            });
        });
        agregarVolver();
    }

    private void mostrarTransferencia() {
        iniciarDetalle("Transferir", "Transferencia entre cuentas de la misma divisa.");
        TextView saldoBanner = agregarBanner();
        LinearLayout tarjeta = formulario();
        // El destino se escribe a mano (puede ser de otro cliente); las cuentas propias de la misma moneda solo se sugieren.
        List<Cuenta> destinos = controlador.cuentas().stream()
                .filter(c -> !c.numero().equals(cuentaActiva.numero()) && c.moneda().equals(cuentaActiva.moneda()))
                .toList();
        tarjeta.addView(texto("Cuenta de destino · 8 dígitos (misma moneda):", 12, MUTED, false));
        EditText campoDestino = campo("Ej. 00100003", InputType.TYPE_CLASS_NUMBER);
        campoDestino.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(8)});
        tarjeta.addView(campoDestino);
        if (!destinos.isEmpty()) {
            tarjeta.addView(texto("Tus otras cuentas en " + cuentaActiva.nombreMoneda() + ": "
                    + String.join(", ", destinos.stream().map(Cuenta::numero).toList()), 12, MUTED, false));
        }

        EditText importeTransferencia = campo("Importe a transferir", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        tarjeta.addView(importeTransferencia);
        Button btnTransferir = boton("Transferir", true);
        tarjeta.addView(btnTransferir);

        btnTransferir.setOnClickListener(v -> {
            botonAccion = btnTransferir;
            String destino = campoDestino.getText().toString().trim();
            if (!destino.matches("[0-9]{8}")) { error("La cuenta de destino debe tener exactamente 8 dígitos."); return; }
            if (destino.equals(cuentaActiva.numero())) { error("La cuenta de destino debe ser distinta de la cuenta de origen."); return; }

            BigDecimal valor = leerImporte(importeTransferencia.getText().toString());
            if (valor == null) { error(ec.edu.monster.controlador.MensajeError.IMPORTE); return; }
            String sinSaldo = saldoInsuficiente(valor);
            if (sinSaldo != null) { error(sinSaldo); return; }

            String numeroCuenta = cuentaActiva.numero();
            confirmar("Confirmar transferencia", "¿Transferir " + cuentaActiva.simbolo() + " " + valor.toPlainString()
                    + " desde la cuenta " + numeroCuenta + " a la cuenta " + destino + "?", "Transferir",
                    () -> ejecutar(() -> controlador.transferir(numeroCuenta, destino, valor), res -> {
                if (Boolean.TRUE.equals(res)) {
                    exito("Transferencia registrada a la cuenta " + destino + ".");
                    importeTransferencia.setText("");
                    recargarSaldo(saldoBanner);
                } else {
                    error("Transferencia rechazada. Verifique que la cuenta de destino exista, esté activa y sea de la misma moneda.");
                }
            }));
        });
        agregarVolver();
    }

    private void cargarMovimientos(LinearLayout contenedorMovimientos, CheckBox filtro) {
        boolean todas = filtro.isChecked();
        List<Cuenta> cuentas = todas ? List.copyOf(controlador.cuentas()) : List.of(cuentaActiva);
        filtro.setEnabled(false);
        contenedorMovimientos.removeAllViews();
        ejecutar(() -> {
            try {
                var historial = new java.util.LinkedHashMap<Cuenta, List<Movimiento>>();
                for (Cuenta cuenta : cuentas) {
                    List<Movimiento> lista = controlador.traerMovimientos(cuenta.numero());
                    if (!lista.isEmpty()) historial.put(cuenta, lista);
                }
                return historial;
            } finally {
                principal.post(() -> filtro.setEnabled(true));
            }
        }, resultado -> {
            @SuppressWarnings("unchecked") var historial = (java.util.Map<Cuenta, List<Movimiento>>) resultado;
            int total = historial.values().stream().mapToInt(List::size).sum();
            info(total == 0 ? "No hay movimientos registrados." : "Movimientos encontrados: " + total);
            historial.forEach((cuenta, lista) -> {
                if (todas) contenedorMovimientos.addView(texto("Cuenta " + cuenta.numero() + " · " + cuenta.nombreMoneda(), 14, TURQUESA, true));
                mostrarFilasMovimientos(contenedorMovimientos, cuenta, lista);
            });
        });
    }

    private void mostrarFilasMovimientos(LinearLayout contenedorMovimientos, Cuenta cuenta, List<Movimiento> lista) {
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
            fila1.addView(texto(signo + cuenta.simbolo() + " " + String.format(java.util.Locale.US, "%,.2f", m.importe()), 15, colorMonto, true));
            card.addView(fila1);

            LinearLayout fila2 = new LinearLayout(this);
            fila2.setOrientation(LinearLayout.HORIZONTAL);
            fila2.setGravity(android.view.Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams lpFila2 = new LinearLayout.LayoutParams(-1, -2);
            lpFila2.topMargin = dp(4);
            fila2.setLayoutParams(lpFila2);
            fila2.addView(texto(m.fecha() + "  ·  Mov. #" + m.numero()
                    + (m.cuentaReferencia().isEmpty() ? "" : "  ·  " + (esIngreso ? "Desde " : "Hacia ") + m.cuentaReferencia()),
                    12, MUTED, false), new LinearLayout.LayoutParams(0, -2, 1));

            TextView badge = texto(m.accion() != null ? m.accion().toUpperCase() : "", 11, esIngreso ? Color.rgb(15, 118, 110) : Color.rgb(185, 28, 28), true);
            badge.setBackground(redondeado(esIngreso ? Color.rgb(240, 253, 250) : Color.rgb(254, 242, 242), 6));
            badge.setPadding(dp(6), dp(2), dp(6), dp(2));
            fila2.addView(badge);
            card.addView(fila2);

            contenedorMovimientos.addView(card);
        }
    }

    private void recargarSaldo(TextView saldoBanner) {
        String numero = cuentaActiva.numero();
        tareas.execute(() -> {
            try {
                controlador.refrescarCuentas();
                Cuenta actualizada = controlador.cuentas().stream()
                        .filter(c -> c.numero().equals(numero))
                        .findFirst().orElse(null);
                principal.post(() -> {
                    if (actualizada != null && cuentaActiva != null && cuentaActiva.numero().equals(numero)) {
                        cuentaActiva = actualizada;
                        saldoBanner.setText(textoSaldo());
                    }
                });
            } catch (Exception error) {
                principal.post(() -> {
                    if (saldoBanner.isAttachedToWindow()) {
                        estado.append("\nNo se pudo actualizar el saldo.");
                    }
                });
            }
        });
    }

    void ejecutar(Tarea tarea, java.util.function.Consumer<Object> alCompletar) {
        Button botonEnCurso = botonAccion;
        LinearLayout pantallaEnCurso = raiz;
        if (botonEnCurso != null) botonEnCurso.setEnabled(false);
        info("Conectando con EurekaBank…");
        tareas.execute(() -> {
            Object valor = null;
            Exception error = null;
            try { valor = tarea.ejecutar(); }
            catch (Exception e) { error = e; }
            Object resultado = valor;
            Exception fallo = error;
            principal.post(() -> {
                if (botonEnCurso != null) botonEnCurso.setEnabled(true);
                if (raiz != pantallaEnCurso || isDestroyed()) return;
                if (fallo != null) {
                    error(ec.edu.monster.controlador.MensajeError.de(fallo, "No se pudo completar la solicitud. Inténtelo de nuevo."));
                } else {
                    info("Operación completada.");
                    alCompletar.accept(resultado);
                }
            });
        });
    }

    void iniciarContenido() {
        botonAccion = null;
        raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setPadding(dp(20), dp(26), dp(20), dp(26));
        raiz.setBackgroundColor(FONDO);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(FONDO);
        scroll.addView(raiz, new ScrollView.LayoutParams(-1, -2));
        setContentView(scroll);
    }

    LinearLayout tarjeta() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(18), dp(18), dp(18), dp(18));
        panel.setBackground(redondeado(PANEL, 18));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(14);
        panel.setLayoutParams(p);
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
        edit.setTextSize(14);
        edit.setMinHeight(dp(46));
        edit.setTypeface(Typeface.DEFAULT);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(10);
        edit.setLayoutParams(p);
        return edit;
    }

    Button boton(String titulo, boolean primario) {
        Button boton = new Button(this);
        boton.setText(titulo);
        boton.setAllCaps(false);
        boton.setStateListAnimator(null);
        boton.setTextSize(primario ? 15 : 14);
        boton.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        boton.setTextColor(primario ? Color.WHITE : TURQUESA);
        boton.setMinHeight(dp(primario ? 48 : 44));
        boton.setBackground(redondeado(primario ? TURQUESA : Color.rgb(240, 233, 255), 12));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(10);
        boton.setLayoutParams(p);
        return boton;
    }

    private void agregarBoton(LinearLayout destino, String titulo, boolean primario, Runnable accion) {
        Button vista = boton(titulo, primario);
        vista.setOnClickListener(v -> accion.run());
        destino.addView(vista);
    }

    void encabezado(String titulo, String detalle) {
        LinearLayout cabecera = new LinearLayout(this);
        cabecera.setGravity(android.view.Gravity.CENTER_VERTICAL);
        TextView logo = texto("EB", 16, Color.WHITE, true);
        logo.setGravity(android.view.Gravity.CENTER);
        logo.setBackground(redondeado(TURQUESA, 12));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(44), dp(44));
        p.rightMargin = dp(12);
        cabecera.addView(logo, p);

        LinearLayout marca = new LinearLayout(this);
        marca.setOrientation(LinearLayout.VERTICAL);
        TextView banco = texto("EUREKABANK", 12, TURQUESA, true);
        banco.setLetterSpacing(.14f);
        marca.addView(banco);
        marca.addView(texto("Banca digital", 12, MUTED, false));
        cabecera.addView(marca);
        raiz.addView(cabecera, margenInferior(16));

        raiz.addView(texto(titulo, 26, TEXTO, true));
        raiz.addView(texto(detalle, 14, MUTED, false), margenInferior(16));
    }

    private LinearLayout.LayoutParams margenInferior(int dp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = this.dp(dp);
        return p;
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
            mashup.regresar();
        } else if (enDetalleCuenta && cuentaActiva != null) {
            volverAOperaciones();
        } else if (cuentaActiva != null) {
            mostrarDashboardCuentas();
        } else {
            super.onBackPressed();
        }
    }
    @Override protected void onDestroy() { tareas.shutdownNow(); super.onDestroy(); }
    @FunctionalInterface interface Tarea { Object ejecutar() throws Exception; }
}
