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
import androidx.core.content.FileProvider;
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
    private static final int TOMAR_FOTO = 41, SELECCIONAR_IMAGEN = 42, PERMISO_CAMARA = 43,
            ESCANEAR_VIVO = 44, PERMISO_CAMARA_VIVO = 45, PERMISO_GALERIA = 46;
    private final EurekaControlador controlador = new EurekaControlador();
    private String token;
    private Cuenta cuentaActiva;
    private EditText txtTokenQr;
    private EditText txtImporte;
    private ImageView imgQr;
    private Button btnPagar;
    private TextView txtHistorial;
    private Button btnCamara;
    private Button btnGaleria;
    private Uri fotoUri;
    private byte[] qrPng;
    private String qrNombre, qrToken;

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
        botonSecundario("Descargar QR", this::descargarQr);

        txtTokenQr = campo("Token QR del comercio", InputType.TYPE_CLASS_TEXT);
        botonSecundario("Escanear QR en vivo", this::escanearEnVivo);
        btnCamara = botonSecundario("Escanear con cámara", this::escanearConCamara);
        btnGaleria = botonSecundario("Subir imagen", () -> startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT)
                .setType("image/*").addCategory(Intent.CATEGORY_OPENABLE), SELECCIONAR_IMAGEN));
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
                    qrPng = bytes;
                    qrNombre = comercios.get(0).nombre();
                    qrToken = tok;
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

    private void escanearConCamara() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, PERMISO_CAMARA);
            return;
        }
        try {
            File dir = new File(getCacheDir(), "images");
            if (!dir.exists() && !dir.mkdirs()) throw new IOException("No se pudo preparar la carpeta de fotos.");
            fotoUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", File.createTempFile("qr_", ".jpg", dir));
            Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT, fotoUri)
                    .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(i, TOMAR_FOTO);
        } catch (Exception e) {
            mensaje("No se pudo abrir la cámara: " + e.getMessage());
        }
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
            else mensaje("Se necesita el permiso de almacenamiento para guardar el código QR.");
            return;
        }
        if (solicitud != PERMISO_CAMARA && solicitud != PERMISO_CAMARA_VIVO) return;
        if (resultados.length > 0 && resultados[0] == PackageManager.PERMISSION_GRANTED) {
            if (solicitud == PERMISO_CAMARA) escanearConCamara(); else escanearEnVivo();
        } else mensaje("Se necesita el permiso de cámara para escanear el código QR.");
    }

    @Override
    protected void onActivityResult(int solicitud, int resultado, Intent datos) {
        super.onActivityResult(solicitud, resultado, datos);
        if (resultado != RESULT_OK) return;
        if (solicitud == ESCANEAR_VIVO) {
            String leido = ScanIntentResult.parseActivityResult(resultado, datos).getContents();
            if (leido == null) return;
            txtTokenQr.setText(PagoQr.tokenDeQr(leido));
            mensaje("Código QR leído.");
            return;
        }
        Uri imagen = solicitud == TOMAR_FOTO ? fotoUri
                : solicitud == SELECCIONAR_IMAGEN && datos != null ? datos.getData() : null;
        if (imagen == null) return;
        Button boton = solicitud == TOMAR_FOTO ? btnCamara : btnGaleria;
        String etiqueta = boton.getText().toString();
        esperar(boton);
        controlador.leerQr(token, () -> imagenBase64(imagen), tokenQr -> {
            listo(boton, etiqueta);
            txtTokenQr.setText(tokenQr);
            mensaje("Código QR leído.");
        }, err -> {
            listo(boton, etiqueta);
            mensaje(err);
        });
    }

    /** Guarda en la galería (Imágenes/EurekaBank) el PNG tal como lo generó el servidor. */
    private void descargarQr() {
        if (qrPng == null) {
            mensaje("El código QR aún no está disponible.");
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, PERMISO_GALERIA);
            return;
        }
        try {
            guardarEnGaleria(qrPng, Establecimiento.nombreArchivoQr(qrNombre, qrToken));
            mensaje("QR guardado en la galería.");
        } catch (IOException | RuntimeException e) {
            mensaje("No se pudo guardar el QR: " + e.getMessage());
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
    private String imagenBase64(Uri imagen) throws IOException {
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
            return Base64.encodeToString(salida.toByteArray(), Base64.NO_WRAP);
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
