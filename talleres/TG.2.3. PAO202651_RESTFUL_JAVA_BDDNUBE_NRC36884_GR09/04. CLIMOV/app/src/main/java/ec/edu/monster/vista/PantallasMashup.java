package ec.edu.monster.vista;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationManager;
import android.text.InputType;
import android.util.Base64;
import android.webkit.GeolocationPermissions;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import ec.edu.monster.controlador.ControladorCliente;
import ec.edu.monster.modelo.Agencia;
import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.modelo.Establecimiento;
import ec.edu.monster.modelo.PagoQr;
import ec.edu.monster.modelo.TasaCambio;
import com.journeyapps.barcodescanner.ScanIntentResult;
import com.journeyapps.barcodescanner.ScanOptions;
import java.math.BigDecimal;
import java.util.List;

/** Pantallas del Mashup en el móvil: conversión, pagos QR, historial y agencias con mapa. */
final class PantallasMashup {
    private static final int SELECCIONAR_IMAGEN = 41;
    private static final int TOMAR_FOTO = 42;
    private static final int PERMISO_UBICACION = 43;
    private static final int PERMISO_CAMARA = 44, PERMISO_CAMARA_VIVO = 45, ESCANEAR_VIVO = 46, PERMISO_GALERIA = 47;
    private static final int TEXTO = Color.rgb(33, 25, 51), MUTED = Color.rgb(101, 93, 116), TURQUESA = Color.rgb(92, 53, 178);
    private static final String[] MONEDAS = {"USD", "EUR", "GBP", "MXN", "COP", "PEN", "BRL", "CHF", "JPY"};

    private final ActividadPrincipal a;
    private final ControladorCliente controlador;
    private final Runnable volver;
    private boolean enPantalla;
    private String avisoHistorial;
    private Runnable alPermisoUbicacion = () -> { };
    private EditText contenidoQr;
    private TextView comercioLeido;
    private android.net.Uri fotoUri;
    private byte[] qrPng;
    private String qrNombre, qrToken;

    PantallasMashup(ActividadPrincipal actividad, ControladorCliente controlador, Runnable volver) {
        this.a = actividad;
        this.controlador = controlador;
        this.volver = volver;
    }

    boolean enPantalla() { return enPantalla; }
    void salir() { enPantalla = false; }

    void conversion() {
        LinearLayout t = pantalla("Conversión de divisas", "Tasa de referencia de Frankfurter; no mueve dinero.");
        Spinner origen = monedas(t, 0), destino = monedas(t, 1);
        EditText importe = a.campo("Importe", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        importe.setText("100.00");
        t.addView(importe);
        TextView resultado = a.texto("", 20, TEXTO, true);
        Button consultar = a.boton("Consultar conversión", true);
        consultar.setOnClickListener(v -> {
            BigDecimal monto = importe(importe);
            if (monto == null) return;
            String o = (String) origen.getSelectedItem(), d = (String) destino.getSelectedItem();
            a.ejecutar(() -> controlador.convertirMoneda(o, d, monto), r -> {
                TasaCambio tc = (TasaCambio) r;
                resultado.setText(tc.montoOriginal() + " " + tc.origen() + " = " + tc.montoConvertido() + " " + tc.destino());
                a.estado.setText("Tasa " + tc.tasa() + "  referencia " + tc.fecha());
            });
        });
        t.addView(consultar);
        t.addView(resultado);
    }

    void pagarQr() {
        LinearLayout t = pantalla("Pagar con código QR", "Escanee con la cámara, elija una imagen, un comercio afiliado o pegue el código.");
        ImageView imagenQr = new ImageView(a);
        imagenQr.setAdjustViewBounds(true);
        LinearLayout.LayoutParams lpQr = new LinearLayout.LayoutParams(a.dp(180), a.dp(180));
        lpQr.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        imagenQr.setLayoutParams(lpQr);
        qrPng = null;
        Button descargar = a.boton("Descargar QR", false);
        descargar.setOnClickListener(v -> descargarQr());
        EditText contenidoQr = a.campo("Token del código QR", InputType.TYPE_CLASS_TEXT);
        this.contenidoQr = contenidoQr;
        TextView comercio = a.texto("", 16, TEXTO, true);
        LinearLayout fila = new LinearLayout(a);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        Button camara = a.boton("Tomar foto", false), galeria = a.boton("Galería", false);
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, -2, 1); p1.rightMargin = a.dp(6);
        camara.setLayoutParams(p1);
        galeria.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        fila.addView(camara);
        fila.addView(galeria);
        Button vivo = a.boton("Escanear QR en vivo", false);
        vivo.setOnClickListener(v -> escanearEnVivo());
        t.addView(vivo);
        t.addView(fila);
        camara.setOnClickListener(v -> abrirCamara());
        galeria.setOnClickListener(v -> a.startActivityForResult(new android.content.Intent(android.content.Intent.ACTION_GET_CONTENT)
                .setType("image/*").addCategory(android.content.Intent.CATEGORY_OPENABLE), SELECCIONAR_IMAGEN));
        LinearLayout comercios = new LinearLayout(a);
        comercios.setOrientation(LinearLayout.VERTICAL);
        t.addView(comercios);
        t.addView(imagenQr);
        t.addView(descargar);
        t.addView(contenidoQr);
        t.addView(comercio);
        this.comercioLeido = comercio;

        a.ejecutar(controlador::listarEstablecimientos, r -> {
            @SuppressWarnings("unchecked") List<Establecimiento> lista = (List<Establecimiento>) r;
            for (Establecimiento e : lista) {
                Button b = a.boton(e.nombre(), false);
                b.setOnClickListener(v -> {
                    contenidoQr.setText(e.tokenQr());
                    comercio.setText(e.nombre() + "\nRUC " + e.ruc() + " - " + e.direccion());
                    a.ejecutar(() -> controlador.generarQrBase64(e.tokenQr()), b64 -> {
                        byte[] bytes = Base64.decode((String) b64, Base64.DEFAULT);
                        qrPng = bytes;
                        qrNombre = e.nombre();
                        qrToken = e.tokenQr();
                        Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                        imagenQr.setImageBitmap(bmp);
                    });
                });
                comercios.addView(b);
            }
        });

        Spinner cuenta = cuentas(t);
        EditText importe = a.campo("Importe a pagar", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        t.addView(importe);
        Button pagar = a.boton("Confirmar pago", true);
        t.addView(pagar);
        pagar.setOnClickListener(v -> {
            Cuenta origen = (Cuenta) cuenta.getSelectedItem();
            String contenido = contenidoQr.getText().toString().trim();
            BigDecimal monto = importe(importe);
            if (origen == null || monto == null) return;
            if (contenido.isEmpty()) { a.estado.setText("Elija un comercio o ingrese el código QR."); return; }
            new android.app.AlertDialog.Builder(a).setTitle("Confirmar pago")
                    .setMessage("¿Pagar " + monto + " desde " + origen.numero() + "?")
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Pagar", (d, w) -> a.ejecutar(() -> {
                        PagoQr pago = controlador.pagarConQr(origen.numero(), contenido, monto);
                        controlador.refrescarCuentas();
                        return pago;
                    }, r -> comprobante(((PagoQr) r).referencia(), "Pago confirmado."))).show();
        });
    }

    /** Guarda en la galería (Imágenes/EurekaBank) el PNG tal como lo generó el servidor. */
    private void descargarQr() {
        if (qrPng == null) {
            a.estado.setText("Elija un comercio para ver su código QR.");
            return;
        }
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q
                && a.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            a.requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, PERMISO_GALERIA);
            return;
        }
        byte[] png = qrPng;
        String archivo = Establecimiento.nombreArchivoQr(qrNombre, qrToken);
        a.ejecutar(() -> {
            try {
                guardarEnGaleria(png, archivo);
            } catch (java.io.IOException | RuntimeException e) {
                throw new java.io.IOException("No se pudo guardar el QR: " + e.getMessage(), e);
            }
            return archivo;
        }, r -> a.estado.setText("QR guardado en la galería."));
    }

    private void guardarEnGaleria(byte[] png, String archivo) throws java.io.IOException {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            android.content.ContentResolver cr = a.getContentResolver();
            android.content.ContentValues v = new android.content.ContentValues();
            v.put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, archivo);
            v.put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png");
            v.put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, android.os.Environment.DIRECTORY_PICTURES + "/EurekaBank");
            v.put(android.provider.MediaStore.Images.Media.IS_PENDING, 1);
            android.net.Uri uri = cr.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
            if (uri == null) throw new java.io.IOException("la galería no aceptó el archivo.");
            try (java.io.OutputStream salida = cr.openOutputStream(uri)) {
                if (salida == null) throw new java.io.IOException("no se pudo abrir el archivo.");
                salida.write(png);
            } catch (java.io.IOException e) {
                cr.delete(uri, null, null);
                throw e;
            }
            v.clear();
            v.put(android.provider.MediaStore.Images.Media.IS_PENDING, 0);
            cr.update(uri, v, null, null);
        } else {
            java.io.File dir = new java.io.File(android.os.Environment.getExternalStoragePublicDirectory(
                    android.os.Environment.DIRECTORY_PICTURES), "EurekaBank");
            if (!dir.exists() && !dir.mkdirs()) throw new java.io.IOException("no se pudo crear la carpeta de imágenes.");
            java.io.File archivoQr = new java.io.File(dir, archivo);
            try (java.io.FileOutputStream salida = new java.io.FileOutputStream(archivoQr)) {
                salida.write(png);
            }
            android.media.MediaScannerConnection.scanFile(a, new String[]{archivoQr.getAbsolutePath()}, new String[]{"image/png"}, null);
        }
    }

    /** Abre la vista previa de la cámara; el QR se detecta solo y llena el token. */
    private void escanearEnVivo() {
        if (a.checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            a.requestPermissions(new String[]{Manifest.permission.CAMERA}, PERMISO_CAMARA_VIVO);
            return;
        }
        a.startActivityForResult(new ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt("Apunte la cámara al código QR del comercio").setBeepEnabled(false)
                .setOrientationLocked(true).createScanIntent(a), ESCANEAR_VIVO);
    }

    private void abrirCamara() {
        // Con CAMERA declarado en el manifiesto, ACTION_IMAGE_CAPTURE exige el permiso concedido.
        if (a.checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            a.requestPermissions(new String[]{Manifest.permission.CAMERA}, PERMISO_CAMARA);
            return;
        }
        try {
            java.io.File dir = new java.io.File(a.getCacheDir(), "images");
            if (!dir.exists() && !dir.mkdirs()) throw new java.io.IOException("No se pudo preparar la carpeta de fotos.");
            java.io.File foto = java.io.File.createTempFile("qr_", ".jpg", dir);
            fotoUri = androidx.core.content.FileProvider.getUriForFile(a, a.getPackageName() + ".fileprovider", foto);
            android.content.Intent i = new android.content.Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
            i.putExtra(android.provider.MediaStore.EXTRA_OUTPUT, fotoUri);
            i.addFlags(android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION | android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivityForResult(i, TOMAR_FOTO);
        } catch (Exception e) {
            a.estado.setText("No se pudo abrir la cámara: " + e.getMessage());
        }
    }

    void alSeleccionarImagen(int solicitud, int resultado, android.content.Intent datos) {
        if (resultado != Activity.RESULT_OK) return;
        if (solicitud == ESCANEAR_VIVO) {
            String leido = ScanIntentResult.parseActivityResult(resultado, datos).getContents();
            if (leido == null || contenidoQr == null) return;
            contenidoQr.setText(PagoQr.tokenDeQr(leido));
            comercioLeido.setText("");
            a.estado.setText("Código QR leído. Elija la cuenta y el importe, y confirme.");
            return;
        }
        android.net.Uri imagen = solicitud == TOMAR_FOTO ? fotoUri
                : solicitud == SELECCIONAR_IMAGEN && datos != null ? datos.getData() : null;
        if (imagen == null || contenidoQr == null) return;
        a.estado.setText("Enviando la imagen al banco para leer el QR…");
        a.ejecutar(() -> controlador.leerQr(imagenBase64(imagen)), r -> {
            org.json.JSONObject leido = (org.json.JSONObject) r, e = leido.optJSONObject("establecimiento");
            contenidoQr.setText(leido.optString("tokenQr"));
            if (e != null) comercioLeido.setText(e.optString("nombre") + "\nRUC " + e.optString("ruc") + " - " + e.optString("direccion"));
            a.estado.setText("QR leído por el servidor. Elija la cuenta y el importe, y confirme.");
        });
    }

    /** Reduce la foto y la codifica en Base64 (JPEG) para que el servidor decodifique el QR (POST /qr/leer). */
    private String imagenBase64(android.net.Uri imagen) throws java.io.IOException {
        BitmapFactory.Options limites = new BitmapFactory.Options();
        limites.inJustDecodeBounds = true;
        try (java.io.InputStream entrada = a.getContentResolver().openInputStream(imagen)) {
            BitmapFactory.decodeStream(entrada, null, limites);
        }
        BitmapFactory.Options opciones = new BitmapFactory.Options();
        // Se reduce la foto (hasta ~1600 px) para no agotar memoria; el QR sigue siendo legible.
        while (Math.max(limites.outWidth, limites.outHeight) / (opciones.inSampleSize == 0 ? 1 : opciones.inSampleSize) > 1600) {
            opciones.inSampleSize = opciones.inSampleSize == 0 ? 2 : opciones.inSampleSize * 2;
        }
        Bitmap bmp;
        try (java.io.InputStream entrada = a.getContentResolver().openInputStream(imagen)) {
            bmp = BitmapFactory.decodeStream(entrada, null, opciones);
        }
        if (bmp == null) throw new java.io.IOException("No se pudo abrir la imagen.");
        try {
            java.io.ByteArrayOutputStream salida = new java.io.ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, salida);
            return Base64.encodeToString(salida.toByteArray(), Base64.NO_WRAP);
        } finally {
            bmp.recycle();
        }
    }

    /** Comprobante de un pago (GET /qr/pagos/{referencia}). */
    void comprobante(String referencia, String aviso) {
        LinearLayout t = pantalla("Comprobante de pago QR", "EurekaBank · comprobante emitido por el servidor.");
        a.ejecutar(() -> controlador.comprobante(referencia), r -> {
            org.json.JSONObject c = (org.json.JSONObject) r;
            t.addView(a.texto(c.optString("importe") + " " + c.optString("moneda"), 26, TURQUESA, true));
            t.addView(ficha("Referencia", c.optString("referencia")));
            t.addView(ficha("Fecha", c.optString("fecha").replace('T', ' ')));
            t.addView(ficha("Establecimiento", c.optString("establecimiento")));
            t.addView(ficha("RUC", c.optString("ruc")));
            t.addView(ficha("Cuenta de origen", c.optString("cuentaOrigen")));
            t.addView(ficha("Estado", c.optString("estado")));
            Button historial = a.boton("Ver historial de pagos", false);
            historial.setOnClickListener(v -> historial());
            t.addView(historial);
            if (aviso != null) a.estado.setText(aviso);
        });
    }

    void perfil() {
        LinearLayout t = pantalla("Mi perfil", "Datos del titular obtenidos desde la API.");
        a.ejecutar(controlador::perfil, r -> {
            org.json.JSONObject p = (org.json.JSONObject) r;
            t.addView(ficha("Usuario", controlador.usuarioActual()));
            t.addView(ficha("Identificación", p.optString("identificacion")));
            t.addView(ficha("Nombre", p.optString("nombre")));
            t.addView(ficha("Correo", p.optString("correo")));
            t.addView(ficha("Teléfono", p.optString("telefono")));
            t.addView(ficha("Ciudad", p.optString("ciudad")));
            t.addView(ficha("Dirección", p.optString("direccion")));
            t.addView(ficha("Rol", p.optString("rol")));
            t.addView(ficha("Cuentas activas", String.valueOf(controlador.cuentas().size())));
        });
    }

    private android.view.View ficha(String etiqueta, String valor) {
        LinearLayout f = new LinearLayout(a);
        f.setOrientation(LinearLayout.VERTICAL);
        f.setPadding(a.dp(12), a.dp(10), a.dp(12), a.dp(10));
        f.setBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = a.dp(8);
        f.setLayoutParams(lp);
        f.addView(a.texto(etiqueta, 12, MUTED, false));
        f.addView(a.texto(valor == null || valor.isBlank() ? "-" : valor, 15, TEXTO, true));
        return f;
    }

    void emitirQr() { emitirQr(null); }

    /** @param recienEmitido código emitido en el paso anterior: se muestra su imagen al recargar. */
    private void emitirQr(org.json.JSONObject recienEmitido) {
        LinearLayout t = pantalla("Comercios y QR (ADMIN)", "Registre comercios y emita QR nuevos; el código anterior del comercio queda inactivo.");
        ImageView imagenQr = new ImageView(a);
        imagenQr.setAdjustViewBounds(true);
        imagenQr.setLayoutParams(new LinearLayout.LayoutParams(-1, a.dp(240)));
        imagenQr.setVisibility(android.view.View.GONE);
        t.addView(imagenQr);
        t.addView(a.texto("Registrar comercio", 14, TURQUESA, true));
        String[] campos = {"nombre", "ruc", "direccion", "telefono", "correo", "cuentaReceptora"};
        String[] rotulos = {"Nombre comercial", "RUC (13 dígitos)", "Dirección", "Teléfono (opcional)", "Correo (opcional)",
                "Cuenta receptora (8 dígitos, ACTIVA)"};
        int[] tipos = {InputType.TYPE_CLASS_TEXT, InputType.TYPE_CLASS_NUMBER, InputType.TYPE_CLASS_TEXT, InputType.TYPE_CLASS_PHONE,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, InputType.TYPE_CLASS_NUMBER};
        EditText[] entradas = new EditText[campos.length];
        for (int i = 0; i < campos.length; i++) t.addView(entradas[i] = a.campo(rotulos[i], tipos[i]));
        Button registrar = a.boton("Registrar comercio y emitir QR", true);
        registrar.setOnClickListener(v -> {
            org.json.JSONObject datos = new org.json.JSONObject();
            try { for (int i = 0; i < campos.length; i++) datos.put(campos[i], entradas[i].getText().toString().trim()); }
            catch (org.json.JSONException e) { a.estado.setText("Datos inválidos."); return; }
            if (!datos.optString("ruc").matches("\\d{13}")) { a.estado.setText("El RUC debe tener 13 dígitos."); return; }
            a.ejecutar(() -> controlador.registrarEstablecimiento(datos), r -> {
                org.json.JSONObject creado = (org.json.JSONObject) r;
                emitirQr(creado);
            });
        });
        t.addView(registrar);
        LinearLayout lista = new LinearLayout(a);
        lista.setOrientation(LinearLayout.VERTICAL);
        t.addView(lista);
        java.util.function.Consumer<String> mostrar = token -> a.ejecutar(() -> controlador.generarQrBase64(token), b64 -> {
            byte[] bytes = Base64.decode((String) b64, Base64.DEFAULT);
            imagenQr.setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
            imagenQr.setVisibility(android.view.View.VISIBLE);
        });
        a.ejecutar(() -> new Object[]{controlador.listarEstablecimientos(), controlador.listarCodigosQr()}, r -> {
            Object[] datos = (Object[]) r;
            @SuppressWarnings("unchecked") List<Establecimiento> comercios = (List<Establecimiento>) datos[0];
            org.json.JSONArray codigos = (org.json.JSONArray) datos[1];
            lista.addView(a.texto("Comercios activos", 14, TURQUESA, true));
            for (Establecimiento c : comercios) {
                lista.addView(a.texto(c.nombre() + " (RUC " + c.ruc() + ") - " + c.direccion(), 13, MUTED, false));
                Button b = a.boton("Emitir QR: " + c.nombre(), false);
                b.setOnClickListener(v -> new android.app.AlertDialog.Builder(a).setTitle("Emitir código QR")
                        .setMessage("El código actual de " + c.nombre() + " quedará inactivo. ¿Continuar?")
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Emitir", (d, w) -> a.ejecutar(() -> controlador.emitirCodigoQr(c.idEstablecimiento()),
                                qr -> emitirQr((org.json.JSONObject) qr))).show());
                lista.addView(b);
            }
            if (recienEmitido != null) {
                a.ejecutar(() -> controlador.generarQrBase64(recienEmitido.optString("tokenQr")), b64 -> {
                    byte[] bytes = Base64.decode((String) b64, Base64.DEFAULT);
                    imagenQr.setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
                    imagenQr.setVisibility(android.view.View.VISIBLE);
                    a.estado.setText(recienEmitido.has("idQr") ? "QR emitido. idQr=" + recienEmitido.optLong("idQr") + "; el anterior quedó inactivo."
                            : "Comercio «" + recienEmitido.optString("nombre") + "» registrado con su primer QR ACTIVO.");
                });
            }
            lista.addView(a.texto("Códigos QR emitidos", 14, TURQUESA, true));
            for (int i = 0; i < codigos.length(); i++) {
                org.json.JSONObject q = codigos.optJSONObject(i);
                if (q == null) continue;
                LinearLayout row = new LinearLayout(a);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setPadding(a.dp(10), a.dp(8), a.dp(10), a.dp(8));
                row.setBackgroundColor(Color.WHITE);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.topMargin = a.dp(6);
                row.setLayoutParams(lp);
                row.addView(a.texto("idQr " + q.optLong("idQr") + " - " + q.optString("establecimiento") + " (" + q.optString("estado") + ")", 14, TEXTO, true));
                row.addView(a.texto("Token: " + q.optString("tokenQr"), 11, MUTED, false));
                Button ver = a.boton("Ver imagen QR", false);
                String token = q.optString("tokenQr");
                ver.setOnClickListener(v -> mostrar.accept(token));
                row.addView(ver);
                lista.addView(row);
            }
        });
    }

    void historial() {
        LinearLayout t = pantalla("Historial de pagos QR", "Toque un pago para ver su comprobante o anularlo.");
        LinearLayout lista = new LinearLayout(a);
        lista.setOrientation(LinearLayout.VERTICAL);
        t.addView(lista);
        a.ejecutar(controlador::listarPagosQr, r -> mostrarListaPagos(lista, castPagos(r)));
    }

    @SuppressWarnings("unchecked")
    private static List<PagoQr> castPagos(Object r) { return (List<PagoQr>) r; }

    private void mostrarListaPagos(LinearLayout lista, List<PagoQr> pagos) {
        lista.removeAllViews();
        String aviso = avisoHistorial;
        avisoHistorial = null;
        if (pagos.isEmpty()) lista.addView(a.texto("No hay pagos QR registrados.", 14, MUTED, false));
        for (PagoQr p : pagos) {
            boolean anulable = "PAGADO".equals(p.estado());
            String fecha = String.valueOf(p.fecha()).replace('T', ' ');
            TextView fila = a.texto(fecha.substring(0, Math.min(16, fecha.length())) + "  " + p.establecimiento()
                    + "\n" + p.importe() + " " + p.moneda() + "  " + p.estado() + "  cta " + p.cuentaOrigen(), 14,
                    anulable ? TEXTO : MUTED, false);
            fila.setPadding(a.dp(12), a.dp(10), a.dp(12), a.dp(10));
            fila.setBackgroundColor(Color.WHITE);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = a.dp(8);
            fila.setLayoutParams(lp);
            if (!anulable) fila.setOnClickListener(v -> comprobante(p.referencia(), null));
            else fila.setOnClickListener(v -> new android.app.AlertDialog.Builder(a)
                    .setTitle("Pago " + p.referencia()).setMessage("¿Qué desea hacer con este pago?")
                    .setNeutralButton("Comprobante", (d, w) -> comprobante(p.referencia(), null))
                    .setNegativeButton("Cerrar", null)
                    .setPositiveButton("Anular", (d, w) -> a.ejecutar(() -> {
                        boolean ok = controlador.anularPagoQr(p.referencia());
                        avisoHistorial = ok ? "Pago anulado." : "No se pudo anular el pago.";
                        controlador.refrescarCuentas();
                        return controlador.listarPagosQr();
                    }, r2 -> mostrarListaPagos(lista, castPagos(r2)))).show());
            lista.addView(fila);
        }
        if (aviso != null) a.estado.setText(aviso);
    }

    void agencias() {
        LinearLayout t = pantalla("Agencias cercanas", "Mapa con agencias, su ubicación (GPS o manual) y rutas alternativas por OSRM.");
        EditText ubicacion = a.campo("lat, lon (manual)", InputType.TYPE_CLASS_TEXT);
        ubicacion.setText(LAT_ESPE + ", " + LON_ESPE);
        t.addView(ubicacion);
        LinearLayout filaBtns = new LinearLayout(a);
        filaBtns.setOrientation(LinearLayout.HORIZONTAL);
        Button gps = a.boton("Mi ubicación (GPS)", false), recargar = a.boton("Cargar mapa", true);
        LinearLayout.LayoutParams g1 = new LinearLayout.LayoutParams(0, -2, 1); g1.rightMargin = a.dp(6);
        LinearLayout.LayoutParams g2 = new LinearLayout.LayoutParams(0, -2, 1);
        gps.setLayoutParams(g1); recargar.setLayoutParams(g2);
        filaBtns.addView(gps); filaBtns.addView(recargar); t.addView(filaBtns);

        WebView web = new WebView(a);
        web.setLayoutParams(new LinearLayout.LayoutParams(-1, a.dp(420)));
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setGeolocationEnabled(true);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                callback.invoke(origin, true, false);
            }
        });
        t.addView(web);
        t.addView(a.texto("Seleccione una agencia en el mapa para ver rutas alternativas (distancia/tiempo) y la recomendada.", 13, MUTED, false));

        Runnable cargar = () -> {
            double[] yo = coordenadas(ubicacion);
            a.ejecutar(controlador::listarAgencias, r -> {
                @SuppressWarnings("unchecked") List<Agencia> datos = (List<Agencia>) r;
                web.loadDataWithBaseURL("https://localhost/", htmlAgencias(datos, yo[0], yo[1]), "text/html", "utf-8", null);
                a.estado.setText("Mapa cargado. Toque una agencia para calcular rutas.");
            });
        };
        gps.setOnClickListener(v -> {
            alPermisoUbicacion = () -> {
                double[] pos = posicionActual();
                ubicacion.setText(pos[0] + ", " + pos[1]);
                a.estado.setText("Ubicación obtenida.");
                cargar.run();
            };
            pedirUbicacion();
        });
        recargar.setOnClickListener(v -> cargar.run());
        cargar.run();
    }

    private void pedirUbicacion() {
        if (a.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || a.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            alPermisoUbicacion.run();
            return;
        }
        a.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, PERMISO_UBICACION);
    }

    void alResultadoPermiso(int requestCode, int[] grantResults) {
        if (requestCode == PERMISO_GALERIA) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) descargarQr();
            else a.estado.setText("Se necesita el permiso de almacenamiento para guardar el código QR.");
            return;
        }
        if (requestCode == PERMISO_CAMARA || requestCode == PERMISO_CAMARA_VIVO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (requestCode == PERMISO_CAMARA) abrirCamara(); else escanearEnVivo();
            } else a.estado.setText("Se necesita el permiso de cámara para escanear el código QR.");
            return;
        }
        if (requestCode != PERMISO_UBICACION) return;
        boolean ok = false;
        for (int g : grantResults) if (g == PackageManager.PERMISSION_GRANTED) ok = true;
        if (ok) alPermisoUbicacion.run();
        else a.estado.setText("Sin permiso de ubicación: use la posición manual o la ESPE.");
    }

    private double[] posicionActual() {
        try {
            LocationManager lm = (LocationManager) a.getSystemService(Activity.LOCATION_SERVICE);
            if (lm == null) return new double[]{LAT_ESPE, LON_ESPE};
            Location mejor = null;
            for (String prov : lm.getProviders(true)) {
                try {
                    Location l = lm.getLastKnownLocation(prov);
                    if (l != null && (mejor == null || l.getAccuracy() < mejor.getAccuracy())) mejor = l;
                } catch (SecurityException ignorada) { }
            }
            if (mejor != null) return new double[]{mejor.getLatitude(), mejor.getLongitude()};
        } catch (Exception ignorada) { }
        return new double[]{LAT_ESPE, LON_ESPE};
    }

    private String htmlAgencias(List<Agencia> datos, double lat, double lon) {
        StringBuilder arr = new StringBuilder("[");
        for (Agencia ag : datos) {
            if (ag.latitud() == null || ag.longitud() == null) continue;
            if (arr.length() > 1) arr.append(',');
            arr.append("{nombre:").append(js(ag.nombre()))
               .append(",direccion:").append(js(ag.direccion())).append(",ciudad:").append(js(ag.ciudad()))
               .append(",provincia:").append(js(ag.provincia())).append(",telefono:").append(js(ag.telefono()))
               .append(",horario:").append(js(ag.horario())).append(",servicios:").append(js(ag.servicios()))
               .append(",lat:").append(ag.latitud().toPlainString()).append(",lng:").append(ag.longitud().toPlainString()).append("}");
        }
        arr.append(']');
        return "<!doctype html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'/>"
            + "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>"
            + "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>"
            + "<style>body{margin:0;font-family:sans-serif;background:#f7f5fb}#map{height:260px}.panel{padding:10px}"
            + ".card{background:#fff;border-radius:10px;padding:10px;margin:8px 0;border:1px solid #e7e0ef}"
            + "button{background:#5c35b2;color:#fff;border:0;border-radius:8px;padding:8px 10px;margin:4px 4px 0 0}"
            + ".muted{color:#655d74;font-size:12px}.best{background:#f0e9ff;border:1px solid #5c35b2}</style></head><body>"
            + "<div id='map'></div><div class='panel'><div id='info' class='muted'>Toque un marcador de agencia.</div><div id='rutas'></div></div>"
            + "<script>const agencias=" + arr + ";const yo={lat:" + lat + ",lng:" + lon + "};"
            + "const map=L.map('map');L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',{attribution:'© OpenStreetMap'}).addTo(map);"
            + "L.circleMarker(yo,{radius:8,color:'#5c35b2',fillColor:'#5c35b2',fillOpacity:0.9}).addTo(map).bindPopup('Usted está aquí');"
            + "let lineas=[];function limpiar(){lineas.forEach(l=>map.removeLayer(l));lineas=[];}"
            + "function esc(s){return String(s||'').replace(/[&<>\"']/g,c=>'&#'+c.charCodeAt(0)+';');}"
            + "agencias.forEach(a=>{const m=L.marker([a.lat,a.lng]).addTo(map);m.on('click',()=>sel(a));});"
            + "map.fitBounds(L.latLngBounds([yo,...agencias.map(a=>[a.lat,a.lng])]),{padding:[20,20]});"
            + "async function sel(a){document.getElementById('info').innerHTML='<div class=card><b>'+esc(a.nombre)+'</b><br>'+esc(a.direccion)+', '+esc(a.ciudad)+' ('+esc(a.provincia)+')'"
            + "+(a.telefono?'<br>Tel: '+esc(a.telefono):'')+(a.horario?'<br>Horario: '+esc(a.horario):'')+(a.servicios?'<br>Servicios: '+esc(a.servicios):'')"
            + "+'<br><span class=muted>Calculando rutas...</span></div>';limpiar();"
            + "try{const r=await fetch(`https://router.project-osrm.org/route/v1/driving/${yo.lng},${yo.lat};${a.lng},${a.lat}?overview=full&geometries=geojson&alternatives=true`);"
            + "const d=await r.json(); if(d.code!=='Ok') throw 0;"
            + "const rutas=d.routes.map((rt,i)=>({i,km:rt.distance/1000,min:rt.duration/60,geo:rt.geometry}));"
            + "let mejor=0; rutas.forEach((r,i)=>{if(r.km<rutas[mejor].km || (r.km===rutas[mejor].km && r.min<rutas[mejor].min)) mejor=i;});"
            + "rutas.forEach((r,i)=>{const l=L.geoJSON(r.geo,{style:{color:i===mejor?'#5c35b2':'#8aa',weight:i===mejor?6:4,dashArray:i===mejor?null:'6 6'}}).addTo(map); lineas.push(l);});"
            + "map.fitBounds(L.geoJSON(rutas[0].geo).getBounds(),{padding:[20,20]});"
            + "document.getElementById('rutas').innerHTML='<div class=card><b>Rutas alternativas</b>' + rutas.map((r,i)=>`<div class=\"card ${i===mejor?'best':''}\">Ruta ${i+1}: ${r.km.toFixed(2)} km, ${r.min.toFixed(0)} min ${i===mejor?'<b>(recomendada: menor distancia/tiempo)</b>':''}</div>`).join('')+'</div>';"
            + "}catch(e){document.getElementById('rutas').innerHTML='<div class=card>Ruta en mapa no disponible (OSRM). Destino: '+a.lat+', '+a.lng+'</div>';}}"
            + "</script></body></html>";
    }

    /** Literal JS seguro: se escapan comillas y "<" para que ningún dato cierre la etiqueta script. */
    private static String js(String s) {
        if (s == null) return "\"\"";
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("<", "\\u003c").replace("\n", " ").replace("\r", " ") + "\"";
    }

    private LinearLayout pantalla(String titulo, String ayuda) {
        enPantalla = true;
        a.iniciarContenido();
        LinearLayout t = a.tarjeta();
        a.raiz.addView(t);
        Button atras = a.boton("< Mis cuentas", false);
        atras.setOnClickListener(v -> { enPantalla = false; volver.run(); });
        t.addView(atras);
        t.addView(a.texto("SERVICIOS MASHUP", 12, TURQUESA, true));
        t.addView(a.texto(titulo, 24, TEXTO, true));
        t.addView(a.texto(ayuda, 14, MUTED, false));
        a.estado = a.texto("", 14, MUTED, false);
        t.addView(a.estado);
        return t;
    }

    private Spinner monedas(LinearLayout destino, int seleccion) {
        Spinner s = new Spinner(a);
        s.setAdapter(new ArrayAdapter<>(a, android.R.layout.simple_spinner_dropdown_item, MONEDAS));
        s.setSelection(seleccion);
        destino.addView(s);
        return s;
    }

    private Spinner cuentas(LinearLayout destino) {
        Spinner s = new Spinner(a);
        s.setAdapter(new ArrayAdapter<>(a, android.R.layout.simple_spinner_dropdown_item, controlador.cuentas()));
        s.setContentDescription("Cuenta");
        destino.addView(s);
        return s;
    }

    private BigDecimal importe(EditText campo) {
        try {
            BigDecimal v = new BigDecimal(campo.getText().toString().trim().replace(',', '.'));
            if (v.signum() > 0 && v.scale() <= 2) return v;
        } catch (NumberFormatException ignorada) {
            // Se informa abajo.
        }
        a.estado.setText("Ingrese un importe positivo con hasta 2 decimales.");
        return null;
    }

    private static double[] coordenadas(EditText campo) {
        String[] p = campo.getText().toString().split(",");
        try {
            double lat = Double.parseDouble(p[0].trim()), lon = Double.parseDouble(p[1].trim());
            if (Math.abs(lat) <= 90 && Math.abs(lon) <= 180) return new double[]{lat, lon};
        } catch (RuntimeException ignorada) {
            // Valor inválido: se vuelve a la ESPE.
        }
        campo.setText(LAT_ESPE + ", " + LON_ESPE);
        return new double[]{LAT_ESPE, LON_ESPE};
    }
}
