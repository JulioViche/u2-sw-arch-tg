// Capturas del cliente web Mashup de un taller (Playwright + Chrome, sin interfaz visible).
// Uso: node capturas_web.js <TG2.1|TG2.2|TG2.3|TG2.4> <carpeta de salida>
// Credenciales de prueba del laboratorio (seed): jperez (cliente) y MONSTER (ADMIN). Efecto en datos: un pago QR de 1.10 PEN.
const { chromium } = require(process.env.PLAYWRIGHT || 'playwright');
const path = require('path');

const RUTAS = {
  'TG2.1': { base: 'http://127.0.0.1:11080/eurekabank-soap-java', login: '/login', inicio: '/menu', mov: '/menu#movimientos', dep: null,
    tra: null, conv: '/conversion', ag: '/agencias', qr: '/pagos-qr', perfil: '/perfil', adminQr: '/admin/qr', clientes: '/admin/clientes' },
  'TG2.2': { base: 'http://127.0.0.1:5082/eurekabank-soap-dotnet', login: '/Home/Index', inicio: null, mov: '/Home/Index#movimientos', dep: null,
    tra: null, conv: '/Home/Conversion', ag: '/Home/Agencias', qr: '/Home/PagosQr', perfil: '/Home/Perfil', adminQr: '/Home/AdminQr', clientes: '/Home/Clientes' },
  'TG2.3': { base: 'http://127.0.0.1:11080/eurekabank-rest-java', login: '/login', inicio: '/inicio', mov: '/movimientos', dep: null,
    tra: null, conv: '/conversion', ag: '/agencias', qr: '/pagos-qr', perfil: '/perfil', adminQr: '/admin/qr', clientes: '/admin/clientes' },
  'TG2.4': { base: 'http://127.0.0.1:5090/eurekabank-rest-dotnet', soloAdminClientes: true, clientes: '/Cuenta/Clientes' },
};
const QR = 'a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0';

(async () => {
  const [taller, salida] = process.argv.slice(2);
  const R = RUTAS[taller]; if (!R) throw new Error('Taller desconocido: ' + taller);
  const nav = await chromium.launch({ channel: 'chrome' });
  const ctx = await nav.newContext({ viewport: { width: 1366, height: 900 }, geolocation: { latitude: -0.1807, longitude: -78.4678 }, permissions: ['geolocation'] });
  const p = await ctx.newPage();
  const foto = async (nombre) => { await p.waitForTimeout(400); await p.screenshot({ path: path.join(salida, nombre + '.png'), fullPage: false }); console.log('OK', nombre, p.url()); };
  const ir = async (ruta) => { const r = await p.goto(R.base + ruta); if (r && r.status() >= 400) throw new Error(ruta + ' -> ' + r.status()); };
  const campo = async (sel, valor) => { if (await p.locator(sel).count()) await p.fill(sel, valor); };
  const login = async (u, c) => {
    await ir(R.login || '/');
    const usuario = (await p.locator('#usuario').count()) ? '#usuario' : '#Usuario';
    await p.fill(usuario, u); await p.fill(usuario === '#usuario' ? '#contrasena' : '#Contrasena', c);
    await Promise.all([p.waitForNavigation(), p.click('form button[type=submit]')]);
  };
  const salir = async () => {
    const boton = p.locator('form[action*="salir"] button, form[action*="logout"] button, form[action*="Logout"] button, .logout-link').first();
    await Promise.all([p.waitForNavigation(), boton.click()]);
  };

  if (R.soloAdminClientes) {
    await login('MONSTER', 'MONSTER'); await ir('/Cuenta/Perfil').catch(() => {});
    await ir(R.clientes); await foto('21-AdminClientes'); await nav.close(); return;
  }
  await ir(R.login); await foto('01-InicioSesion');
  await login('jperez', 'Eureka123!');
  if (R.inicio) await ir(R.inicio); await foto('02-MisCuentas');
  await ir(R.mov);
  await p.locator('#movimientos').scrollIntoViewIfNeeded().catch(() => {});
  await p.waitForFunction(() => !document.body.innerText.includes('Cargando movimientos'), null, { timeout: 15000 }).catch(() => {});
  const elegir = p.locator('main form select').first();
  if (await elegir.count()) { await elegir.selectOption({ index: 1 }).catch(() => {}); await p.locator('main form button[type=submit]').first().click().catch(() => {}); await p.waitForLoadState(); }
  await foto('03-Movimientos');
  if (R.dep) { await ir(R.dep); await campo('#importe', '25.00'); await campo('#Importe', '25.00'); await foto('04-DepositoFormulario'); }
  if (R.tra) { await ir(R.tra); await foto('05-TransferenciaFormulario'); }
  await ir(R.conv);
  await campo('#monto', '100'); await campo('#Monto', '100');
  const conv = p.locator('main form button[type=submit]').first();
  if (await conv.count()) { await Promise.all([p.waitForLoadState(), conv.click()]); await p.waitForTimeout(1500); }
  await foto('06-ConversionMonetaria');
  await ir(R.ag); await p.waitForTimeout(1500);
  await p.click('#btnUbicacion').catch(() => {}); await p.waitForTimeout(1500);
  await p.click('#btnRecomendar').catch(() => {}); await p.waitForTimeout(5000);
  await foto('07-AgenciasYRutas');
  await ir(R.qr); await foto('08-PagosQr');
  await p.fill('#tokenQr', QR); await p.dispatchEvent('#tokenQr', 'change'); await p.waitForTimeout(1500);
  await p.selectOption('#cuentaOrigen', '00200002');
  if (await p.locator('#importe').isEditable().catch(() => false)) await p.fill('#importe', '1.10');
  await foto('09-PagoQrFormulario');
  await Promise.all([p.waitForNavigation(), p.click('form[action*="agos"] button[type=submit] >> nth=0')]);
  await foto('10-PagoQrComprobante');
  await ir(R.qr); await p.locator('#historial').scrollIntoViewIfNeeded().catch(() => {}); await foto('11-HistorialPagosQr');
  await ir(R.perfil); await foto('12-MiPerfil');
  await salir(); await foto('13-CerrarSesion');
  await login('MONSTER', 'MONSTER'); await ir(R.perfil);
  await ir(R.adminQr); await foto('14-AdminComerciosYQr');
  await ir(R.clientes); await p.locator('table').last().scrollIntoViewIfNeeded().catch(() => {}); await foto('15-AdminClientes');
  await nav.close();
})().catch((e) => { console.error('ERROR', e.message); process.exit(1); });
