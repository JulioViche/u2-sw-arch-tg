// ============================================================================
// Mashup de Geolocalizacion de Agencias y Rutas (Leaflet + OSM + OSRM)
// ============================================================================

const mapa = typeof L === 'undefined' ? null : L.map('map').setView([-0.180653, -78.467834], 12);
if (mapa) {
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors · Rutas: <a href="https://project-osrm.org/">OSRM</a>'
    }).addTo(mapa);
} else {
    document.getElementById('map').textContent =
        'El mapa no está disponible. Puedes seleccionar una agencia y consultar la ruta.';
    document.getElementById('btnUbicacionMapa').disabled = true;
}

let ubicacionCliente = null;
let marcadorCliente = null;
let marcadorAgencia = null;
let agencias = [];
let rutasDibujadas = [];
let rutasDisponibles = [];
let rutaSeleccionada = null;
let seleccionManualEnMapa = false;
let consultaRutas = 0;

document.addEventListener('DOMContentLoaded', () => {
    cargarAgencias();
    document.getElementById('btnUbicacion').addEventListener('click', obtenerUbicacion);
    document.getElementById('btnUbicacionMapa').addEventListener('click', activarSeleccionManualEnMapa);
    document.getElementById('btnAplicarManual').addEventListener('click', aplicarCoordenadasManuales);
    document.getElementById('agenciaOrigen')?.addEventListener('change', establecerAgenciaOrigen);
    document.getElementById('agencia').addEventListener('change', mostrarAgencia);
    document.getElementById('btnRutas').addEventListener('click', calcularRutas);
    document.getElementById('btnRecomendar').addEventListener('click', recomendarAgencia);
    document.getElementById('criterio').addEventListener('change', () => {
        if (rutasDisponibles.length > 0) {
            seleccionarMejorRuta(rutasDisponibles);
        }
    });

    // Modo marcar: cada toque mueve el punto de partida; sigue activo hasta pulsar el botón otra vez.
    mapa?.on('click', (e) => {
        if (!seleccionManualEnMapa) return;
        establecerUbicacionCliente(e.latlng.lat, e.latlng.lng,
            'Punto de partida marcado. Toca otro lugar para moverlo o pulsa «Terminar de marcar».', true);
    });
});

function escapeHTML(valor) {
    return String(valor ?? '').replace(/[&<>"']/g, (caracter) => ({
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#39;'
    })[caracter]);
}

function establecerUbicacionCliente(latitud, longitud, mensaje, desdeMapa = false) {
    if (!desdeMapa && seleccionManualEnMapa) cambiarModoMarcar(false);
    invalidarRutas();
    ubicacionCliente = [latitud, longitud];
    document.getElementById('estadoUbicacion').textContent = mensaje;
    document.getElementById('latManual').value = latitud.toFixed(6);
    document.getElementById('lngManual').value = longitud.toFixed(6);

    if (!mapa) return;
    if (marcadorCliente) {
        marcadorCliente.setLatLng(ubicacionCliente);
    } else {
        marcadorCliente = L.marker(ubicacionCliente).addTo(mapa).bindPopup('<b>Punto de partida</b>');
    }
    // Al marcar a mano el mapa no se mueve: recentrarlo en cada toque obligaría a buscar otra vez el lugar.
    if (desdeMapa) return;
    marcadorCliente.openPopup();
    mapa.setView(ubicacionCliente, 14);
}

function obtenerUbicacion() {
    const estado = document.getElementById('estadoUbicacion');
    if (!navigator.geolocation) {
        estado.textContent = 'Tu navegador no admite geolocalización. Marca un punto en el mapa o ingresa coordenadas.';
        return;
    }

    estado.textContent = 'Buscando tu ubicación…';
    navigator.geolocation.getCurrentPosition(
        (position) => {
            establecerUbicacionCliente(
                position.coords.latitude,
                position.coords.longitude,
                'Ubicación obtenida correctamente.'
            );
        },
        (error) => {
            let mensaje;
            switch (error.code) {
                case error.PERMISSION_DENIED:
                    mensaje = 'No se autorizó el acceso a tu ubicación. Marca un punto en el mapa o ingresa coordenadas.';
                    break;
                case error.POSITION_UNAVAILABLE:
                    mensaje = 'No se pudo determinar tu ubicación. Marca un punto en el mapa o ingresa coordenadas.';
                    break;
                case error.TIMEOUT:
                    mensaje = 'La búsqueda tardó demasiado. Marca un punto en el mapa o ingresa coordenadas.';
                    break;
                default:
                    mensaje = 'No se pudo obtener tu ubicación. Marca un punto en el mapa o ingresa coordenadas.';
            }
            estado.textContent = mensaje;
        },
        {
            enableHighAccuracy: true,
            timeout: 15000,
            maximumAge: 0
        }
    );
}

function activarSeleccionManualEnMapa() {
    cambiarModoMarcar(!seleccionManualEnMapa);
    if (seleccionManualEnMapa) document.getElementById('map').scrollIntoView({ block: 'nearest' });
}

function cambiarModoMarcar(activo) {
    seleccionManualEnMapa = activo;
    const boton = document.getElementById('btnUbicacionMapa');
    boton.textContent = activo ? 'Terminar de marcar' : 'Marcar en el mapa';
    boton.setAttribute('aria-pressed', String(activo));
    if (mapa) {
        mapa.getContainer().style.outline = activo ? '3px solid var(--primary, #5c35b2)' : '';
        mapa.getContainer().style.cursor = activo ? 'crosshair' : '';
    }
    document.getElementById('estadoUbicacion').textContent = activo
        ? 'Toca el mapa para marcar tu punto de partida. Puedes tocar otra vez para moverlo.'
        : ubicacionCliente ? 'Punto de partida fijado. Elige una agencia y calcula la ruta.' : 'Elige desde dónde quieres salir.';
}

function aplicarCoordenadasManuales() {
    const latRaw = document.getElementById('latManual').value.trim();
    const lngRaw = document.getElementById('lngManual').value.trim();
    const lat = Number(latRaw);
    const lng = Number(lngRaw);
    if (!latRaw || !lngRaw || !Number.isFinite(lat) || !Number.isFinite(lng) || lat < -90 || lat > 90 || lng < -180 || lng > 180) {
        document.getElementById('estadoUbicacion').textContent =
            'Ingresa una latitud entre −90 y 90 y una longitud entre −180 y 180.';
        return;
    }
    establecerUbicacionCliente(lat, lng, 'Ubicación manual aplicada correctamente.');
}

function cargarAgencias() {
    try {
        const datos = document.getElementById('datos-agencias');
        if (!datos) {
            throw new Error('No se encontraron los datos de agencias');
        }
        agencias = JSON.parse(datos.textContent || '[]');

        const combo = document.getElementById('agencia');
        const origen = document.getElementById('agenciaOrigen');
        agencias.forEach((a) => {
            const opcion = document.createElement('option');
            opcion.value = a.codigo;
            opcion.textContent = `${a.nombre} - ${a.ciudad}`;
            combo.appendChild(opcion);
            origen?.appendChild(opcion.cloneNode(true));

            if (!mapa) return;
            const marcador = L.marker([Number(a.latitud), Number(a.longitud)]).addTo(mapa);
            marcador.bindPopup(
                `<b>${escapeHTML(a.nombre)}</b><br>`
                + `${escapeHTML(a.direccion)}<br>`
                + `<small>${escapeHTML(a.ciudad || '')}${a.provincia ? ' - ' + escapeHTML(a.provincia) : ''}</small>`
                + (a.telefono ? `<br><small>Tel: ${escapeHTML(a.telefono)}</small>` : '')
                + (a.horario ? `<br><small>${escapeHTML(a.horario)}</small>` : '')
            );
            marcador.on('click', () => {
                combo.value = String(a.codigo);
                mostrarAgencia();
            });
        });
        if (mapa && agencias.length) {
            const puntos = agencias.map(a => [Number(a.latitud), Number(a.longitud)]);
            mapa.fitBounds(L.latLngBounds(puntos), { padding: [24, 24], maxZoom: 12 });
        }
    } catch (error) {
        console.error(error);
        document.getElementById('estadoUbicacion').textContent =
            'No fue posible cargar las agencias desde el servidor.';
    }
}

function establecerAgenciaOrigen() {
    const id = document.getElementById('agenciaOrigen').value;
    const agencia = agencias.find(a => String(a.codigo) === id);
    if (!agencia) return;
    establecerUbicacionCliente(Number(agencia.latitud), Number(agencia.longitud),
        `Punto de partida: ${agencia.nombre}.`);
}

function mostrarAgencia() {
    invalidarRutas();
    const id = document.getElementById('agencia').value;
    const agencia = agencias.find((a) => String(a.codigo) === id);
    const datosEl = document.getElementById('datosAgencia');

    if (!agencia) {
        datosEl.textContent = '';
        return;
    }

    const posicion = [Number(agencia.latitud), Number(agencia.longitud)];
    if (mapa) {
        if (marcadorAgencia) mapa.removeLayer(marcadorAgencia);
        marcadorAgencia = L.marker(posicion)
            .addTo(mapa)
            .bindPopup(`<b>${escapeHTML(agencia.nombre)}</b>`);
        marcadorAgencia.openPopup();
        mapa.setView(posicion, 14);
    }

    datosEl.replaceChildren();
    const nombre = document.createElement('strong');
    nombre.textContent = agencia.nombre;
    datosEl.append(nombre, document.createElement('br'));
    datosEl.append(document.createTextNode(agencia.direccion || ''));
    const linea = (etiqueta, valor) => {
        if (!valor) return;
        datosEl.append(document.createElement('br'));
        const e = document.createElement('small');
        e.textContent = `${etiqueta}: ${valor}`;
        datosEl.append(e);
    };
    linea('Ciudad', [agencia.ciudad, agencia.provincia].filter(Boolean).join(' - '));
    linea('Teléfono', agencia.telefono);
    linea('Horario', agencia.horario);
    linea('Servicios', agencia.servicios);

    // Navegación guiada hasta la agencia en la app de mapas (en el móvil la abre fuera del WebView).
    const navegar = document.createElement('a');
    navegar.href = `https://www.google.com/maps/dir/?api=1&destination=${posicion[0]},${posicion[1]}&travelmode=driving`;
    navegar.target = '_blank';
    navegar.rel = 'noopener';
    navegar.textContent = 'Abrir navegación hasta la agencia';
    datosEl.append(document.createElement('br'), navegar);
}

// OSRM Table API: tiempo y distancia por carretera desde el origen hacia todas las agencias en una sola consulta.
async function recomendarAgencia() {
    const salida = document.getElementById('recomendacion');
    if (!ubicacionCliente) {
        document.getElementById('estadoUbicacion').textContent = 'Primero elige un punto de partida.';
        document.getElementById('btnUbicacion').focus();
        return;
    }
    // La agencia elegida como punto de partida no se recomienda como destino (daría una ruta de 0 km).
    const candidatas = agencias.filter((a) => Number(a.latitud) !== ubicacionCliente[0] || Number(a.longitud) !== ubicacionCliente[1]);
    if (candidatas.length === 0) { salida.textContent = 'No hay otras agencias activas.'; return; }
    const puntos = [ubicacionCliente, ...candidatas.map((a) => [Number(a.latitud), Number(a.longitud)])];
    const coordenadas = puntos.map(([lat, lng]) => `${lng},${lat}`).join(';');
    const url = `https://router.project-osrm.org/table/v1/driving/${coordenadas}?sources=0&annotations=duration,distance`;
    salida.textContent = 'Comparando agencias…';
    try {
        const r = await fetch(url);
        if (!r.ok) throw new Error('Error de comunicación con OSRM');
        const datos = await r.json();
        if (datos.code !== 'Ok') throw new Error(datos.message || 'OSRM no pudo comparar las agencias.');
        const opciones = candidatas.map((a, i) => ({ agencia: a, duracion: datos.durations[0][i + 1], distancia: datos.distances[0][i + 1] }))
            .filter((o) => o.duracion !== null && o.distancia !== null);
        if (opciones.length === 0) throw new Error('Ninguna agencia es alcanzable por carretera desde el origen.');
        const criterio = document.getElementById('criterio').value;
        const maxDur = Math.max(...opciones.map((o) => o.duracion), 1);
        const maxDist = Math.max(...opciones.map((o) => o.distancia), 1);
        const puntaje = (o) => criterio === 'tiempo' ? o.duracion
            : criterio === 'distancia' ? o.distancia
            : o.duracion / maxDur * 0.5 + o.distancia / maxDist * 0.5;
        opciones.sort((x, y) => puntaje(x) - puntaje(y));

        const etiquetaCriterio = { tiempo: 'menor tiempo', distancia: 'menor distancia', equilibrada: 'equilibrio entre tiempo y distancia' }[criterio];
        salida.replaceChildren();
        const titulo = document.createElement('strong');
        titulo.textContent = `Recomendada por ${etiquetaCriterio}:`;
        const lista = document.createElement('ol');
        opciones.slice(0, 3).forEach((o) => {
            const li = document.createElement('li');
            li.textContent = `${o.agencia.nombre} · ${(o.distancia / 1000).toLocaleString('es-EC', { maximumFractionDigits: 1 })} km · ${Math.round(o.duracion / 60)} min`;
            lista.appendChild(li);
        });
        salida.append(titulo, lista);

        document.getElementById('agencia').value = String(opciones[0].agencia.codigo);
        mostrarAgencia();
        await calcularRutas();
    } catch (error) {
        console.error(error);
        salida.textContent = 'No se pudo recomendar una agencia. Inténtalo de nuevo.';
    }
}

async function calcularRutas() {
    if (!ubicacionCliente) {
        document.getElementById('estadoUbicacion').textContent = 'Primero elige un punto de partida.';
        document.getElementById('btnUbicacion').focus();
        return;
    }
    const selector = document.getElementById('agencia');
    if (!selector.reportValidity()) return;
    const agencia = agencias.find((a) => String(a.codigo) === selector.value);
    if (!agencia) return;

    const origen = ubicacionCliente;
    const destino = [Number(agencia.latitud), Number(agencia.longitud)];
    const coordenadas = `${origen[1]},${origen[0]};${destino[1]},${destino[0]}`;
    const url = `https://router.project-osrm.org/route/v1/driving/${coordenadas}`
        + `?alternatives=true&overview=full&geometries=geojson&steps=true`;

    const estado = document.getElementById('estadoRutas');
    invalidarRutas();
    const consulta = consultaRutas;
    try {
        estado.textContent = 'Calculando el recorrido…';
        const respuesta = await fetch(url);
        if (!respuesta.ok) {
            throw new Error('Error de comunicación con OSRM');
        }
        const datos = await respuesta.json();
        if (datos.code !== 'Ok' || !datos.routes || datos.routes.length === 0) {
            throw new Error('No se encontraron rutas disponibles.');
        }
        if (consulta === consultaRutas) mostrarRutas(datos.routes);
    } catch (error) {
        if (consulta !== consultaRutas) return;
        console.error(error);
        estado.textContent = 'No se pudo calcular el recorrido. Inténtalo de nuevo.';
    }
}

function mostrarRutas(rutas) {
    limpiarRutas();
    rutasDisponibles = rutas;

    const contenedor = document.getElementById('resultadosRutas');
    contenedor.replaceChildren();
    rutaSeleccionada = null;

    rutas.forEach((ruta, indice) => {
        const tarjeta = document.createElement('button');
        tarjeta.type = 'button';
        tarjeta.className = 'ruta';
        tarjeta.dataset.indice = String(indice);
        tarjeta.setAttribute('aria-pressed', 'false');

        const titulo = document.createElement('span');
        titulo.textContent = `Ruta ${indice + 1}`;
        const metricas = document.createElement('span');
        metricas.className = 'ruta-metricas';
        const distancia = (ruta.distance / 1000).toLocaleString('es-EC', { maximumFractionDigits: 2 });
        const minutos = Math.round(ruta.duration / 60);
        metricas.textContent = `${distancia} km · ${minutos} min`;

        tarjeta.append(titulo, metricas);
        tarjeta.addEventListener('click', () => seleccionarRuta(indice, rutas));
        contenedor.appendChild(tarjeta);
    });

    seleccionarMejorRuta(rutas);
}

function seleccionarMejorRuta(rutas) {
    const criterio = document.getElementById('criterio').value;
    let indiceMejor = 0;

    if (criterio === 'equilibrada') {
        const maxDist = Math.max(...rutas.map((r) => r.distance), 1);
        const maxDur = Math.max(...rutas.map((r) => r.duration), 1);
        let mejorScore = Number.POSITIVE_INFINITY;
        rutas.forEach((ruta, indice) => {
            const score = (ruta.distance / maxDist) * 0.5 + (ruta.duration / maxDur) * 0.5;
            if (score < mejorScore) {
                mejorScore = score;
                indiceMejor = indice;
            }
        });
    } else {
        rutas.forEach((ruta, indice) => {
            const valorActual = criterio === 'tiempo' ? ruta.duration : ruta.distance;
            const valorMejor = criterio === 'tiempo' ? rutas[indiceMejor].duration : rutas[indiceMejor].distance;
            if (valorActual < valorMejor) {
                indiceMejor = indice;
            }
        });
    }

    seleccionarRuta(indiceMejor, rutas);
}

function seleccionarRuta(indice, rutas) {
    limpiarRutas();
    rutaSeleccionada = rutas[indice];

    document.querySelectorAll('#resultadosRutas .ruta').forEach((el) => {
        el.setAttribute('aria-pressed', String(el.dataset.indice === String(indice)));
    });

    if (!mapa) {
        document.getElementById('estadoRutas').textContent = `Ruta ${indice + 1} seleccionada.`;
        mostrarInstrucciones(rutaSeleccionada);
        return;
    }

    // Alternativas en azul debajo; la recomendada/seleccionada en verde encima. Clic en una alternativa la selecciona.
    rutas.forEach((ruta, i) => {
        if (i === indice) return;
        const alterna = L.geoJSON(ruta.geometry, { style: { color: '#2563eb', weight: 5, opacity: 0.6, dashArray: '8 6' } })
            .bindTooltip(`Alternativa: ruta ${i + 1}`)
            .on('click', () => seleccionarRuta(i, rutas))
            .addTo(mapa);
        rutasDibujadas.push(alterna);
    });
    const linea = L.geoJSON(rutaSeleccionada.geometry, {
        style: {
            color: '#16a34a',
            weight: 7,
            opacity: 0.9
        }
    }).bindTooltip(`Ruta ${indice + 1} (seleccionada)`).addTo(mapa);
    rutasDibujadas.push(linea);
    mapa.fitBounds(linea.getBounds(), { padding: [30, 30] });

    document.getElementById('estadoRutas').textContent = rutas.length > 1
        ? `Ruta ${indice + 1} en verde; ${rutas.length - 1} alternativa(s) en azul.`
        : `Ruta ${indice + 1} en verde (OSRM no devolvió alternativas).`;

    mostrarInstrucciones(rutaSeleccionada);
}

function mostrarInstrucciones(ruta) {
    const contenedor = document.getElementById('resultadosRutas');
    const previo = contenedor.querySelector('.instrucciones');
    if (previo) {
        previo.remove();
    }
    if (!ruta.legs || ruta.legs.length === 0) {
        return;
    }

    const instrucciones = document.createElement('details');
    instrucciones.className = 'instrucciones';
    instrucciones.open = previo?.open ?? false;

    const titulo = document.createElement('summary');
    titulo.textContent = 'Instrucciones del recorrido';
    instrucciones.appendChild(titulo);

    ruta.legs.forEach((tramo, indice) => {
        if (ruta.legs.length > 1) {
            const subtitulo = document.createElement('h5');
            subtitulo.textContent = `Tramo ${indice + 1}`;
            instrucciones.appendChild(subtitulo);
        }

        const lista = document.createElement('ol');
        tramo.steps.forEach((paso) => {
            const fila = document.createElement('li');
            fila.textContent = describirManiobra(paso);
            if (paso.distance > 0 && paso.maneuver?.type !== 'arrive') {
                fila.textContent += ' ';
                const distancia = document.createElement('span');
                distancia.className = 'distancia-paso';
                distancia.textContent = paso.distance < 1000
                    ? `${Math.max(1, Math.round(paso.distance))} m`
                    : `${(paso.distance / 1000).toLocaleString('es-EC', { maximumFractionDigits: 2 })} km`;
                fila.appendChild(distancia);
            }
            lista.appendChild(fila);
        });
        instrucciones.appendChild(lista);
    });

    contenedor.appendChild(instrucciones);
}

function describirManiobra({ maneuver: maniobra, name }) {
    const { type, modifier, exit } = maniobra ?? {};
    const via = name?.trim();
    const porVia = ` por ${via || 'la vía'}`;
    const haciaVia = via ? ` hacia ${via}` : '';
    const lado = modifier?.endsWith('left') ? ' a la izquierda'
        : modifier?.endsWith('right') ? ' a la derecha' : '';
    const giro = modifier === 'uturn' ? 'Da la vuelta en U'
        : modifier === 'straight' ? 'Sigue recto'
        : modifier?.startsWith('slight ') ? `Gira ligeramente${lado}`
        : modifier?.startsWith('sharp ') ? `Haz un giro cerrado${lado}`
        : `Gira${lado}`;

    switch (type) {
        case 'depart': return `Inicia el recorrido${porVia}`;
        case 'arrive': return `Llegaste a tu destino${via ? ` en ${via}` : ''}`;
        case 'new name': return `Sigue${porVia}`;
        case 'continue': return lado || modifier === 'uturn' ? `${giro}${porVia}` : `Sigue${porVia}`;
        case 'merge': return `Incorpórate${lado} a ${via || 'la vía'}`;
        case 'ramp':
        case 'on ramp': return `Toma la rampa de entrada${lado}${haciaVia}`;
        case 'off ramp': return `Toma la salida${lado}${haciaVia}`;
        case 'fork': return `En la bifurcación, ${lado ? `mantente${lado}` : 'sigue por el ramal de frente'}${haciaVia}`;
        case 'roundabout':
        case 'rotary': return exit ? `En la rotonda, toma la salida ${exit}${haciaVia}` : `Entra en la rotonda${haciaVia}`;
        case 'exit roundabout':
        case 'exit rotary': return `Sal de la rotonda${haciaVia}`;
        case 'roundabout turn': return `En la rotonda, ${giro.toLowerCase()}${haciaVia}`;
        case 'notification':
        case 'use lane':
        case undefined: return `Sigue${porVia}`;
        default: return `${giro}${haciaVia}`;
    }
}

function limpiarRutas() {
    rutasDibujadas.forEach((linea) => mapa.removeLayer(linea));
    rutasDibujadas = [];
}

function invalidarRutas() {
    consultaRutas++;
    limpiarRutas();
    rutasDisponibles = [];
    rutaSeleccionada = null;
    document.getElementById('resultadosRutas').textContent = '';
    document.getElementById('estadoRutas').textContent = 'Las rutas aparecerán aquí al calcular el recorrido.';
}
