package ec.edu.monster.vista;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.View;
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
import androidx.core.content.FileProvider;
import ec.edu.monster.controlador.ControladorCliente;
import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.servicios.ClienteEurekaRest;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Pantallas del Mashup en el móvil: perfil, conversión, pagos QR (cámara/galería), historial, agencias con mapa y emisión QR admin. */
final class PantallasMashup {
    private static final int SELECCIONAR_IMAGEN = 41;
    private static final int TOMAR_FOTO = 42;
    private static final int PERMISO_UBICACION = 43;
    private static final int TEXTO = Color.rgb(33, 25, 51), MUTED = Color.rgb(101, 93, 116), TURQUESA = Color.rgb(92, 53, 178);
    private static final double LAT_ESPE = -0.3126, LON_ESPE = -78.4458;

    private final ActividadPrincipal a;
    private final ControladorCliente controlador;
    private final Runnable volver;
    private boolean enPantalla;
    private EditText contenidoQr;
    private Runnable alLeerQr = () -> { };
    private String avisoHistorial;
    private Uri fotoUri;
    private Runnable alPermisoUbicacion = () -> { };

    PantallasMashup(ActividadPrincipal actividad, ControladorCliente controlador, Runnable volver) {
        this.a = actividad;
        this.controlador = controlador;
        this.volver = volver;
    }

    boolean enPantalla() { return enPantalla; }
    void salir() { enPantalla = false; }

    boolean esAdmin() { return "ADMIN".equalsIgnoreCase(ClienteEurekaRest.rolDeToken(controlador.token())); }

    void perfil() {
        LinearLayout t = pantalla("Mi perfil", "Datos del titular obtenidos desde la API.");
        a.ejecutar(() -> controlador.cliente().perfil(controlador.token()), r -> {
            JSONObject p = (JSONObject) r;
            t.addView(ficha("Usuario", controlador.usuarioActual()));
            t.addView(ficha("Identificación", p.optString("identificacion")));
            t.addView(ficha("Nombre", p.optString("nombre")));
            t.addView(ficha("Correo", p.optString("correo")));
            t.addView(ficha("Teléfono", p.optString("telefono")));
            t.addView(ficha("Rol", ClienteEurekaRest.rolDeToken(controlador.token())));
        });
    }

    private View ficha(String etiqueta, String valor) {
        LinearLayout f = new LinearLayout(a);
        f.setOrientation(LinearLayout.VERTICAL);
        f.setPadding(a.dp(12), a.dp(10), a.dp(12), a.dp(10));
        f.setBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = a.dp(8); f.setLayoutParams(lp);
        f.addView(a.texto(etiqueta, 12, MUTED, false));
        f.addView(a.texto(valor == null || valor.isBlank() ? "-" : valor, 15, TEXTO, true));
        return f;
    }

    void conversion() {
        LinearLayout t = pantalla("Conversión de divisas", "Tasa de referencia de Frankfurter; no mueve dinero.");
        Spinner cuenta = cuentas(t);
        EditText destino = a.campo("Moneda de destino (USD, EUR, PEN...)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        destino.setText("EUR");
        EditText importe = a.campo("Importe", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        t.addView(destino);
        t.addView(importe);
        TextView resultado = a.texto("", 20, TEXTO, true);
        Button consultar = a.boton("Consultar conversión", true);
        consultar.setOnClickListener(v -> {
            Cuenta c = (Cuenta) cuenta.getSelectedItem();
            BigDecimal monto = importe(importe);
            if (c == null || monto == null) return;
            a.ejecutar(() -> controlador.cliente().convertir(controlador.token(), monto, c.moneda(), destino.getText().toString()), r -> {
                JSONObject j = (JSONObject) r;
                resultado.setText(String.format(Locale.ROOT, "%s %s = %s %s", monto.setScale(2), j.optString("monedaOrigen"),
                        new BigDecimal(j.optString("importeConvertido", "0")).setScale(2, RoundingMode.HALF_UP), j.optString("monedaDestino")));
                a.estado.setText("Tasa " + j.optString("tasa") + "  referencia " + j.optString("fechaReferencia", "misma moneda"));
            });
        });
        t.addView(consultar);
        t.addView(resultado);
    }

    void pagarQr() {
        LinearLayout t = pantalla("Pagar con código QR", "Escanee con la cámara, elija una imagen o pegue el contenido del QR.");
        contenidoQr = a.campo("EUREKABANK|PAY|...", InputType.TYPE_CLASS_TEXT);
        t.addView(contenidoQr);
        LinearLayout fila = new LinearLayout(a); fila.setOrientation(LinearLayout.HORIZONTAL);
        Button camara = a.boton("Tomar foto", false), imagen = a.boton("Galería", false), consultar = a.boton("Consultar", true);
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, -2, 1); p1.rightMargin = a.dp(6);
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, -2, 1); p2.rightMargin = a.dp(6);
        LinearLayout.LayoutParams p3 = new LinearLayout.LayoutParams(0, -2, 1);
        camara.setLayoutParams(p1); imagen.setLayoutParams(p2); consultar.setLayoutParams(p3);
        fila.addView(camara); fila.addView(imagen); fila.addView(consultar);
        t.addView(fila);
        TextView comercio = a.texto("", 16, TEXTO, true);
        t.addView(comercio);
        LinearLayout confirmar = new LinearLayout(a);
        confirmar.setOrientation(LinearLayout.VERTICAL);
        t.addView(confirmar);

        Runnable consultarQr = () -> {
            String contenido = contenidoQr.getText().toString();
            a.ejecutar(() -> controlador.cliente().consultarPagoQr(controlador.token(), contenido), r -> {
                JSONObject pendiente = (JSONObject) r, c = pendiente.optJSONObject("comercio");
                comercio.setText(c == null ? "" : c.optString("nombre") + "\nRUC " + c.optString("ruc") + " - " + c.optString("direccion"));
                confirmar.removeAllViews();
                Spinner cuenta = cuentas(confirmar);
                EditText importe = a.campo("Importe a pagar", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
                confirmar.addView(importe);
                Button pagar = a.boton("Confirmar pago", true);
                confirmar.addView(pagar);
                pagar.setOnClickListener(v -> {
                    Cuenta origen = (Cuenta) cuenta.getSelectedItem();
                    BigDecimal monto = importe(importe);
                    if (origen == null || monto == null) return;
                    new android.app.AlertDialog.Builder(a).setTitle("Confirmar pago")
                            .setMessage("¿Pagar " + monto + " a " + (c == null ? "" : c.optString("nombre")) + " desde " + origen.numero() + "?")
                            .setNegativeButton("Cancelar", null)
                            .setPositiveButton("Pagar", (d, w) -> a.ejecutar(() -> controlador.cliente().pagarQr(controlador.token(),
                                    origen.numero(), contenido, monto, pendiente.optString("claveIdempotencia")), ref -> {
                                confirmar.removeAllViews();
                                comercio.setText("Pago confirmado.\nComprobante: " + ref);
                                actualizarCuentas();
                            })).show();
                });
            });
        };
        alLeerQr = consultarQr;
        consultar.setOnClickListener(v -> consultarQr.run());
        camara.setOnClickListener(v -> abrirCamara());
        imagen.setOnClickListener(v -> a.startActivityForResult(
                new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE), SELECCIONAR_IMAGEN));
    }

    private void abrirCamara() {
        try {
            File dir = new File(a.getCacheDir(), "images");
            if (!dir.exists()) dir.mkdirs();
            File foto = File.createTempFile("qr_", ".jpg", dir);
            fotoUri = FileProvider.getUriForFile(a, a.getPackageName() + ".fileprovider", foto);
            Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            i.putExtra(MediaStore.EXTRA_OUTPUT, fotoUri);
            i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivityForResult(i, TOMAR_FOTO);
        } catch (Exception e) {
            a.estado.setText("No se pudo abrir la cámara: " + e.getMessage());
        }
    }

    void historial() {
        LinearLayout t = pantalla("Historial de pagos QR", "Toque un pago confirmado para anularlo.");
        String aviso = avisoHistorial;
        avisoHistorial = null;
        LinearLayout lista = new LinearLayout(a);
        lista.setOrientation(LinearLayout.VERTICAL);
        t.addView(lista);
        a.ejecutar(() -> controlador.cliente().pagos(controlador.token()), r -> {
            mostrarListaPagos(lista, (JSONArray) r);
            if (aviso != null) a.estado.setText(aviso);
        });
    }

    void agencias() {
        LinearLayout t = pantalla("Agencias cercanas", "Mapa con agencias, su ubicación (GPS o manual) y rutas alternativas por OSRM.");
        EditText ubicacion = a.campo("lat, lon (manual)", InputType.TYPE_CLASS_TEXT);
        ubicacion.setText(LAT_ESPE + ", " + LON_ESPE);
        t.addView(ubicacion);
        LinearLayout filaBtns = new LinearLayout(a); filaBtns.setOrientation(LinearLayout.HORIZONTAL);
        Button gps = a.boton("Mi ubicación (GPS)", false), recargar = a.boton("Cargar mapa", true);
        LinearLayout.LayoutParams g1 = new LinearLayout.LayoutParams(0,-2,1); g1.rightMargin=a.dp(6);
        LinearLayout.LayoutParams g2 = new LinearLayout.LayoutParams(0,-2,1);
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
        TextView info = a.texto("Seleccione una agencia en el mapa para ver rutas alternativas (distancia/tiempo) y la recomendada.", 13, MUTED, false);
        t.addView(info);

        Runnable cargar = () -> {
            double[] yo = coordenadas(ubicacion);
            a.ejecutar(() -> controlador.cliente().agencias(controlador.token()), r -> {
                JSONArray datos = (JSONArray) r;
                String html = htmlAgencias(datos, yo[0], yo[1]);
                web.loadDataWithBaseURL("https://localhost/", html, "text/html", "utf-8", null);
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
        if (requestCode == PERMISO_UBICACION) {
            boolean ok = false;
            for (int g : grantResults) if (g == PackageManager.PERMISSION_GRANTED) ok = true;
            if (ok) { alPermisoUbicacion.run(); }
            else { a.estado.setText("Sin permiso de ubicación: use la posición manual o la ESPE."); }
        }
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
                } catch (SecurityException ignorada) {}
            }
            if (mejor != null) return new double[]{mejor.getLatitude(), mejor.getLongitude()};
        } catch (Exception ignorada) {}
        return new double[]{LAT_ESPE, LON_ESPE};
    }

    private String htmlAgencias(JSONArray datos, double lat, double lon) {
        // Build JSON array of agencies for JS
        StringBuilder arr = new StringBuilder("[");
        for (int i = 0; i < datos.length(); i++) {
            JSONObject ag = datos.optJSONObject(i); if (ag == null) continue;
            if (arr.length() > 1) arr.append(',');
            arr.append("{id:").append(ag.optLong("idAgencia")).append(",nombre:").append(js(ag.optString("nombre")))
               .append(",direccion:").append(js(ag.optString("direccion"))).append(",ciudad:").append(js(ag.optString("ciudad")))
               .append(",provincia:").append(js(ag.optString("provincia"))).append(",telefono:").append(js(ag.optString("telefono")))
               .append(",horario:").append(js(ag.optString("horario"))).append(",servicios:").append(js(ag.optString("servicios")))
               .append(",lat:").append(ag.optDouble("latitud")).append(",lng:").append(ag.optDouble("longitud")).append("}");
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
            + "<script>const agencias="+arr+";const yo={lat:"+lat+",lng:"+lon+"};"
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

    private static String js(String s) {
        if (s == null) return "\"\"";
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " ") + "\"";
    }

    void emitirQr() {
        LinearLayout t = pantalla("Emitir código QR (ADMIN)", "Seleccione un comercio, emita un QR y visualice la imagen.");
        LinearLayout lista = new LinearLayout(a); lista.setOrientation(LinearLayout.VERTICAL);
        ImageView imagenQr = new ImageView(a);
        imagenQr.setAdjustViewBounds(true);
        imagenQr.setLayoutParams(new LinearLayout.LayoutParams(-1, a.dp(260)));
        t.addView(imagenQr);
        t.addView(lista);

        a.ejecutar(() -> {
            JSONObject out = new JSONObject();
            out.put("comercios", controlador.cliente().comercios(controlador.token()));
            out.put("codigos", controlador.cliente().codigosQr(controlador.token()));
            return out;
        }, r -> {
            JSONObject data = (JSONObject) r;
            JSONArray comercios = data.optJSONArray("comercios");
            JSONArray codigos = data.optJSONArray("codigos");
            lista.removeAllViews();
            lista.addView(a.texto("Comercios activos", 14, TURQUESA, true));
            if (comercios != null) {
                for (int i = 0; i < comercios.length(); i++) {
                    JSONObject c = comercios.optJSONObject(i); if (c == null) continue;
                    final long idEst = c.optLong("idEstablecimiento");
                    String nombre = c.optString("nombre");
                    Button b = a.boton("Emitir QR: " + nombre, false);
                    b.setOnClickListener(v -> a.ejecutar(() -> {
                        long idQr = controlador.cliente().emitirCodigoQr(controlador.token(), idEst);
                        byte[] png = controlador.cliente().imagenQr(controlador.token(), idQr);
                        JSONObject res = new JSONObject(); res.put("idQr", idQr); res.put("png", png); return res;
                    }, rr -> {
                        JSONObject res = (JSONObject) rr;
                        byte[] png = (byte[]) res.opt("png");
                        if (png != null) imagenQr.setImageBitmap(BitmapFactory.decodeByteArray(png, 0, png.length));
                        a.estado.setText("QR emitido. idQr=" + res.optLong("idQr"));
                        emitirQr(); // recargar lista
                    }));
                    lista.addView(a.texto(nombre + " (RUC " + c.optString("ruc") + ") - " + c.optString("direccion"), 13, MUTED, false));
                    lista.addView(b);
                }
            }
            lista.addView(a.texto("Códigos QR activos", 14, TURQUESA, true));
            if (codigos != null) {
                for (int i = 0; i < codigos.length(); i++) {
                    JSONObject q = codigos.optJSONObject(i); if (q == null) continue;
                    JSONObject com = q.optJSONObject("comercio");
                    String nombre = com == null ? "" : com.optString("nombre");
                    final long idQr = q.optLong("idQr");
                    LinearLayout row = new LinearLayout(a); row.setOrientation(LinearLayout.VERTICAL);
                    row.setPadding(a.dp(10), a.dp(8), a.dp(10), a.dp(8));
                    row.setBackgroundColor(Color.WHITE);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2); lp.topMargin=a.dp(6); row.setLayoutParams(lp);
                    row.addView(a.texto("idQr " + idQr + " - " + nombre, 14, TEXTO, true));
                    row.addView(a.texto("Token: " + q.optString("token"), 11, MUTED, false));
                    row.addView(a.texto("Expira: " + q.optString("fechaExpiracion"), 11, MUTED, false));
                    Button ver = a.boton("Ver imagen QR", false);
                    ver.setOnClickListener(v -> a.ejecutar(() -> controlador.cliente().imagenQr(controlador.token(), idQr), pngObj -> {
                        byte[] png = (byte[]) pngObj;
                        imagenQr.setImageBitmap(BitmapFactory.decodeByteArray(png, 0, png.length));
                        a.estado.setText("Mostrando QR id=" + idQr);
                    }));
                    row.addView(ver);
                    lista.addView(row);
                }
            }
        });
    }

    private void mostrarListaPagos(LinearLayout lista, JSONArray pagos) {
        lista.removeAllViews();
        String aviso = avisoHistorial;
        avisoHistorial = null;
        if (pagos.length() == 0) lista.addView(a.texto("No hay pagos QR registrados.", 14, MUTED, false));
        for (int i = 0; i < pagos.length(); i++) {
            JSONObject p = pagos.optJSONObject(i);
            if (p == null) continue;
            String fecha = p.optString("fechaPago").replace('T', ' ');
            TextView fila = a.texto(fecha.substring(0, Math.min(16, fecha.length())) + "  " + p.optJSONObject("comercio").optString("nombre")
                    + "\n" + new BigDecimal(p.optString("importe", "0")).setScale(2, RoundingMode.HALF_UP) + " " + p.optString("moneda")
                    + "  " + p.optString("estado") + "  cta " + p.optString("numeroCuenta"), 14,
                    "CONFIRMADO".equals(p.optString("estado")) ? TEXTO : MUTED, false);
            fila.setPadding(a.dp(12), a.dp(10), a.dp(12), a.dp(10));
            fila.setBackgroundColor(Color.WHITE);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = a.dp(8);
            fila.setLayoutParams(lp);
            if ("CONFIRMADO".equals(p.optString("estado"))) fila.setOnClickListener(v -> new android.app.AlertDialog.Builder(a)
                    .setTitle("Anular pago").setMessage("¿Anular este pago?").setNegativeButton("No", null)
                    .setPositiveButton("Anular", (d, w) -> a.ejecutar(() -> {
                        controlador.cliente().anularPago(controlador.token(), p.optString("referencia"));
                        controlador.refrescarCuentas();
                        return controlador.cliente().pagos(controlador.token());
                    }, r2 -> { avisoHistorial = "Pago anulado."; mostrarListaPagos(lista, (JSONArray) r2); })).show());
            lista.addView(fila);
        }
        if (aviso != null) a.estado.setText(aviso);
    }

    void alSeleccionarImagen(int solicitud, int resultado, Intent datos) {
        if (solicitud == TOMAR_FOTO) {
            if (resultado != Activity.RESULT_OK || fotoUri == null) return;
            procesarImagenUri(fotoUri);
            return;
        }
        if (solicitud != SELECCIONAR_IMAGEN || resultado != Activity.RESULT_OK || datos == null || datos.getData() == null) return;
        procesarImagenUri(datos.getData());
    }

    private void procesarImagenUri(Uri imagen) {
        a.ejecutar(() -> {
            byte[] bytes;
            try (InputStream entrada = a.getContentResolver().openInputStream(imagen); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
                if (entrada == null) throw new java.io.IOException("No se pudo abrir la imagen.");
                byte[] buffer = new byte[8192];
                int n;
                while ((n = entrada.read(buffer)) > 0) {
                    salida.write(buffer, 0, n);
                    if (salida.size() > 12 * 1024 * 1024) throw new java.io.IOException("La imagen supera 12 MB.");
                }
                bytes = salida.toByteArray();
            }
            return controlador.cliente().leerQr(controlador.token(), bytes);
        }, texto -> {
            contenidoQr.setText((String) texto);
            alLeerQr.run();
        });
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

    private Spinner cuentas(LinearLayout destino) {
        Spinner s = new Spinner(a);
        s.setAdapter(new ArrayAdapter<>(a, android.R.layout.simple_spinner_dropdown_item, controlador.cuentas()));
        s.setContentDescription("Cuenta");
        destino.addView(s);
        return s;
    }

    private void actualizarCuentas() {
        a.ejecutar(() -> { controlador.refrescarCuentas(); return true; }, ok -> { });
    }

    private BigDecimal importe(EditText campo) {
        try {
            BigDecimal v = new BigDecimal(campo.getText().toString().trim().replace(',', '.'));
            if (v.signum() > 0 && v.scale() <= 2) return v;
        } catch (NumberFormatException ignorada) {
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
        }
        campo.setText(LAT_ESPE + ", " + LON_ESPE);
        return new double[]{LAT_ESPE, LON_ESPE};
    }
}
