// Funciones compartidas de interfaz para EurekaBank Mashup
document.addEventListener('DOMContentLoaded', () => {
    document.querySelectorAll('[data-submit-on-change]').forEach(select => {
        select.addEventListener('change', () => select.form.requestSubmit());
    });

    const carrusel = document.getElementById('carruselCuentas');
    const controles = document.getElementById('controlesCuentas');
    if (carrusel && controles) {
        const [anterior, siguiente] = controles.querySelectorAll('button');
        const actualizar = () => {
            const limite = carrusel.scrollWidth - carrusel.clientWidth;
            controles.hidden = limite <= 1;
            anterior.disabled = carrusel.scrollLeft <= 1;
            siguiente.disabled = carrusel.scrollLeft >= limite - 1;
        };
        const desplazar = direccion => {
            const paso = carrusel.children[1].offsetLeft - carrusel.children[0].offsetLeft;
            carrusel.scrollBy({ left: direccion * paso });
        };
        anterior.addEventListener('click', () => desplazar(-1));
        siguiente.addEventListener('click', () => desplazar(1));
        carrusel.addEventListener('scroll', actualizar);
        new ResizeObserver(actualizar).observe(carrusel);
        actualizar();
    }

    const menu = document.querySelector('.menu-toggle');
    if (menu) {
        const navegacion = document.getElementById(menu.getAttribute('aria-controls'));
        const setMenu = abierto => {
            menu.setAttribute('aria-expanded', String(abierto));
            menu.setAttribute('aria-label', abierto ? 'Cerrar menú' : 'Abrir menú');
            navegacion.dataset.menuOpen = String(abierto);
        };
        setMenu(false);
        menu.hidden = false;
        menu.addEventListener('click', () => setMenu(menu.getAttribute('aria-expanded') === 'false'));
        document.addEventListener('keydown', event => {
            if (event.key === 'Escape' && menu.offsetWidth && menu.getAttribute('aria-expanded') === 'true') {
                setMenu(false);
                menu.focus();
            }
        });
    }

    const balanceToggle = document.querySelector('[data-balance-toggle]');
    if (balanceToggle) {
        const saldos = document.querySelectorAll('[data-balance]');
        const saldosOcultos = document.querySelectorAll('[data-masked]');
        const estado = document.querySelector('[data-balance-status]');
        const etiqueta = balanceToggle.querySelector('span');
        const icono = balanceToggle.querySelector('use');
        const rutaIconos = icono.getAttribute('href').split('#')[0];
        let ocultos = false;
        balanceToggle.hidden = false;
        balanceToggle.addEventListener('click', () => {
            ocultos = !ocultos;
            saldos.forEach(saldo => { saldo.hidden = ocultos; });
            saldosOcultos.forEach(saldo => { saldo.hidden = !ocultos; });
            etiqueta.textContent = ocultos ? 'Mostrar saldos' : 'Ocultar saldos';
            icono.setAttribute('href', rutaIconos + (ocultos ? '#ojo-cerrado' : '#ojo'));
            estado.textContent = ocultos ? 'Saldos ocultos.' : 'Saldos visibles.';
        });
    }

    const passwordToggle = document.querySelector('[data-password-toggle]');
    if (passwordToggle) {
        const password = document.getElementById(passwordToggle.getAttribute('aria-controls'));
        const icono = passwordToggle.querySelector('use');
        const rutaIconos = icono.getAttribute('href').split('#')[0];
        passwordToggle.hidden = false;
        passwordToggle.addEventListener('click', () => {
            const mostrar = password.type === 'password';
            password.type = mostrar ? 'text' : 'password';
            passwordToggle.setAttribute('aria-label', mostrar ? 'Ocultar contraseña' : 'Mostrar contraseña');
            icono.setAttribute('href', rutaIconos + (mostrar ? '#ojo-cerrado' : '#ojo'));
        });
    }

    const printButton = document.querySelector('[data-print]');
    if (printButton) {
        printButton.hidden = false;
        printButton.addEventListener('click', () => window.print());
    }

});
