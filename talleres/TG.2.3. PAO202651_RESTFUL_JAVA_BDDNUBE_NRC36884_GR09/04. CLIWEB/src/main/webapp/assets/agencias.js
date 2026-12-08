'use strict';
// Localizador de agencias: Leaflet + OpenStreetMap, ubicación del navegador (o manual) y rutas alternativas con OSRM.
const agencias = JSON.parse(document.getElementById('datos-agencias').textContent);
const mapa = L.map('mapa');
L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', { attribution: '© OpenStreetMap' }).addTo(mapa);
let yo = { lat: -0.3126, lng: -78.4458 }, marcaYo, linea;
const km = (a, b) => { const r = x => x * Math.PI / 180;
    const h = Math.sin(r(b.lat - a.lat) / 2) ** 2 + Math.cos(r(a.lat)) * Math.cos(r(b.lat)) * Math.sin(r(b.lng - a.lng) / 2) ** 2;
    return 2 * 6371 * Math.asin(Math.sqrt(h)); };
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => '&#' + c.charCodeAt(0) + ';');
const estado = texto => document.getElementById('estado-ubicacion').textContent = texto;
agencias.forEach(a => L.marker([a.latitud, a.longitud]).addTo(mapa).bindPopup(
    `<b>${esc(a.nombre)}</b><br>${esc(a.direccion)}, ${esc(a.ciudad)}` + (a.horario ? `<br>${esc(a.horario)}` : '') + (a.telefono ? `<br>☎ ${esc(a.telefono)}` : '')));

function pintar() {
    marcaYo?.remove();
    marcaYo = L.circleMarker(yo, { radius: 9, color: '#087f7b' }).addTo(mapa).bindPopup('Usted está aquí');
    const filas = agencias.map((a, i) => ({ a, i, d: km(yo, { lat: a.latitud, lng: a.longitud }) })).sort((x, y) => x.d - y.d);
    document.getElementById('lista').innerHTML = filas.map(({ a, i, d }) =>
        `<tr><td>${esc(a.nombre)}</td><td>${esc(a.direccion)}</td><td>${esc(a.ciudad)}</td><td class="number">${d.toFixed(1)} km</td>
         <td><button type="button" class="button-quiet" style="margin:0;min-height:34px" data-agencia="${i}">Ruta</button></td></tr>`).join('');
    mapa.fitBounds(L.latLngBounds([yo, ...agencias.map(a => [a.latitud, a.longitud])]), { padding: [30, 30] });
}

async function ruta(i) {
    const a = agencias[i], salida = document.getElementById('ruta');
    salida.textContent = 'Calculando ruta con OSRM…';
    try {
        const r = await fetch(`https://router.project-osrm.org/route/v1/driving/${yo.lng},${yo.lat};${a.longitud},${a.latitud}?overview=full&geometries=geojson&alternatives=true`);
        const datos = await r.json();
        if (datos.code !== 'Ok') throw new Error();
        linea?.remove();
        linea = L.layerGroup(datos.routes.map((ruta, n) => L.geoJSON(ruta.geometry,
            { style: { color: n ? '#8aa' : '#143b60', weight: n ? 4 : 6, dashArray: n ? '6 6' : null } }))).addTo(mapa);
        const p = datos.routes[0];
        salida.textContent = `${a.nombre}: ${(p.distance / 1000).toFixed(1)} km, ${Math.round(p.duration / 60)} min en auto` +
            (datos.routes.length > 1 ? ` · ${datos.routes.length - 1} ruta(s) alternativa(s) en gris.` : '.');
        mapa.fitBounds(L.geoJSON(p.geometry).getBounds(), { padding: [30, 30] });
    } catch { salida.textContent = 'No se pudo calcular la ruta (OSRM no disponible o sin camino por carretera).'; }
}

document.getElementById('lista').addEventListener('click', e => { if (e.target.dataset.agencia) ruta(Number(e.target.dataset.agencia)); });
mapa.on('click', e => { yo = e.latlng; estado('Ubicación fijada manualmente.'); pintar(); });
pintar();
navigator.geolocation?.getCurrentPosition(
    p => { yo = { lat: p.coords.latitude, lng: p.coords.longitude }; estado('Ubicación obtenida del navegador. Haga clic en el mapa para cambiarla.'); pintar(); },
    () => estado('Sin permiso de ubicación: se usa la ESPE. Haga clic en el mapa para cambiarla.'));
