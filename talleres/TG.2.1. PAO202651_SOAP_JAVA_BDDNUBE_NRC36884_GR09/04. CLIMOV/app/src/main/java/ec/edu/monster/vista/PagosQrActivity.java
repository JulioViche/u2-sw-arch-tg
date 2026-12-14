package ec.edu.monster.vista;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.InputType;
import android.util.Base64;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.journeyapps.barcodescanner.ScanIntentResult;
import com.journeyapps.barcodescanner.ScanOptions;
import ec.edu.monster.controlador.EurekaControlador;
import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.modelo.Establecimiento;
import ec.edu.monster.modelo.PagoQr;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;

public final class PagosQrActivity extends VistaBaseActivity {
    private static final int SELECCIONAR_IMAGEN = 42,
            ESCANEAR_VIVO = 44, PERMISO_CAMARA_VIVO = 45, PERMISO_GALERIA = 46;
    private final EurekaControlador controlador = new EurekaControlador();
    private String token;
    private Cuenta cuentaActiva;
    private EditText txtTokenQr;
    private EditText txtImporte;
    private ImageView imgQr;
    private Button btnPagar;
    private TextView txtHistorial;
    private TextView txtAviso;
    private Button btnGaleria;
    private byte[] qrPng;
    private int revisionQr;
    private String qrNombre, qrToken;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        token = getIntent().getStringExtra(MenuActivity.TOKEN);
        cuentaActiva = obtenerCuentaActiva();

        encabezado("Pagos con QR", "Pague a comercios afiliados desde su cuenta.");
        bannerCuenta(cuentaActiva);
        abrirTarjeta();

        imgQr = new ImageView(this);
        imgQr.setAdjustViewBounds(true);
        LinearLayout.LayoutParams imgLp = new LinearLayout.LayoutParams(dp(180), dp(180));
        imgLp.bottomMargin = dp(10);
        contenedor().addView(imgQr, imgLp);
        botonSecundario("Descargar QR", this::descargarQr);

        txtTokenQr = campo("Token QR del comercio", InputType.TYPE_CLASS_TEXT);
        botonSecundario("Escanear QR en vivo", this::escanearEnVivo);
        btnGaleria = botonSecundario("Elegir imagen", () -> startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT)
                .setType("image/*").addCategory(Intent.CATEGORY_OPENABLE), SELECCIONAR_IMAGEN));
        txtImporte = campo("Importe a pagar", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        txtImporte.setText("25.00");
        btnPagar = accion("Confirmar pago QR", this::pagar);
        txtAviso = salida();
        txtHistorial = salida();
        cerrarTarjeta();
        botonSecundario("‹ Volver a operaciones", this::finish);

        cargarDatos();
    }

    private void cargarDatos() {
        controlador.cargarDatosQr(token, comercios -> {
            if (revisionQr == 0 && txtTokenQr.getText().toString().isBlank()
                    && !comercios.isEmpty() && comercios.get(0).tokenQr() != null && !comercios.get(0).tokenQr().isBlank()) {
                var comercio = comercios.get(0);
                txtTokenQr.setText(comercio.tokenQr());
                actualizarVistaQr(comercio.tokenQr(), comercio.nombre(), null);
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
        }, err -> error(txtAviso, err));
    }

    private void pagar() {
        String codigo = txtTokenQr.getText().toString().trim();
        String importe = txtImporte.getText().toString().trim();
        if (codigo.isEmpty()) { error(txtAviso, "Escanee o elija el código QR del comercio antes de pagar."); return; }
        if (importe.isEmpty()) { error(txtAviso, ec.edu.monster.controlador.MensajeError.IMPORTE); return; }
        confirmar("Confirmar pago", "¿Pagar " + importe + " al comercio con la cuenta " + cuentaActiva.numero() + "?", "Pagar",
                () -> enviarPago(codigo, importe), () -> info(txtAviso, "Pago cancelado. No se movió dinero."));
    }

    private void enviarPago(String codigo, String importe) {
        info(txtAviso, "Procesando el pago…");
        esperar(btnPagar);
        controlador.pagarConQr(token, cuentaActiva.numero(), codigo, importe, pago -> {
            listo(btnPagar, "Confirmar pago QR");
            exito(txtAviso, "Pago confirmado. Referencia: " + pago.referencia());
            cargarDatos();
        }, err -> {
            listo(btnPagar, "Confirmar pago QR");
            error(txtAviso, err);
        });
    }

    /** Abre la vista previa de la cámara; el QR se detecta solo y llena el token. */
    private void escanearEnVivo() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, PERMISO_CAMARA_VIVO);
            return;
        }
        startActivityForResult(new ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt("Apunte la cámara al código QR del comercio").setBeepEnabled(false)
                .setOrientationLocked(true).createScanIntent(this), ESCANEAR_VIVO);
    }

    @Override
    public void onRequestPermissionsResult(int solicitud, String[] permisos, int[] resultados) {
        super.onRequestPermissionsResult(solicitud, permisos, resultados);
        if (solicitud == PERMISO_GALERIA) {
            if (resultados.length > 0 && resultados[0] == PackageManager.PERMISSION_GRANTED) descargarQr();
            else error(txtAviso, "Se necesita el permiso de almacenamiento para guardar el código QR. Actívelo en los ajustes del teléfono.");
            return;
        }
        if (solicitud != PERMISO_CAMARA_VIVO) return;
        if (resultados.length > 0 && resultados[0] == PackageManager.PERMISSION_GRANTED) {
            escanearEnVivo();
        } else error(txtAviso, "Se necesita el permiso de cámara para escanear el código QR. Actívelo en los ajustes del teléfono.");
    }

    @Override
    protected void onActivityResult(int solicitud, int resultado, Intent datos) {
        super.onActivityResult(solicitud, resultado, datos);
        if (resultado != RESULT_OK) return;
        if (solicitud == ESCANEAR_VIVO) {
            String leido = ScanIntentResult.parseActivityResult(resultado, datos).getContents();
            if (leido == null) return;
            actualizarVistaQr(PagoQr.tokenDeQr(leido), null, null);
            usarCodigo(leido);
            return;
        }
        Uri imagen = solicitud == SELECCIONAR_IMAGEN && datos != null ? datos.getData() : null;
        if (imagen == null) return;
        String etiqueta = btnGaleria.getText().toString();
        esperar(btnGaleria);
        int revision = ++revisionQr;
        controlador.leerQr(token, () -> leerImagen(imagen), (codigo, foto) -> {
            listo(btnGaleria, etiqueta);
            if (revision != revisionQr || isFinishing() || isDestroyed()) return;
            actualizarVistaQr(PagoQr.tokenDeQr(codigo), null, foto);
            usarCodigo(codigo);
        }, err -> {
            listo(btnGaleria, etiqueta);
            error(txtAviso, err);
        });
    }

    private void actualizarVistaQr(String codigo, String nombre, byte[] foto) {
        if (codigo.isBlank()) return;
        int revision = ++revisionQr;
        qrPng = null;
        imgQr.setImageBitmap(foto == null ? null : BitmapFactory.decodeByteArray(foto, 0, foto.length));
        controlador.generarQrBase64(token, codigo, b64 -> {
            if (revision != revisionQr || isFinishing() || isDestroyed()) return;
            byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
            qrPng = bytes;
            qrNombre = nombre;
            qrToken = codigo;
            if (foto == null) imgQr.setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
        });
    }

    /** QR estático: el cliente escribe el importe. Cobro dinámico (64 hex): el importe lo fija el servidor y se bloquea. */
    private void usarCodigo(String leido) {
        String codigo = PagoQr.tokenDeQr(leido);
        txtTokenQr.setText(codigo);
        txtImporte.setEnabled(true);
        if (!codigo.matches("[0-9A-Fa-f]{64}")) {
            exito(txtAviso, "Código QR leído. Ingrese el importe y confirme el pago.");
            return;
        }
        controlador.resolverSolicitudPago(token, codigo, s -> {
            txtImporte.setText(s.get("importe"));
            txtImporte.setEnabled(false);
            String cobro = s.get("establecimiento") + " cobra " + s.get("moneda") + " " + s.get("importe");
            if ("true".equals(s.get("pagada"))) error(txtAviso, cobro + ": este cobro ya fue pagado.");
            else if ("true".equals(s.get("vigente"))) info(txtAviso, cobro + ". Vence " + s.get("expira").replace('T', ' ') + ".");
            else error(txtAviso, cobro + ": el código venció. Pida al comercio uno nuevo.");
        }, err -> error(txtAviso, err));
    }

    /** Guarda en la galería (Imágenes/EurekaBank) el PNG tal como lo generó el servidor. */
    private void descargarQr() {
        if (qrPng == null) {
            error(txtAviso, "El código QR aún no está disponible.");
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, PERMISO_GALERIA);
            return;
        }
        try {
            guardarEnGaleria(qrPng, Establecimiento.nombreArchivoQr(qrNombre, qrToken));
            exito(txtAviso, "QR guardado en la galería.");
        } catch (IOException | RuntimeException e) {
            error(txtAviso, "No se pudo guardar el QR en la galería. Revise el espacio y los permisos del teléfono.");
        }
    }

    private void guardarEnGaleria(byte[] png, String archivo) throws IOException {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentResolver cr = getContentResolver();
            ContentValues v = new ContentValues();
            v.put(MediaStore.Images.Media.DISPLAY_NAME, archivo);
            v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            v.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/EurekaBank");
            v.put(MediaStore.Images.Media.IS_PENDING, 1);
            Uri uri = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
            if (uri == null) throw new IOException("la galería no aceptó el archivo.");
            try (OutputStream salida = cr.openOutputStream(uri)) {
                if (salida == null) throw new IOException("no se pudo abrir el archivo.");
                salida.write(png);
            } catch (IOException e) {
                cr.delete(uri, null, null);
                throw e;
            }
            v.clear();
            v.put(MediaStore.Images.Media.IS_PENDING, 0);
            cr.update(uri, v, null, null);
        } else {
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "EurekaBank");
            if (!dir.exists() && !dir.mkdirs()) throw new IOException("no se pudo crear la carpeta de imágenes.");
            File archivoQr = new File(dir, archivo);
            try (FileOutputStream salida = new FileOutputStream(archivoQr)) {
                salida.write(png);
            }
            MediaScannerConnection.scanFile(this, new String[]{archivoQr.getAbsolutePath()}, new String[]{"image/png"}, null);
        }
    }

    /** Reduce la imagen (hasta ~1600 px) y la codifica en Base64 (JPEG) para el servidor. */
    private byte[] leerImagen(Uri imagen) throws IOException {
        BitmapFactory.Options limites = new BitmapFactory.Options();
        limites.inJustDecodeBounds = true;
        try (InputStream entrada = getContentResolver().openInputStream(imagen)) {
            BitmapFactory.decodeStream(entrada, null, limites);
        }
        BitmapFactory.Options opciones = new BitmapFactory.Options();
        opciones.inSampleSize = 1;
        while (Math.max(limites.outWidth, limites.outHeight) / opciones.inSampleSize > 1600) opciones.inSampleSize *= 2;
        Bitmap bmp;
        try (InputStream entrada = getContentResolver().openInputStream(imagen)) {
            bmp = BitmapFactory.decodeStream(entrada, null, opciones);
        }
        if (bmp == null) throw new IOException("No se pudo abrir la imagen.");
        try {
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, salida);
            return salida.toByteArray();
        } finally {
            bmp.recycle();
        }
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
