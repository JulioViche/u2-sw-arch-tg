'use strict';
// Conversión de divisas: el servidor EurekaBank consulta Frankfurter (GET /conversion del cliente web).
document.addEventListener('DOMContentLoaded', () => {
    const formulario = document.querySelector('#form-conversion');
    if (!formulario) return;
    const base = document.querySelector('meta[name="context-path"]')?.content ?? '';
    formulario.addEventListener('submit', async evento => {
        evento.preventDefault();
        const salida = document.querySelector('#resultado-conversion');
        const cuenta = document.querySelector('.account-card.selected');
        salida.textContent = 'Consultando cotización…';
        try {
            if (!cuenta) throw new Error('Seleccione una cuenta');
            const datos = new URLSearchParams({ importe: formulario.elements.importe.value,
                origen: cuenta.dataset.currency, destino: formulario.elements.destino.value });
            const r = await fetch(`${base}/conversion?${datos}`, { signal: AbortSignal.timeout(15000) });
            if (!r.ok) throw new Error();
            const c = await r.json();
            salida.textContent = `${Number(c.importeOriginal).toFixed(2)} ${c.monedaOrigen} = ${Number(c.importeConvertido).toFixed(2)} ${c.monedaDestino}` +
                ` · Tasa ${c.tasa} · Fecha ${c.fechaReferencia ?? 'misma moneda'}. Solo informativo.`;
        } catch (_) {
            salida.textContent = 'No se pudo obtener la cotización. Revise la cuenta y las monedas o intente más tarde.';
        }
    });
});
