// Selección de la cuenta activa en el panel de operaciones de EurekaBank.
document.addEventListener('DOMContentLoaded', () => {
    const tarjetas = [...document.querySelectorAll('.account-card[data-account]')];
    if (tarjetas.length === 0) return;

    const banner = document.querySelector('#banner-active-account-text');
    const destinoSelect = document.querySelector('#cuenta-destino');
    const resumenTransferencia = document.querySelector('#resumen-transferencia');

    const cuentas = tarjetas.map(tarjeta => ({
        elemento: tarjeta,
        numero: tarjeta.dataset.account || '',
        moneda: tarjeta.dataset.currency || '',
        nombre: tarjeta.dataset.name || '',
        simbolo: tarjeta.dataset.symbol || '',
        saldo: tarjeta.dataset.balance || ''
    }));

    let cuentaActiva = '';

    const sugerencias = document.querySelector('#cuentas-sugeridas');
    const resumirDestino = () => {
        if (!resumenTransferencia || !destinoSelect) return;
        const destino = destinoSelect.value.trim();
        resumenTransferencia.textContent = !/^[0-9]{8}$/.test(destino)
            ? 'Escribe el número de la cuenta de destino (8 dígitos).'
            : destino === cuentaActiva ? 'La cuenta de destino debe ser distinta de la de origen.'
            : 'Desde ' + cuentaActiva + ' hacia ' + destino;
    };

    // El destino se escribe a mano; las cuentas propias de la misma moneda solo se sugieren.
    const poblarDestinos = (origenNumero, origenMoneda) => {
        if (!destinoSelect) return;
        if (sugerencias) {
            sugerencias.replaceChildren(...cuentas
                .filter(cuenta => cuenta.numero && cuenta.numero !== origenNumero && cuenta.moneda === origenMoneda)
                .map(cuenta => new Option(`${cuenta.nombre} · ${cuenta.simbolo} ${cuenta.saldo}`, cuenta.numero)));
        }
        resumirDestino();
    };

    const seleccionarCuenta = cuenta => {
        cuentaActiva = cuenta.numero;

        tarjetas.forEach(tarjeta => {
            const activa = tarjeta === cuenta.elemento;
            tarjeta.classList.toggle('is-selected', activa);
            tarjeta.setAttribute('aria-pressed', String(activa));
            const enlace = tarjeta.querySelector('.account-link-text');
            if (enlace) {
                enlace.textContent = activa ? 'Cuenta seleccionada' : 'Seleccionar cuenta';
            }
        });

        document.querySelectorAll('input.input-active-account').forEach(input => {
            input.value = cuenta.numero;
        });

        document.querySelectorAll('.chip-value-account').forEach(elemento => {
            elemento.textContent = cuenta.numero;
        });

        document.querySelectorAll('.chip-currency-account').forEach(elemento => {
            elemento.textContent = cuenta.moneda + (cuenta.nombre ? ' (' + cuenta.nombre + ')' : '');
        });

        if (banner) {
            banner.textContent = `${cuenta.numero} · ${cuenta.nombre} (${cuenta.simbolo} ${cuenta.saldo})`;
        }

        poblarDestinos(cuenta.numero, cuenta.moneda);
    };

    tarjetas.forEach(tarjeta => {
        const cuenta = cuentas.find(c => c.elemento === tarjeta);
        tarjeta.addEventListener('click', () => seleccionarCuenta(cuenta));
        tarjeta.addEventListener('keydown', evento => {
            if (evento.key === 'Enter' || evento.key === ' ') {
                evento.preventDefault();
                seleccionarCuenta(cuenta);
            }
        });
    });

    if (destinoSelect) destinoSelect.addEventListener('input', resumirDestino);

    const inicial = cuentas.find(cuenta => cuenta.elemento.classList.contains('is-selected')) ?? cuentas[0];
    if (inicial) seleccionarCuenta(inicial);
});
