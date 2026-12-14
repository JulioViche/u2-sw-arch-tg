package ec.edu.monster.vista;

import android.content.Context;
import android.util.Base64;
import ec.edu.monster.modelo.Agencia;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Página del mapa de agencias para el móvil: el mismo marcado, mapa.js y mapa.css del cliente web
 * (copiados a assets/mapa), con las agencias incrustadas como JSON.
 */
final class MapaAgenciasHtml {
    private MapaAgenciasHtml() { }

    static String generar(Context contexto, List<Agencia> agencias) throws IOException {
        // Los datos van al final: así el contenido de las agencias nunca se vuelve a reemplazar.
        return PLANTILLA.replace("__CSS__", leer(contexto, "mapa.css"))
                .replace("__JS__", leer(contexto, "mapa.js"))
                .replace("__LEAFLET_CSS__", leafletCss(contexto))
                .replace("__LEAFLET_JS__", leer(contexto, "leaflet/leaflet.js"))
                .replace("__LEAFLET_ICONOS__", leafletIconos(contexto))
                .replace("__DATOS__", json(agencias));
    }

    private static String json(List<Agencia> agencias) {
        StringBuilder arr = new StringBuilder("[");
        for (Agencia a : agencias) {
            if (a.latitud() == null || a.longitud() == null) continue;
            if (arr.length() > 1) arr.append(',');
            arr.append("{\"codigo\":").append(cadena(a.codigo()))
               .append(",\"nombre\":").append(cadena(a.nombre()))
               .append(",\"direccion\":").append(cadena(a.direccion()))
               .append(",\"ciudad\":").append(cadena(a.ciudad()))
               .append(",\"provincia\":").append(cadena(a.provincia()))
               .append(",\"telefono\":").append(cadena(a.telefono()))
               .append(",\"horario\":").append(cadena(a.horario()))
               .append(",\"servicios\":").append(cadena(a.servicios()))
               .append(",\"latitud\":").append(a.latitud().toPlainString())
               .append(",\"longitud\":").append(a.longitud().toPlainString())
               .append('}');
        }
        return arr.append(']').toString();
    }

    private static String cadena(String s) {
        if (s == null) return "\"\"";
        // Escapa < y > para que el JSON no pueda cerrar el <script>.
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("<", "\\u003c").replace(">", "\\u003e")
                .replace("\n", " ").replace("\r", " ") + "\"";
    }

    private static String leer(Context contexto, String nombre) throws IOException {
        return new String(leerBytes(contexto, nombre), StandardCharsets.UTF_8);
    }

    private static byte[] leerBytes(Context contexto, String nombre) throws IOException {
        try (InputStream in = contexto.getAssets().open("mapa/" + nombre)) {
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int leidos;
            while ((leidos = in.read(buffer)) != -1) {
                salida.write(buffer, 0, leidos);
            }
            return salida.toByteArray();
        }
    }

    private static String leafletCss(Context contexto) throws IOException {
        String css = leer(contexto, "leaflet/leaflet.css");
        for (String imagen : new String[]{"layers.png", "layers-2x.png", "marker-icon.png"}) {
            css = css.replace("url(images/" + imagen + ")", "url(" + datosImagen(contexto, imagen) + ")");
        }
        return css;
    }

    private static String leafletIconos(Context contexto) throws IOException {
        // Los iconos quedan en el HTML que el WebView carga con origen HTTPS.
        return String.format("""
                L.Icon.Default.imagePath = '';
                L.Icon.Default.mergeOptions({
                    iconUrl: '%s',
                    iconRetinaUrl: '%s',
                    shadowUrl: '%s'
                });
                """, datosImagen(contexto, "marker-icon.png"),
                datosImagen(contexto, "marker-icon-2x.png"), datosImagen(contexto, "marker-shadow.png"));
    }

    private static String datosImagen(Context contexto, String nombre) throws IOException {
        return "data:image/png;base64," + Base64.encodeToString(
                leerBytes(contexto, "leaflet/images/" + nombre), Base64.NO_WRAP);
    }

    private static final String PLANTILLA = """
            <!doctype html>
            <html lang="es">
            <head>
            <meta charset="utf-8" />
            <meta name="viewport" content="width=device-width, initial-scale=1" />
            <title>Agencias y rutas · EurekaBank</title>

            <style>__LEAFLET_CSS__</style>
            <style>
            :root { --ink:#211933; --muted:#655d74; --primary:#5c35b2; --primary-hover:#47238f; --soft:#f0e9ff; --line:#e7e0ef;
                    --canvas:#f7f5fb; --radius:16px; --shadow:0 8px 24px #291a4b14; }
            * { box-sizing: border-box; }
            body { margin:0; padding:12px; background:var(--canvas); color:var(--ink); font:14px/1.45 "Segoe UI", Roboto, sans-serif; }
            label { display:block; margin:10px 0 4px; font-weight:600; font-size:.88rem; }
            input, select { width:100%; min-height:40px; padding:6px 10px; border:1px solid var(--line); border-radius:10px; background:#fff; font:inherit; }
            button { min-height:40px; padding:8px 14px; border:1px solid var(--primary); border-radius:10px; background:var(--primary); color:#fff; font:inherit; font-weight:650; cursor:pointer; }
            button:hover { background:var(--primary-hover); }
            .map-controls button { margin-top:8px; }
            __CSS__
            </style>
            </head>
            <body class="agencias-page">
            <div class="map-layout">
              <section class="map-card map-controls">
                <h3>Punto de partida</h3>
                <div class="location-actions">
                  <button type="button" id="btnUbicacion" class="map-secondary">Usar mi ubicación</button>
                  <button type="button" id="btnUbicacionMapa" class="map-secondary">Marcar en el mapa</button>
                </div>
                <p id="estadoUbicacion" class="map-status" role="status">Elige desde dónde quieres salir.</p>
                <details class="manual-coords">
                  <summary>Ingresar coordenadas</summary>
                  <div class="coordinate-fields">
                    <div><label for="latManual">Latitud</label><input type="number" id="latManual" step="any" min="-90" max="90" placeholder="-0.180653" /></div>
                    <div><label for="lngManual">Longitud</label><input type="number" id="lngManual" step="any" min="-180" max="180" placeholder="-78.467834" /></div>
                  </div>
                  <button type="button" id="btnAplicarManual" class="map-secondary">Aplicar coordenadas</button>
                </details>
                <div class="map-destination">
                  <h3>Punto de partida por agencia</h3>
                  <label for="agenciaOrigen">Agencia de partida</label><select id="agenciaOrigen"><option value="">Usar GPS o marcar otro punto</option></select>
                  <h3>Destino</h3>
                  <label for="agencia">Agencia</label>
                  <select id="agencia" required><option value="">Elige una agencia</option></select>
                  <button type="button" id="btnRecomendar" class="map-secondary">Recomendar la agencia más conveniente</button>
                  <div id="recomendacion" class="agencia-box" aria-live="polite"></div>
                  <div id="datosAgencia" class="agencia-box" aria-live="polite"></div>
                  <label for="criterio">Tipo de ruta</label>
                  <select id="criterio">
                    <option value="tiempo">Ruta más rápida</option>
                    <option value="distancia">Ruta más corta</option>
                    <option value="equilibrada">Ruta equilibrada</option>
                  </select>
                  <button type="button" id="btnRutas">Calcular rutas</button>
                </div>
              </section>
              <div class="map-content">
                <section class="map-card map-preview"><h3>Mapa de agencias</h3><div id="map"></div></section>
                <section class="map-card map-results">
                  <h3>Rutas disponibles</h3>
                  <p id="estadoRutas" class="map-status" role="status">Las rutas aparecerán aquí al calcular el recorrido.</p>
                  <div id="resultadosRutas"></div>
                </section>
              </div>
            </div>
            <script id="datos-agencias" type="application/json">__DATOS__</script>

            <script>__LEAFLET_JS__</script>
            <script>__LEAFLET_ICONOS__</script>
            <script>
            __JS__
            </script>
            <style>
            #map { height: 420px !important; }
            #map.leaflet-container { touch-action: none !important; }
            </style>
            <script>
            (function () {
              var ultimo = '';
              // Además del alto, la franja vertical del mapa: el host le cede a él los gestos que empiezan encima.
              function avisar() {
                var h = Math.ceil(document.body.getBoundingClientRect().height);
                var m = document.getElementById('map').getBoundingClientRect();
                var arriba = Math.floor(m.top + scrollY), abajo = Math.ceil(m.bottom + scrollY);
                var clave = h + ':' + arriba + ':' + abajo;
                if (clave !== ultimo && window.AndroidAltura) { ultimo = clave; AndroidAltura.alto(h); AndroidAltura.mapa(arriba, abajo); }
              }
              if (window.ResizeObserver) new ResizeObserver(avisar).observe(document.body);
              window.addEventListener('load', avisar);
              avisar();
            })();
            </script>
            </body>
            </html>
            """;
}
