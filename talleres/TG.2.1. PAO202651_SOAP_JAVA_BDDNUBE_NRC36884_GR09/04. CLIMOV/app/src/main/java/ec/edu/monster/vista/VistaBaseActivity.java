package ec.edu.monster.vista;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.modelo.Movimiento;
import java.util.List;

abstract class VistaBaseActivity extends Activity {
    private LinearLayout contenido;
    final int menta = Color.rgb(92, 53, 178);
    final int texto = Color.rgb(33, 25, 51);
    final int azulOscuro = Color.rgb(71, 35, 143);
    final int muted = Color.rgb(101, 93, 116);

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        contenido = new LinearLayout(this);
        contenido.setOrientation(LinearLayout.VERTICAL);
        contenido.setPadding(dp(20), dp(24), dp(20), dp(24));
        contenido.setBackgroundColor(Color.rgb(247, 245, 251));
        scroll.addView(contenido);
        setContentView(scroll);
    }

    final LinearLayout contenedor() {
        return contenido;
    }

    final void limpiarContenido() {
        if (contenido != null) {
            contenido.removeAllViews();
        }
    }

    final void encabezado(String titulo, String detalle) {
        TextView marca = new TextView(this);
        marca.setText("MONSTER  ·  BANCA");
        marca.setTextColor(menta);
        marca.setTextSize(12);
        marca.setTypeface(null, Typeface.BOLD);
        marca.setLetterSpacing(.12f);
        contenido.addView(marca, margen(dp(6)));

        TextView nombre = new TextView(this);
        nombre.setText("EurekaBank");
        nombre.setTextColor(texto);
        nombre.setTextSize(22);
        nombre.setTypeface(null, Typeface.BOLD);
        contenido.addView(nombre, margen(dp(20)));

        TextView h = new TextView(this);
        h.setText(titulo);
        h.setTextColor(texto);
        h.setTextSize(24);
        h.setTypeface(null, Typeface.BOLD);
        contenido.addView(h, margen(dp(6)));

        TextView sub = new TextView(this);
        sub.setText(detalle);
        sub.setTextColor(muted);
        sub.setTextSize(14);
        contenido.addView(sub, margen(dp(16)));
    }

    /**
     * Muestra un banner destacado y fijo de la cuenta activa seleccionada.
     * Retorna el TextView del saldo para poder actualizarlo en tiempo real.
     */
    final TextView bannerCuenta(Cuenta cuenta) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(14), dp(16), dp(14));
        panel.setBackground(fondo(Color.rgb(71, 35, 143), Color.rgb(92, 53, 178)));
        LinearLayout.LayoutParams lp = margen(dp(18));
        panel.setLayoutParams(lp);

        TextView chip = new TextView(this);
        chip.setText("CUENTA SELECCIONADA");
        chip.setTextColor(Color.rgb(220, 205, 247));
        chip.setTextSize(11);
        chip.setTypeface(null, Typeface.BOLD);
        panel.addView(chip);

        TextView numeroTxt = new TextView(this);
        numeroTxt.setText("Cuenta " + (cuenta != null ? cuenta.numero() : "") + "  ·  " + (cuenta != null ? cuenta.nombreMoneda() : ""));
        numeroTxt.setTextColor(Color.WHITE);
        numeroTxt.setTextSize(18);
        numeroTxt.setTypeface(null, Typeface.BOLD);
        numeroTxt.setPadding(0, dp(4), 0, dp(2));
        panel.addView(numeroTxt);

        TextView saldoTxt = new TextView(this);
        saldoTxt.setText("Saldo disponible: " + (cuenta != null ? cuenta.simbolo() + " " + cuenta.saldoFormateado() : "$ --"));
        saldoTxt.setTextColor(Color.WHITE);
        saldoTxt.setTextSize(16);
        panel.addView(saldoTxt);

        contenido.addView(panel);
        return saldoTxt;
    }

    final void imagenAcceso(int recurso) {
        android.widget.ImageView imagen = new android.widget.ImageView(this);
        imagen.setImageResource(recurso);
        imagen.setContentDescription("Imagen de acceso a EurekaBank");
        imagen.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        imagen.setBackground(fondo(Color.WHITE, Color.rgb(231, 224, 239)));
        LinearLayout.LayoutParams parametros = margen(dp(18));
        parametros.height = dp(132);
        contenido.addView(imagen, parametros);
    }

    final EditText campo(String etiqueta, int tipo) {
        TextView label = new TextView(this);
        label.setText(etiqueta);
        label.setTextColor(texto);
        label.setTextSize(14);
        label.setTypeface(null, Typeface.BOLD);
        contenido.addView(label, margen(dp(6)));

        EditText field = new EditText(this);
        field.setHint(etiqueta);
        field.setSingleLine(true);
        field.setTextColor(texto);
        field.setHintTextColor(muted);
        field.setTextSize(16);
        field.setInputType(tipo);
        field.setPadding(dp(14), dp(8), dp(14), dp(8));
        field.setBackground(fondo(Color.WHITE, Color.rgb(201, 182, 232)));
        field.setMinHeight(dp(52));
        contenido.addView(field, margen(dp(12)));
        return field;
    }

    final LinearLayout contenedorMovimientos() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        contenido.addView(c, margen(dp(14)));
        return c;
    }

    final void renderizarMovimientos(LinearLayout contenedor, List<Movimiento> movimientos, Cuenta cuenta) {
        contenedor.removeAllViews();
        if (movimientos == null || movimientos.isEmpty()) {
            TextView vacio = new TextView(this);
            vacio.setText("No hay movimientos registrados para esta cuenta.");
            vacio.setTextColor(muted);
            vacio.setTextSize(14);
            vacio.setPadding(dp(8), dp(12), dp(8), dp(12));
            contenedor.addView(vacio);
            return;
        }

        String simbolo = cuenta != null ? cuenta.simbolo() : "$";

        for (Movimiento m : movimientos) {
            boolean esIngreso = m.accion != null && (m.accion.toUpperCase().contains("INGRESO") || m.accion.toUpperCase().contains("CREDITO") || m.accion.toUpperCase().contains("DEP"));
            int colorMonto = esIngreso ? Color.rgb(27, 96, 65) : Color.rgb(220, 38, 38);
            String signo = esIngreso ? "+ " : "- ";

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(16), dp(12), dp(16), dp(12));
            card.setBackground(fondo(Color.WHITE, Color.rgb(231, 224, 239)));
            LinearLayout.LayoutParams lp = margen(dp(8));
            card.setLayoutParams(lp);

            // Fila 1: Tipo a la izquierda, Monto con divisa a la derecha
            LinearLayout fila1 = new LinearLayout(this);
            fila1.setOrientation(LinearLayout.HORIZONTAL);
            fila1.setGravity(android.view.Gravity.CENTER_VERTICAL);

            TextView tipoTxt = new TextView(this);
            tipoTxt.setText(m.tipo != null ? m.tipo.toUpperCase() : "MOVIMIENTO");
            tipoTxt.setTextColor(texto);
            tipoTxt.setTextSize(14);
            tipoTxt.setTypeface(null, Typeface.BOLD);
            fila1.addView(tipoTxt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView montoTxt = new TextView(this);
            montoTxt.setText(signo + simbolo + " " + m.importeFormateado());
            montoTxt.setTextColor(colorMonto);
            montoTxt.setTextSize(16);
            montoTxt.setTypeface(null, Typeface.BOLD);
            fila1.addView(montoTxt);

            card.addView(fila1);

            // Fila 2: Fecha / Mov. # a la izquierda, Badge a la derecha
            LinearLayout fila2 = new LinearLayout(this);
            fila2.setOrientation(LinearLayout.HORIZONTAL);
            fila2.setGravity(android.view.Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams lpFila2 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lpFila2.topMargin = dp(4);
            fila2.setLayoutParams(lpFila2);

            TextView fechaTxt = new TextView(this);
            fechaTxt.setText(m.fecha + "  ·  Mov. #" + m.numero
                    + (m.cuentaReferencia.isEmpty() ? "" : "  ·  " + (esIngreso ? "Desde " : "Hacia ") + m.cuentaReferencia));
            fechaTxt.setTextColor(muted);
            fechaTxt.setTextSize(12);
            fila2.addView(fechaTxt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView badge = new TextView(this);
            badge.setText(m.accion != null ? m.accion.toUpperCase() : "");
            badge.setTextColor(esIngreso ? Color.rgb(27, 96, 65) : Color.rgb(185, 28, 28));
            badge.setTextSize(11);
            badge.setTypeface(null, Typeface.BOLD);
            badge.setBackground(fondo(esIngreso ? Color.rgb(228, 245, 236) : Color.rgb(254, 242, 242),
                                      esIngreso ? Color.rgb(187, 230, 206) : Color.rgb(254, 202, 202)));
            badge.setPadding(dp(8), dp(2), dp(8), dp(2));
            fila2.addView(badge);

            card.addView(fila2);
            contenedor.addView(card);
        }
    }

    final Button accion(String etiqueta, Runnable tarea) {
        Button button = new Button(this);
        button.setText(etiqueta);
        button.setTextColor(Color.WHITE);
        button.setTextSize(15);
        button.setTypeface(null, Typeface.BOLD);
        button.setAllCaps(false);
        button.setBackground(fondo(azulOscuro, azulOscuro));
        button.setMinHeight(dp(52));
        button.setOnClickListener(v -> tarea.run());
        contenido.addView(button, margen(dp(14)));
        return button;
    }

    final Button botonSecundario(String etiqueta, Runnable tarea) {
        Button button = new Button(this);
        button.setText(etiqueta);
        button.setTextColor(azulOscuro);
        button.setTextSize(14);
        button.setTypeface(null, Typeface.BOLD);
        button.setAllCaps(false);
        button.setBackground(fondo(Color.rgb(240, 233, 255), Color.rgb(240, 233, 255)));
        button.setMinHeight(dp(48));
        button.setOnClickListener(v -> tarea.run());
        contenido.addView(button, margen(dp(12)));
        return button;
    }

    final TextView salida() {
        TextView textoView = new TextView(this);
        textoView.setTextColor(texto);
        textoView.setTextSize(14);
        textoView.setContentDescription("Resultado de la operación");
        contenido.addView(textoView, margen(dp(14)));
        return textoView;
    }

    final void mensaje(String textoMsg) {
        Toast.makeText(this, textoMsg, Toast.LENGTH_LONG).show();
    }

    final void esperar(Button boton) {
        boton.setEnabled(false);
        boton.setText("Procesando...");
    }

    final void listo(Button boton, String etiqueta) {
        boton.setEnabled(true);
        boton.setText(etiqueta);
    }

    final int dp(int pixeles) {
        return (int) (pixeles * getResources().getDisplayMetrics().density + 0.5f);
    }

    final LinearLayout.LayoutParams margen(int abajo) {
        LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        parametros.setMargins(0, 0, 0, abajo);
        return parametros;
    }

    final GradientDrawable fondo(int color, int borde) {
        GradientDrawable figura = new GradientDrawable();
        figura.setShape(GradientDrawable.RECTANGLE);
        figura.setColor(color);
        figura.setCornerRadius(dp(12));
        figura.setStroke(dp(1), borde);
        return figura;
    }
}
