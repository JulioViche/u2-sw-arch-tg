const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');

test('rechaza coordenadas vacías y acepta coordenadas válidas', () => {
    const elementos = {
        latManual: { value: '' },
        lngManual: { value: '' },
        estadoUbicacion: { textContent: '' },
        estadoRutas: { textContent: '' },
        resultadosRutas: { textContent: '' }
    };
    const mapa = { setView() { return this; }, on() {}, removeLayer() {} };
    const contexto = {
        window: {},
        document: { addEventListener() {}, getElementById: (id) => elementos[id] },
        L: {
            map: () => mapa,
            tileLayer: () => ({ addTo() {} }),
            marker: () => ({ addTo() { return this; }, bindPopup() { return this; }, openPopup() {} })
        }
    };
    vm.createContext(contexto);
    vm.runInContext(fs.readFileSync('src/main/webapp/js/mapa.js', 'utf8'), contexto);

    contexto.aplicarCoordenadasManuales();
    assert.match(elementos.estadoUbicacion.textContent, /latitud entre/);
    assert.equal(elementos.latManual.value, '');

    elementos.latManual.value = '0';
    contexto.aplicarCoordenadasManuales();
    assert.match(elementos.estadoUbicacion.textContent, /latitud entre/);

    elementos.lngManual.value = '0';
    contexto.aplicarCoordenadasManuales();
    assert.match(elementos.estadoUbicacion.textContent, /ubicación manual/i);

    mensaje = undefined;
    elementos.latManual.value = '-0.180653';
    elementos.lngManual.value = '-78.467834';
    vm.runInContext('rutasDisponibles = [{}]', contexto);
    elementos.resultadosRutas.textContent = 'Ruta anterior';
    contexto.aplicarCoordenadasManuales();
    assert.match(elementos.estadoUbicacion.textContent, /ubicación manual/i);
    assert.equal(vm.runInContext('rutasDisponibles.length', contexto), 0);
    assert.equal(elementos.resultadosRutas.textContent, '');
});

test('consulta agencias con SOAP y añade sus resultados al selector', async () => {
    const opciones = [];
    const marca = { addTo() { return this; }, bindPopup() {}, on() {} };
    const agencia = {
        localName: 'agencia',
        children: Object.entries({
            idAgencia: '1', nombre: 'Agencia Centro', ciudad: 'Quito', latitud: '-0.18', longitud: '-78.46'
        }).map(([localName, textContent]) => ({ localName, textContent }))
    };
    const contexto = {
        window: { EUREKA_BASE_URL: '/EurekaBankMashup' },
        document: {
            addEventListener() {},
            createElement: () => ({}),
            getElementById: () => ({ appendChild: (option) => opciones.push(option) })
        },
        fetch: async (url, { method, headers, body }) => {
            assert.equal(url, '/EurekaBankMashup/soap/eurekabank');
            assert.equal(method, 'POST');
            assert.match(headers['Content-Type'], /^text\/xml/);
            assert.match(body, /<eb:listarAgencias\/>/);
            return { ok: true, text: async () => '<soap-response/>' };
        },
        DOMParser: class {
            parseFromString(body) {
                assert.equal(body, '<soap-response/>');
                return {
                    getElementsByTagNameNS: (namespace, name) => {
                        assert.equal(namespace, 'urn:eurekabank:soap:v1');
                        assert.equal(name, 'listarAgenciasResponse');
                        return [{ children: [agencia] }];
                    }
                };
            }
        },
        L: {
            map: () => ({ setView() { return this; } }),
            tileLayer: () => ({ addTo() {} }),
            marker: () => marca
        }
    };
    vm.createContext(contexto);
    vm.runInContext(fs.readFileSync('src/main/webapp/js/mapa.js', 'utf8'), contexto);
    await contexto.cargarAgencias();
    assert.deepEqual(opciones, [{ value: '1', textContent: 'Agencia Centro - Quito' }]);
});
