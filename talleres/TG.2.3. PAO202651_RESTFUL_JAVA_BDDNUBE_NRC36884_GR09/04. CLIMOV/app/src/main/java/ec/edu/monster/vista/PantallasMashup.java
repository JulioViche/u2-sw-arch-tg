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
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

/** Pantallas del Mashup en el móvil: conversión, pagos QR, historial y agencias con mapa. */
final class PantallasMashup {
    private static final int SELECCIONAR_IMAGEN = 41;
    private static final int PERMISO_UBICACION = 43;
    private static final int PERMISO_CAMARA_VIVO = 45, ESCANEAR_VIVO = 46, PERMISO_GALERIA = 47;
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
    private EditText importeQr;
    private byte[] qrPng;
    private ImageView imagenQr;
    private int revisionQr;
    private String qrNombre, qrToken;

    PantallasMashup(ActividadPrincipal actividad, ControladorCliente controlador, Runnable volver) {
        this.a = actividad;
        this.controlador = controlador;
        this.volver = volver;
    }

    boolean enPantalla() { return enPantalla; }
    void regresar() {
        enPantalla = false;
        volver.run();
    }

    void conversion() {
        LinearLayout t = pantalla("Conversión Monetaria", "Tasa de referencia de Frankfurter; no mueve dinero.");
        Spinner origen = monedas(t, 0), destino = monedas(t, 1);
        EditText importe = a.campo("Importe", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        importe.setText("100.00");
        t.addView(importe);
        TextView resultado = a.texto("", 20, TEXTO, true);
        Button consultar = a.boton("Convertir divisa", true);
        consultar.setOnClickListener(v -> {
            BigDecimal monto = importe(importe);
            if (monto == null) return;
            String o = (String) origen.getSelectedItem(), d = (String) destino.getSelectedItem();
            if (o.equals(d)) { a.error("Elija dos monedas distintas."); return; }
            a.ejecutar(() -> controlador.convertirMoneda(o, d, monto), r -> {
                TasaCambio tc = (TasaCambio) r;
                resultado.setText(tc.montoOriginal() + " " + tc.origen() + " = " + tc.montoConvertido() + " " + tc.destino());
                a.exito("Tasa: 1 " + tc.origen() + " = " + tc.tasa() + " " + tc.destino() + " (referencia " + tc.fecha() + ")");
            });
        });
        t.addView(consultar);
        t.addView(resultado);
    }

    void pagarQr() {
        LinearLayout t = pantalla("Pagos con QR", "Escanee con la cámara, elija una imagen, un comercio afiliado o pegue el código.");
        imagenQr = new ImageView(a);
        revisionQr++;
        imagenQr.setAdjustViewBounds(true);
        LinearLayout.LayoutParams lpQr = new LinearLayout.LayoutParams(a.dp(180), a.dp(180));
        lpQr.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        imagenQr.setLayoutParams(lpQr);
        qrPng = null;
        Button descargar = a.boton("Descargar QR", false);
        descargar.setOnClickListener(v -> descargarQr());
        EditText contenidoQr = a.campo("Token QR del comercio", InputType.TYPE_CLASS_TEXT);
        this.contenidoQr = contenidoQr;
        TextView comercio = a.texto("", 16, TEXTO, true);
        Button galeria = a.boton("Elegir imagen", false);
        Button vivo = a.boton("Escanear QR en vivo", false);
        vivo.setOnClickListener(v -> escanearEnVivo());
        t.addView(vivo);
        t.addView(galeria);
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
                    importeQr.setEnabled(true);
                    comercio.setText(e.nombre() + "\nRUC " + e.ruc() + " - " + e.direccion());
                    actualizarVistaQr(e.tokenQr(), e.nombre(), null);
                });
                comercios.addView(b);
            }
        });

        Spinner cuenta = cuentas(t);
        EditText importe = a.campo("Importe a pagar", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        t.addView(importe);
        this.importeQr = importe;
        Button pagar = a.boton("Confirmar pago QR", true);
        t.addView(pagar);
        Button verHistorial = a.boton("Ver historial de pagos", false);
        verHistorial.setOnClickListener(v -> historial());
        t.addView(verHistorial);
        pagar.setOnClickListener(v -> {
            Cuenta origen = (Cuenta) cuenta.getSelectedItem();
            String contenido = contenidoQr.getText().toString().trim();
            if (origen == null) { a.error("Seleccione la cuenta con la que va a pagar."); return; }
            if (contenido.isEmpty()) { a.error("Escanee o elija el código QR del comercio antes de pagar."); return; }
            BigDecimal monto = importe(importe);
            if (monto == null) return;
            new android.app.AlertDialog.Builder(a).setTitle("Confirmar pago")
                    .setMessage("¿Pagar " + monto + " al comercio con la cuenta " + origen.numero() + "?")
                    .setNegativeButton("Cancelar", (d, w) -> a.info("Pago cancelado. No se movió dinero."))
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
            a.error("Elija un comercio para ver su código QR.");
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
        }, r -> a.exito("QR guardado en la galería."));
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

    void alSeleccionarImagen(int solicitud, int resultado, android.content.Intent datos) {
        if (resultado != Activity.RESULT_OK) return;
        if (solicitud == ESCANEAR_VIVO) {
            String leido = ScanIntentResult.parseActivityResult(resultado, datos).getContents();
            if (leido == null || contenidoQr == null) return;
            String codigo = PagoQr.tokenDeQr(leido);
            actualizarVistaQr(codigo, null, null);
            usarCodigo(codigo, "");
            return;
        }
        android.net.Uri imagen = solicitud == SELECCIONAR_IMAGEN && datos != null ? datos.getData() : null;
        if (imagen == null || contenidoQr == null) return;
        a.info("Enviando la imagen al banco para leer el QR…");
        int revision = ++revisionQr;
        a.ejecutar(() -> {
            byte[] foto = leerImagen(imagen);
            var leido = controlador.leerQr(Base64.encodeToString(foto, Base64.NO_WRAP));
            return new LecturaImagen(leido, foto);
        }, r -> {
            if (revision != revisionQr) return;
            LecturaImagen lectura = (LecturaImagen) r;
            var establecimiento = lectura.datos().optJSONObject("establecimiento");
            String codigo = PagoQr.tokenDeQr(lectura.datos().optString("tokenQr"));
            actualizarVistaQr(codigo, establecimiento == null ? null : establecimiento.optString("nombre"), lectura.foto());
            usarCodigo(codigo, establecimiento == null ? "" : establecimiento.optString("nombre") + "\nRUC "
                    + establecimiento.optString("ruc") + " - " + establecimiento.optString("direccion"));
        });
    }

    private record LecturaImagen(org.json.JSONObject datos, byte[] foto) {}

    private void actualizarVistaQr(String codigo, String nombre, byte[] foto) {
        if (codigo.isBlank()) return;
        int revision = ++revisionQr;
        qrPng = null;
        imagenQr.setImageBitmap(foto == null ? null : BitmapFactory.decodeByteArray(foto, 0, foto.length));
        a.ejecutar(() -> controlador.generarQrBase64(codigo), b64 -> {
            if (revision != revisionQr) return;
            byte[] bytes = Base64.decode((String) b64, Base64.DEFAULT);
            qrPng = bytes;
            qrNombre = nombre;
            qrToken = codigo;
            if (foto == null) imagenQr.setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
        });
    }

    /** QR estático: el cliente escribe el importe. Cobro dinámico (64 hex): el importe lo fija el servidor y se bloquea. */
    private void usarCodigo(String codigo, String datosComercio) {
        contenidoQr.setText(codigo);
        comercioLeido.setText(datosComercio);
        importeQr.setEnabled(true);
        if (!codigo.matches("[0-9A-Fa-f]{64}")) {
            a.exito("Código QR leído. Elija la cuenta y el importe, y confirme.");
            return;
        }
        a.ejecutar(() -> controlador.resolverSolicitudPago(codigo), r -> {
            if (!codigo.equals(contenidoQr.getText().toString())) return;
            org.json.JSONObject s = (org.json.JSONObject) r;
            String importe = new BigDecimal(s.optString("importe", "0")).setScale(2, java.math.RoundingMode.UNNECESSARY).toPlainString();
            importeQr.setText(importe);
            importeQr.setEnabled(false);
            comercioLeido.setText(s.optString("establecimiento") + "\nRUC " + s.optString("ruc")
                    + "\nCobra " + s.optString("moneda") + " " + importe);
            if (s.optBoolean("pagada")) a.error("Este cobro ya fue pagado.");
            else if (s.optBoolean("vigente")) a.info("Cobro vigente hasta " + s.optString("expira").replace('T', ' ') + ". Confirme el pago.");
            else a.error("Este cobro venció; pida al comercio un código nuevo.");
        });
    }

    /** Reduce la foto para el lector del servidor y la vista previa del móvil. */
    private byte[] leerImagen(android.net.Uri imagen) throws java.io.IOException {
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
            return salida.toByteArray();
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
            if (aviso != null) a.exito(aviso);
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
            catch (org.json.JSONException e) { a.error("Revise los datos del comercio."); return; }
            if (!datos.optString("ruc").matches("\\d{13}")) { a.error("El RUC debe tener exactamente 13 dígitos."); return; }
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
                    a.exito(recienEmitido.has("idQr") ? "QR emitido. idQr=" + recienEmitido.optLong("idQr") + "; el anterior quedó inactivo."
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
                        avisoHistorial = ok ? "Pago anulado." : "\u26A0 No se pudo anular el pago.";
                        controlador.refrescarCuentas();
                        return controlador.listarPagosQr();
                    }, r2 -> mostrarListaPagos(lista, castPagos(r2)))).show());
            lista.addView(fila);
        }
        if (aviso != null && aviso.startsWith("\u26A0")) a.error(aviso.substring(2));
        else if (aviso != null) a.exito(aviso);
    }

    void agencias() {
        LinearLayout t = pantalla("Agencias y Rutas", "Mapa con agencias, su ubicación (GPS o manual) y rutas alternativas por OSRM.");
        WebView web = new WebView(a);
        web.setLayoutParams(new LinearLayout.LayoutParams(-1, a.dp(640)));
        final int[] zonaMapa = {0, 0}; // franja vertical del mapa en la página (px CSS = dp)
        web.addJavascriptInterface(new Object() {
            @android.webkit.JavascriptInterface
            public void alto(final int px) {
                // La página informa su altura: el WebView crece con su contenido y el scroll lo hace la pantalla.
                web.post(() -> {
                    android.view.ViewGroup.LayoutParams lp = web.getLayoutParams();
                    lp.height = a.dp(px);
                    web.setLayoutParams(lp);
                });
            }

            @android.webkit.JavascriptInterface
            public void mapa(final int arriba, final int abajo) {
                web.post(() -> { zonaMapa[0] = arriba; zonaMapa[1] = abajo; });
            }
        }, "AndroidAltura");
        // Un gesto que empieza sobre el mapa es del mapa (arrastre en cualquier dirección y zoom): la pantalla no lo intercepta.
        web.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
                float y = (e.getY() + v.getScrollY()) / v.getResources().getDisplayMetrics().density;
                if (y >= zonaMapa[0] && y <= zonaMapa[1]) v.getParent().requestDisallowInterceptTouchEvent(true);
            }
            return false;
        });
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setGeolocationEnabled(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, android.webkit.WebResourceRequest r) {
                // El enlace de navegación abre la app de mapas del teléfono en lugar de cargarse dentro del mapa.
                if (!"www.google.com".equals(r.getUrl().getHost())) return false;
                try {
                    v.getContext().startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, r.getUrl()));
                } catch (android.content.ActivityNotFoundException ignorada) {
                    // Sin navegador ni app de mapas: el enlace no hace nada.
                }
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                callback.invoke(origin, true, false);
            }
        });
        t.addView(web);
        t.addView(a.texto("Elija su punto de partida (GPS, mapa o coordenadas) y una agencia; la app calcula las rutas igual que la web.", 13, MUTED, false));

        pedirUbicacion(); // el WebView entrega el GPS a la página solo con el permiso de la app
        a.ejecutar(controlador::listarAgencias, r -> {
            @SuppressWarnings("unchecked") List<Agencia> datos = (List<Agencia>) r;
            try {
                web.loadDataWithBaseURL("https://localhost/", MapaAgenciasHtml.generar(a, datos), "text/html", "utf-8", null);
                a.info("Mapa cargado. Elija su punto de partida y una agencia.");
            } catch (IOException ex) {
                a.error("No se pudo cargar el mapa. Vuelva a abrir Agencias y Rutas.");
            }
        });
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
            else a.error("Se necesita el permiso de almacenamiento para guardar el código QR. Actívelo en los ajustes del teléfono.");
            return;
        }
        if (requestCode == PERMISO_CAMARA_VIVO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                escanearEnVivo();
            } else a.error("Se necesita el permiso de cámara para escanear el código QR. Actívelo en los ajustes del teléfono.");
            return;
        }
        if (requestCode != PERMISO_UBICACION) return;
        boolean ok = false;
        for (int g : grantResults) if (g == PackageManager.PERMISSION_GRANTED) ok = true;
        if (ok) alPermisoUbicacion.run();
        else a.info("Sin permiso de ubicación: marque su punto de partida en el mapa o ingrese coordenadas.");
    }

    /** Literal JS seguro: se escapan comillas y "<" para que ningún dato cierre la etiqueta script. */
    private LinearLayout pantalla(String titulo, String ayuda) {
        enPantalla = true;
        a.iniciarContenido();
        a.encabezado(titulo, ayuda);
        Button atras = a.boton(a.tieneCuentaActiva() ? "‹ Volver a operaciones" : "‹ Mis cuentas", false);
        atras.setOnClickListener(v -> regresar());
        a.raiz.addView(atras);
        LinearLayout t = a.tarjeta();
        a.raiz.addView(t);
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
        a.error(ec.edu.monster.controlador.MensajeError.IMPORTE);
        return null;
    }

}
