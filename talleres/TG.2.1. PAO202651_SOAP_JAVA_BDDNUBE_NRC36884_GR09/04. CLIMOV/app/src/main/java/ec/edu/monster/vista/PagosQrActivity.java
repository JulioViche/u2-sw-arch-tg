package ec.edu.monster.vista;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.text.InputType;
import android.util.Base64;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import ec.edu.monster.controlador.EurekaControlador;
import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.modelo.PagoQr;
import java.math.BigDecimal;

public final class PagosQrActivity extends VistaBaseActivity {
    private final EurekaControlador controlador = new EurekaControlador();
    private String token;
    private Cuenta cuentaActiva;
    private EditText txtTokenQr;
    private EditText txtImporte;
    private ImageView imgQr;
    private Button btnPagar;
    private TextView txtHistorial;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        token = getIntent().getStringExtra(MenuActivity.TOKEN);
        cuentaActiva = obtenerCuentaActiva();

        encabezado("Pagos con QR", "Pague a comercios afiliados desde su cuenta.");
        bannerCuenta(cuentaActiva);

        imgQr = new ImageView(this);
        imgQr.setAdjustViewBounds(true);
        LinearLayout.LayoutParams imgLp = new LinearLayout.LayoutParams(dp(180), dp(180));
        imgLp.bottomMargin = dp(10);
        contenedor().addView(imgQr, imgLp);

        txtTokenQr = campo("Token QR del comercio", InputType.TYPE_CLASS_TEXT);
        txtImporte = campo("Importe a pagar", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        txtImporte.setText("25.00");
        btnPagar = accion("Confirmar pago QR", this::pagar);
        txtHistorial = salida();
        botonSecundario("Volver al menú", this::finish);

        cargarDatos();
    }

    private void cargarDatos() {
        controlador.cargarDatosQr(token, comercios -> {
            if (!comercios.isEmpty() && comercios.get(0).tokenQr() != null) {
                String tok = comercios.get(0).tokenQr();
                if (txtTokenQr.getText().toString().isBlank()) txtTokenQr.setText(tok);
                controlador.generarQrBase64(token, tok, b64 -> {
                    byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
                    Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                    imgQr.setImageBitmap(bmp);
                });
            }
        }, pagos -> {
            StringBuilder sb = new StringBuilder("Historial de pagos QR:\n");
            if (pagos.isEmpty()) sb.append("Sin pagos registrados.");
            for (PagoQr p : pagos) {
                sb.append("• ").append(p.referencia()).append(" | ").append(p.establecimiento())
                  .append(" | ").append(p.importe()).append(" ").append(p.moneda())
                  .append(" (").append(p.estado()).append(")\n");
            }
            txtHistorial.setText(sb.toString());
        }, this::mensaje);
    }

    private void pagar() {
        esperar(btnPagar);
        controlador.pagarConQr(token, cuentaActiva.numero(), txtTokenQr.getText().toString(),
                txtImporte.getText().toString(), pago -> {
            listo(btnPagar, "Confirmar pago QR");
            mensaje("Pago confirmado: " + pago.referencia());
            cargarDatos();
        }, err -> {
            listo(btnPagar, "Confirmar pago QR");
            mensaje(err);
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
