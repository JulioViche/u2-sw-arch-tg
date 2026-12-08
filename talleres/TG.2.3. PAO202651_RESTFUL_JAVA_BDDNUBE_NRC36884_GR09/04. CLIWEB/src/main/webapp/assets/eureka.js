document.addEventListener('DOMContentLoaded', () => {
    const cards = [...document.querySelectorAll('.account-card')];
    if (cards.length === 0) return;

    const emptySelection = document.querySelector('#empty-selection-card');
    const opsContainer = document.querySelector('#operations-container');
    const bannerAccount = document.querySelector('#banner-active-account-text');
    const destinoSelect = document.querySelector('#cuenta-destino');
    const resumenTransferencia = document.querySelector('#resumen-transferencia');
    const cuerpoMovimientos = document.querySelector('#cuerpo-movimientos');
    const lblCuentaMovimientos = document.querySelector('#lbl-cuenta-movimientos');
    const estadoMovimientos = document.querySelector('#estado-movimientos');
    const btnRefrescarDatos = document.querySelector('#btn-refrescar-movimientos');

    const metaContext = document.querySelector('meta[name="context-path"]');
    const contextPath = metaContext ? metaContext.getAttribute('content') : (window.location.pathname.includes('/04. CLIWEB') ? '/04. CLIWEB' : '');

    const accountsData = cards.map(card => ({
        element: card,
        numero: card.dataset.account || '',
        moneda: card.dataset.currency || '',
        nombre: card.dataset.name || '',
        simbolo: card.dataset.symbol || '',
        saldo: card.dataset.balance || ''
    }));

    let activeAccountNum = '';

    const poblarDestinos = (origenNumero, origenMoneda) => {
        if (!destinoSelect) return;
        const currentSelected = destinoSelect.dataset.selected || destinoSelect.value;
        destinoSelect.replaceChildren(new Option('Seleccione cuenta de destino', ''));

        const aptas = accountsData.filter(a => a.numero && a.numero !== origenNumero && a.moneda === origenMoneda);
        aptas.forEach(a => {
            const label = a.numero + ' · ' + (a.nombre || a.moneda) + ' (' + a.simbolo + ' ' + a.saldo + ')';
            const opt = new Option(label, a.numero);
            if (a.numero === currentSelected) {
                opt.selected = true;
            }
            destinoSelect.add(opt);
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

    const cargarMovimientos = (numeroCuenta) => {
        if (!cuerpoMovimientos || !numeroCuenta) return;
        if (lblCuentaMovimientos) lblCuentaMovimientos.textContent = numeroCuenta;
        if (estadoMovimientos) estadoMovimientos.textContent = 'Consultando movimientos a la base de datos...';
        cuerpoMovimientos.innerHTML = '<tr><td colspan="5" style="text-align:center; padding:20px; color:#667b8e;">Cargando movimientos de la cuenta ' + numeroCuenta + '...</td></tr>';

        const url = (contextPath ? contextPath : '') + '/movimientos?cuenta=' + encodeURIComponent(numeroCuenta) + '&format=json';

        fetch(url, { credentials: 'same-origin', headers: { 'Accept': 'application/json' } })
            .then(res => {
                if (!res.ok) throw new Error('Error ' + res.status);
                return res.json();
            })
            .then(movs => {
                if (!Array.isArray(movs) || movs.length === 0) {
                    cuerpoMovimientos.innerHTML = '<tr class="empty-row"><td colspan="5" style="text-align:center; padding:20px; color:#667b8e;">No hay movimientos registrados para esta cuenta.</td></tr>';
                    if (estadoMovimientos) estadoMovimientos.textContent = '0 movimientos registrados.';
                    return;
                }
                let html = '';
                movs.forEach(m => {
                    const badgeClass = (m.accion === 'INGRESO' ? 'badge-in' : 'badge-out');
                    html += '<tr>' +
                        '<td>' + (m.numero != null ? m.numero : '') + '</td>' +
                        '<td>' + (m.fecha != null ? m.fecha : '') + '</td>' +
                        '<td>' + (m.tipo != null ? m.tipo : '') + '</td>' +
                        '<td><span class="badge ' + badgeClass + '">' + (m.accion != null ? m.accion : '') + '</span></td>' +
                        '<td><strong>' + (m.importe != null ? m.importe : '') + '</strong></td>' +
                        '</tr>';
                });
                cuerpoMovimientos.innerHTML = html;
                if (estadoMovimientos) estadoMovimientos.textContent = 'Se cargaron ' + movs.length + ' movimientos en tiempo real.';
            })
            .catch(err => {
                cuerpoMovimientos.innerHTML = '<tr><td colspan="5" style="text-align:center; padding:16px; color:#842d3c;">No se pudieron cargar los movimientos en tiempo real.</td></tr>';
                if (estadoMovimientos) estadoMovimientos.textContent = 'Error al consultar movimientos.';
            });
    };

    const selectAccount = (accData, fetchMovs = true) => {
        activeAccountNum = accData.numero;
        cards.forEach(c => {
            const isMatch = c === accData.element;
            c.classList.toggle('selected', isMatch);
            const pill = c.querySelector('.select-pill');
            if (pill) {
                pill.textContent = isMatch ? '✓ Seleccionada' : 'Seleccionar para operar';
            }
        });

        if (emptySelection) emptySelection.style.display = 'none';
        if (opsContainer) opsContainer.style.display = 'block';

        if (bannerAccount) {
            bannerAccount.textContent = accData.numero + ' · ' + (accData.nombre || accData.moneda) + ' (' + accData.simbolo + ' ' + accData.saldo + ')';
        }

        document.querySelectorAll('input.input-active-account, input.input-active-account-origen').forEach(input => {
            input.value = accData.numero;
        });

        document.querySelectorAll('.chip-value-account').forEach(el => {
            el.textContent = accData.numero;
        });
        document.querySelectorAll('.chip-currency-account').forEach(el => {
            el.textContent = accData.moneda + (accData.nombre ? ' (' + accData.nombre + ')' : '');
        });

        poblarDestinos(accData.numero, accData.moneda);

        if (fetchMovs) {
            cargarMovimientos(accData.numero);
        }
    };

    cards.forEach(card => {
        card.addEventListener('click', () => {
            const acc = accountsData.find(a => a.element === card);
            if (acc) {
                selectAccount(acc, true);
            }
        });
        card.addEventListener('keydown', (e) => {
            if (e.key === 'Enter' || e.key === ' ') {
                e.preventDefault();
                card.click();
            }
        });
    });

    if (destinoSelect) {
        destinoSelect.addEventListener('change', () => {
            if (resumenTransferencia) {
                resumenTransferencia.textContent = destinoSelect.value
                    ? 'Desde ' + activeAccountNum + ' hacia ' + destinoSelect.value
                    : 'Elige una cuenta de destino compatible para continuar.';
            }
        });
    }

    if (btnRefrescarDatos) {
        btnRefrescarDatos.addEventListener('click', () => {
            if (activeAccountNum) {
                window.location.assign((contextPath || '') + '/inicio?cuenta=' + encodeURIComponent(activeAccountNum));
            }
        });
    }

    let preselectedAccount = '';
    const initialInput = document.querySelector('input.input-active-account, input.input-active-account-origen');
    if (initialInput && initialInput.value) {
        preselectedAccount = initialInput.value;
    } else {
        const preCard = cards.find(c => c.classList.contains('selected'));
        if (preCard) preselectedAccount = preCard.dataset.account || '';
    }

    if (!preselectedAccount && accountsData.length > 0) {
        preselectedAccount = accountsData[0].numero;
    }

    if (preselectedAccount) {
        const found = accountsData.find(a => a.numero === preselectedAccount);
        if (found) {
            const hasInitialRows = cuerpoMovimientos && cuerpoMovimientos.querySelectorAll('tr:not(.empty-row)').length > 0;
            selectAccount(found, !hasInitialRows);
            return;
        }
    }

    if (emptySelection) emptySelection.style.display = 'flex';
    if (opsContainer) opsContainer.style.display = 'none';
});
