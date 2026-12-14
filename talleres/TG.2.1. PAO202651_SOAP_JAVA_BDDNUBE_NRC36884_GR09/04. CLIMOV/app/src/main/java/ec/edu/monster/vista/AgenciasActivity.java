package ec.edu.monster.vista;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.webkit.GeolocationPermissions;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;
import ec.edu.monster.controlador.EurekaControlador;
import ec.edu.monster.modelo.Agencia;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

/** Agencias y rutas: la misma página que la web (mapa.js), incrustada en la pantalla de la app. */
public final class AgenciasActivity extends VistaBaseActivity {
    private static final int PERMISO_UBICACION = 91;

    private final EurekaControlador controlador = new EurekaControlador();
    private String token;
    private WebView web;
    private TextView estado;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        token = getIntent().getStringExtra(MenuActivity.TOKEN);

        encabezado("Agencias y Rutas", "Mapa de agencias con su ubicación (GPS o manual) y rutas, igual que en la web.");

        botonSecundario("‹ Volver a operaciones", this::finish);

        web = new WebView(this);
        LinearLayout.LayoutParams lpWeb = margen(dp(12));
        lpWeb.height = dp(640);
        web.setLayoutParams(lpWeb);
        final int[] zonaMapa = {0, 0}; // franja vertical del mapa en la página (px CSS = dp)
        web.addJavascriptInterface(new Object() {
            @android.webkit.JavascriptInterface
            public void alto(final int px) {
                // La página informa su altura: el WebView crece con su contenido y el scroll lo hace la pantalla.
                web.post(() -> {
                    android.view.ViewGroup.LayoutParams lp = web.getLayoutParams();
                    lp.height = dp(px);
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
            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                callback.invoke(origin, true, false);
            }
        });
        contenedor().addView(web);

        estado = salida();
        estado.setText("Cargando agencias en el mapa...");

        pedirUbicacion();
        controlador.listarAgencias(token, agencias -> cargarMapa(agencias == null ? Collections.<Agencia>emptyList() : agencias), msg -> {
            error(estado, msg);
        });
    }

    /** El WebView entrega el GPS a la página solo si la app tiene el permiso de ubicación. */
    private void pedirUbicacion() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, PERMISO_UBICACION);
        }
    }

    private void cargarMapa(List<Agencia> agencias) {
        try {
            web.loadDataWithBaseURL("https://localhost/", MapaAgenciasHtml.generar(this, agencias), "text/html", "utf-8", null);
            info(estado, "Mapa cargado. Elija su punto de partida y una agencia.");
        } catch (IOException e) {
            error(estado, "No se pudo cargar el mapa. Vuelva a abrir Agencias y Rutas.");
        }
    }
}
