package ec.edu.monster.vista;

import android.os.Bundle;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import ec.edu.monster.controlador.EurekaControlador;

public final class ConversionActivity extends VistaBaseActivity {
    private static final String[] MONEDAS = {"USD", "EUR", "GBP", "MXN", "COP", "PEN", "BRL", "CHF", "JPY"};
    private final EurekaControlador controlador = new EurekaControlador();
    private String token;
    private Spinner spOrigen;
    private Spinner spDestino;
    private EditText txtMonto;
    private Button btnConvertir;
    private TextView txtResultado;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        token = getIntent().getStringExtra(MenuActivity.TOKEN);

        encabezado("Conversión Monetaria", "Tasas en tiempo real (Frankfurter API).");
        abrirTarjeta();

        spOrigen = new Spinner(this);
        spDestino = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, MONEDAS);
        spOrigen.setAdapter(adapter);
        spDestino.setAdapter(adapter);
        spDestino.setSelection(1);

        contenedor().addView(spOrigen, margen(dp(8)));
        contenedor().addView(spDestino, margen(dp(8)));

        txtMonto = campo("Monto a convertir", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        txtMonto.setText("100.00");
        btnConvertir = accion("Convertir divisa", this::convertir);
        txtResultado = salida();
        cerrarTarjeta();
        botonSecundario("‹ Volver a operaciones", this::finish);
    }

    private void convertir() {
        String origen = (String) spOrigen.getSelectedItem();
        String destino = (String) spDestino.getSelectedItem();
        info(txtResultado, "Consultando la tasa de cambio…");
        esperar(btnConvertir);
        controlador.convertirMoneda(token, origen, destino, txtMonto.getText().toString(), res -> {
            listo(btnConvertir, "Convertir divisa");
            exito(txtResultado, res.montoOriginal() + " " + res.origen() + " = "
                    + res.montoConvertido() + " " + res.destino()
                    + "\nTasa: 1 " + res.origen() + " = " + res.tasa() + " " + res.destino()
                    + "\nFecha: " + res.fecha());
        }, err -> {
            listo(btnConvertir, "Convertir divisa");
            error(txtResultado, err);
        });
    }
}
