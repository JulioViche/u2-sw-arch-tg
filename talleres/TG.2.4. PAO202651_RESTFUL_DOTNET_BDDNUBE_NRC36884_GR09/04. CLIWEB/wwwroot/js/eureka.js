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

    const poblarDestinos = (origenNumero, origenMoneda) => {
        if (!destinoSelect) return;
        const seleccionado = destinoSelect.dataset.selected || destinoSelect.value;
        destinoSelect.replaceChildren(new Option('Seleccione cuenta de destino', ''));

        const compatibles = cuentas.filter(cuenta =>
            cuenta.numero && cuenta.numero !== origenNumero && cuenta.moneda === origenMoneda);

        compatibles.forEach(cuenta => {
            const opcion = new Option(
                `${cuenta.numero} · ${cuenta.nombre} (${cuenta.simbolo} ${cuenta.saldo})`,
                cuenta.numero);
            if (cuenta.numero === seleccionado) opcion.selected = true;
            destinoSelect.add(opcion);
        });

        destinoSelect.disabled = destinoSelect.options.length <= 1;

        if (resumenTransferencia) {
            if (destinoSelect.disabled) {
                resumenTransferencia.textContent = 'No tienes otra cuenta activa en la misma moneda.';
            } else if (destinoSelect.value) {
                resumenTransferencia.textContent = 'Desde ' + origenNumero + ' hacia ' + destinoSelect.value;
            } else {
                resumenTransferencia.textContent = 'Elige una cuenta de destino compatible para continuar.';
            }
        }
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

    if (destinoSelect) {
        destinoSelect.addEventListener('change', () => {
            if (resumenTransferencia) {
                resumenTransferencia.textContent = destinoSelect.value
                    ? 'Desde ' + cuentaActiva + ' hacia ' + destinoSelect.value
                    : 'Elige una cuenta de destino compatible para continuar.';
            }
        });
    }

    const inicial = cuentas.find(cuenta => cuenta.elemento.classList.contains('is-selected')) ?? cuentas[0];
    if (inicial) seleccionarCuenta(inicial);
});
