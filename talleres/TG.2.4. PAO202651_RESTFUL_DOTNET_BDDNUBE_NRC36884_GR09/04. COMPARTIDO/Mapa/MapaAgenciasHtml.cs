using System.Reflection;
using System.Text.Json;
using EurekaBank.Cliente.Modelos;

namespace EurekaBank.Cliente.Mapa;

/// <summary>
/// Página del localizador de agencias (Leaflet + OSM + OSRM) para los clientes de escritorio y móvil.
/// Reutiliza tal cual el mapa.js y mapa.css del cliente web (incrustados desde 04. CLIWEB).
/// </summary>
public static class MapaAgenciasHtml
{
    /// <summary>Esquema que la página navega cuando <c>ubicacionNativa</c> es true para pedir el GPS al host.</summary>
    public const string UrlUbicacionNativa = "eurekabank://ubicacion";
    /// <summary>Esquema con el que la página informa su alto (el WebView crece y no tiene scroll propio).</summary>
    public const string UrlAltura = "eurekabank://altura";

    // Avisa al host desde un iframe oculto: una navegación de la página principal a eurekabank:// no siempre
    // llega a Navigating y, si ocurre mientras la página carga, la corta (sin agencias ni eventos).
    private const string AvisarHostJs = """
        function avisarHost(url) {
          var marco = document.createElement('iframe');
          marco.style.display = 'none';
          marco.src = url;
          document.body.appendChild(marco);
          setTimeout(function () { marco.remove(); }, 1000);
        }
        """;

    private static readonly JsonSerializerOptions Json = new() { PropertyNamingPolicy = JsonNamingPolicy.CamelCase };

    public static string Generar(IEnumerable<AgenciaDto> agencias, bool ubicacionNativa = false, bool alturaNativa = false)
    {
        // El codificador por defecto escapa < y >, así que el JSON no puede cerrar el <script>.
        var datos = JsonSerializer.Serialize(agencias, Json);
        var puenteAltura = alturaNativa
            ? $$"""
              <style>
              #map { height: 420px !important; }
              #map.leaflet-container { touch-action: none !important; }
              </style>
              <script>
              {{AvisarHostJs}}
              (function () {
                var ultimo = '';
                // Además del alto, la franja vertical del mapa: el host le cede a él los gestos que empiezan encima.
                function avisar() {
                  var h = Math.ceil(document.body.getBoundingClientRect().height);
                  var m = document.getElementById('map').getBoundingClientRect();
                  var q = 'h=' + h + '&mt=' + Math.floor(m.top + scrollY) + '&mb=' + Math.ceil(m.bottom + scrollY);
                  if (q !== ultimo) { ultimo = q; avisarHost('{{UrlAltura}}?' + q); }
                }
                if (window.ResizeObserver) new ResizeObserver(avisar).observe(document.body);
                window.addEventListener('load', avisar);
                avisar();
              })();
              </script>
              """
            : string.Empty;
        var puenteGps = ubicacionNativa
            ? $$"""
              <script>
                {{AvisarHostJs}}
                // El host (MAUI) obtiene el GPS y llama a establecerUbicacionCliente(lat, lng, mensaje).
                function obtenerUbicacion() {
                    document.getElementById('estadoUbicacion').textContent = 'Buscando tu ubicación…';
                    avisarHost('{{UrlUbicacionNativa}}');
                }
              </script>
              """
            : string.Empty;
        return $$"""
            <!doctype html>
            <html lang="es">
            <head>
            <meta charset="utf-8" />
            <meta name="viewport" content="width=device-width, initial-scale=1" />
            <title>Agencias y rutas · EurekaBank</title>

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
            {{LeafletCss()}}
            {{Recurso("mapa.css")}}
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
            <script id="agencias-datos" type="application/json">{{datos}}</script>
            <script>{{Recurso("leaflet.js")}}</script>
            <script>{{LeafletIcons()}}</script>
            <script>
            {{Recurso("mapa.js")}}
            </script>
            {{puenteGps}}
            {{puenteAltura}}
            </body>
            </html>
            """;
    }

    private static string Recurso(string nombre)
    {
        using var flujo = Assembly.GetExecutingAssembly().GetManifestResourceStream($"EurekaBank.Cliente.Mapa.{nombre}")
            ?? throw new InvalidOperationException($"Falta el recurso incrustado {nombre}.");
        using var lector = new StreamReader(flujo);
        return lector.ReadToEnd();
    }

    private static string LeafletCss()
    {
        var css = Recurso("leaflet.css");
        foreach (var imagen in new[] { "layers.png", "layers-2x.png", "marker-icon.png" })
        {
            var bytes = RecursoBytes($"leaflet.{imagen}");
            css = css.Replace($"url(images/{imagen})", $"url(data:image/png;base64,{Convert.ToBase64String(bytes)})");
        }
        return css;
    }

    private static string LeafletIcons()
    {
        string Data(string archivo) => $"data:image/png;base64,{Convert.ToBase64String(RecursoBytes($"leaflet.{archivo}"))}";
        var opciones = new Dictionary<string, string>
        {
            ["iconRetinaUrl"] = Data("marker-icon-2x.png"),
            ["iconUrl"] = Data("marker-icon.png"),
            ["shadowUrl"] = Data("marker-shadow.png")
        };
        return $"L.Icon.Default.mergeOptions({JsonSerializer.Serialize(opciones)});";
    }

    private static byte[] RecursoBytes(string nombre)
    {
        using var flujo = Assembly.GetExecutingAssembly().GetManifestResourceStream($"EurekaBank.Cliente.Mapa.{nombre}")
            ?? throw new InvalidOperationException($"Falta el recurso incrustado {nombre}.");
        using var memoria = new MemoryStream();
        flujo.CopyTo(memoria);
        return memoria.ToArray();
    }
}
