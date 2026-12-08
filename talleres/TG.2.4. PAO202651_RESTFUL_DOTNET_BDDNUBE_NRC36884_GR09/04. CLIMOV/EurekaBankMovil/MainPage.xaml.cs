using System.Globalization;
using Microsoft.Maui.Controls.Shapes;

namespace EurekaBankMovil;

public partial class MainPage : ContentPage
{
    private static readonly Color Morado = Color.FromArgb("#5C35B2");
    private static readonly Color Oscuro = Color.FromArgb("#211933");
    private static readonly Color Suave = Color.FromArgb("#F0E9FF");
    private BancoApi? api;
    private bool ocupada;

    public MainPage()
    {
        InitializeComponent();
        BackgroundColor = Color.FromArgb("#F7F5FB");
        MostrarIngreso();
    }

    private void MostrarIngreso()
    {
        var usuario = Campo("Usuario");
        var contrasena = Campo("Contraseña", true);
#if DEBUG
        var servidorInicial = DeviceInfo.Platform == DevicePlatform.Android
            ? "http://10.0.2.2:5081/api/eureka/" : "http://localhost:5081/api/eureka/";
#else
        const string servidorInicial = "";
#endif
        var servidor = Campo("URL de la API");
        servidor.Text = Preferences.Default.Get("servidor", servidorInicial);
        var contenido = new VerticalStackLayout { Padding = 24, Spacing = 14, VerticalOptions = LayoutOptions.Center };
        contenido.Add(Texto("EUREKABANK", 16, Morado, true));
        contenido.Add(Texto("Tu banca, contigo.", 32, Oscuro, true));
        contenido.Add(Texto("Consulta tus cuentas y realiza tus operaciones desde un solo lugar.", 15));
        contenido.Add(Tarjeta(new VerticalStackLayout
        {
            Spacing = 12,
            Children = {
                Texto("Iniciar sesión", 22, Oscuro, true),
                Texto("Usuario", 14, Oscuro, true), usuario,
                Texto("Contraseña", 14, Oscuro, true), contrasena,
                Texto("Servidor REST", 14, Oscuro, true), servidor,
                Boton("Ingresar", async () => {
                    if (string.IsNullOrWhiteSpace(usuario.Text) || string.IsNullOrEmpty(contrasena.Text))
                        throw new ArgumentException("Ingresa tu usuario y contraseña.");
                    var destino = ApiRules.Servidor(servidor.Text);
                    var conexion = new BancoApi(destino);
                    try { await conexion.IniciarSesion(usuario.Text.Trim(), contrasena.Text); }
                    catch { conexion.Dispose(); throw; }
                    contrasena.Text = "";
                    api?.Dispose();
                    api = conexion;
                    Preferences.Default.Set("servidor", destino.AbsoluteUri);
                    await MostrarInicio();
                })
            }
        }));
        contenido.Add(Texto("EurekaBank · Prototipo académico", 12));
        Content = new ScrollView { Content = contenido };
    }

    private VerticalStackLayout Pantalla(string titulo, string descripcion)
    {
        var menu = new HorizontalStackLayout { Spacing = 6, Padding = new Thickness(16, 0) };
        menu.Add(Boton("Inicio", MostrarInicio, true));
        menu.Add(Boton("Cuentas", MostrarCuentas, true));
        menu.Add(Boton("Movimientos", () => MostrarMovimientos(), true));
        menu.Add(Boton("Conversión", MostrarConversion, true));
        menu.Add(Boton("Pagar QR", MostrarQr, true));
        menu.Add(Boton("Pagos", MostrarPagos, true));
        menu.Add(Boton("Agencias", MostrarAgencias, true));
        menu.Add(Boton("Perfil", MostrarPerfil, true));
        if (api?.SesionActual?.Rol == "ADMIN") menu.Add(Boton("Emitir QR", MostrarAdministracionQr, true));
        menu.Add(Boton("Salir", async () => {
            try { await api!.CerrarSesion(); }
            finally { api?.Dispose(); api = null; MostrarIngreso(); }
        }, true));

        var encabezado = new VerticalStackLayout
        {
            BackgroundColor = Colors.White,
            Padding = new Thickness(16, 16, 16, 8),
            Children = { Texto("EUREKABANK", 18, Morado, true), Texto("Banca móvil", 12) }
        };
        var cuerpo = new VerticalStackLayout { Padding = 18, Spacing = 14 };
        cuerpo.Add(Texto(titulo, 26, Oscuro, true));
        cuerpo.Add(Texto(descripcion, 14));
        var raiz = new Grid { RowDefinitions = { new RowDefinition(GridLength.Auto), new RowDefinition(GridLength.Auto), new RowDefinition(GridLength.Star) } };
        raiz.Add(encabezado, 0, 0);
        raiz.Add(new ScrollView { Orientation = ScrollOrientation.Horizontal, Content = menu, BackgroundColor = Colors.White }, 0, 1);
        raiz.Add(new ScrollView { Content = cuerpo }, 0, 2);
        Content = raiz;
        return cuerpo;
    }

    private async Task MostrarInicio()
    {
        var cuentas = await api!.Obtener<List<Cuenta>>("cuentas");
        var cuerpo = Pantalla($"Hola, {api.SesionActual!.Nombre}", "Consulta tus saldos y accede a tus operaciones.");
        cuerpo.Add(Tarjeta(new VerticalStackLayout { Spacing = 10, Children = {
            Texto("Paga con QR", 22, Oscuro, true), Texto("Fotografía el código del comercio o ingrésalo manualmente."),
            Boton("Iniciar pago QR", MostrarQr)
        } }, Suave));
        cuerpo.Add(Texto("Mis cuentas", 20, Oscuro, true));
        if (cuentas.Count == 0) cuerpo.Add(Texto("Aún no tienes cuentas registradas."));
        foreach (var cuenta in cuentas) cuerpo.Add(TarjetaCuenta(cuenta));
        cuerpo.Add(Boton("Ver todas mis cuentas", MostrarCuentas, true));
        cuerpo.Add(Texto("Accesos rápidos", 20, Oscuro, true));
        cuerpo.Add(Boton("Movimientos y transferencias", () => MostrarMovimientos(), true));
        cuerpo.Add(Boton("Convertir moneda", MostrarConversion, true));
        cuerpo.Add(Boton("Historial de pagos QR", MostrarPagos, true));
    }

    private View TarjetaCuenta(Cuenta cuenta)
    {
        return Tarjeta(new VerticalStackLayout { Spacing = 5, Children = {
            Texto($"{cuenta.Tipo} · {cuenta.Estado}", 12, Morado, true),
            Texto(cuenta.NumeroCuenta, 16, Oscuro, true),
            Texto($"{cuenta.Moneda} {cuenta.Saldo:N2}", 25, Oscuro, true),
            Boton("Ver movimientos", () => MostrarMovimientos(cuenta.IdCuenta), true)
        } });
    }

    private async Task MostrarCuentas()
    {
        var cuentas = await api!.Obtener<List<Cuenta>>("cuentas");
        var cuerpo = Pantalla("Mis cuentas", "Consulta y administra tus cuentas de EurekaBank.");
        foreach (var cuenta in cuentas)
        {
            cuerpo.Add(TarjetaCuenta(cuenta));
            if (cuenta.Estado == "INACTIVA")
                cuerpo.Add(Boton("Activar " + cuenta.NumeroCuenta, async () => {
                    await api.Publicar<RespuestaMensaje>($"cuentas/{cuenta.IdCuenta}/activacion", new { });
                    await MostrarCuentas();
                }, true));
            if (cuenta.Estado != "CERRADA" && cuenta.Tipo != "COMERCIAL")
                cuerpo.Add(Boton("Cerrar " + cuenta.NumeroCuenta, async () => {
                    if (!await DisplayAlertAsync("Cerrar cuenta", $"¿Cerrar la cuenta {cuenta.NumeroCuenta}? Debe tener saldo cero.", "Cerrar cuenta", "Cancelar")) return;
                    await api.Publicar<RespuestaMensaje>($"cuentas/{cuenta.IdCuenta}/cierre", new { });
                    await MostrarCuentas();
                }, true));
        }
        var tipo = Selector("Tipo de cuenta", new[] { "AHORROS", "CORRIENTE" });
        string? claveRegistro = null;
        cuerpo.Add(Tarjeta(new VerticalStackLayout { Spacing = 10, Children = {
            Texto("Abrir una cuenta", 18, Oscuro, true), tipo,
            Boton("Registrar cuenta", async () => {
                claveRegistro ??= (await api.Publicar<ClaveRegistro>("cuentas/preparar", new { })).Clave;
                if (!await DisplayAlertAsync("Registrar cuenta", $"¿Crear una cuenta de {tipo.SelectedItem}?", "Crear", "Cancelar")) return;
                tipo.IsEnabled = false;
                await api.Publicar<RespuestaMensaje>("cuentas", new { tipo = tipo.SelectedItem!.ToString(), clave = claveRegistro });
                await MostrarCuentas();
            })
        } }));
    }

    private async Task MostrarMovimientos(string? seleccionada = null)
    {
        var cuentas = await api!.Obtener<List<Cuenta>>("cuentas");
        var cuerpo = Pantalla("Movimientos", "Consulta el historial y realiza tus operaciones.");
        if (cuentas.Count == 0) { cuerpo.Add(Texto("No tienes cuentas disponibles.")); return; }
        var selector = SelectorCuentas(cuentas, seleccionada);
        var lista = new VerticalStackLayout { Spacing = 8 };
        async Task Cargar()
        {
            lista.Clear();
            var cuenta = cuentas[selector.SelectedIndex];
            var movimientos = await api.Obtener<List<Movimiento>>($"cuentas/{cuenta.IdCuenta}/movimientos");
            if (movimientos.Count == 0) lista.Add(Texto("Todavía no hay movimientos."));
            foreach (var m in movimientos)
                lista.Add(Tarjeta(new VerticalStackLayout { Spacing = 4, Children = {
                    Texto($"{m.Tipo} · {m.Valor:N2} {cuenta.Moneda}", 16, Oscuro, true),
                    Texto(m.Descripcion ?? ""), Texto($"{m.Fecha} · Saldo: {m.SaldoResultante:N2}", 12)
                } }));
        }
        selector.SelectedIndexChanged += async (_, _) => {
            if (selector.SelectedIndex < 0) return;
            try { await Cargar(); } catch (Exception e) { await Error(e); }
        };
        cuerpo.Add(selector);
        cuerpo.Add(Boton("Registrar operación", () => MostrarOperacion(cuentas, cuentas[selector.SelectedIndex].IdCuenta)));
        cuerpo.Add(Texto("Historial", 20, Oscuro, true));
        cuerpo.Add(lista);
        await Cargar();
    }

    private Task MostrarOperacion(List<Cuenta> todas, string seleccionada)
    {
        var cuentas = todas.Where(c => c.Estado == "ACTIVA").ToList();
        var cuerpo = Pantalla("Nueva operación", "Revisa la cuenta y el importe antes de confirmar.");
        if (cuentas.Count == 0) { cuerpo.Add(Texto("Necesitas una cuenta activa.")); return Task.CompletedTask; }
        var cuenta = SelectorCuentas(cuentas, seleccionada);
        var tipo = Selector("Operación", new[] { "Depósito", "Retiro", "Transferencia" });
        var importe = Campo("Importe", teclado: Keyboard.Numeric);
        var descripcion = Campo("Descripción (opcional)");
        var destino = Campo("Número de cuenta destino");
        bool resultadoIncierto = false;
        destino.IsVisible = false;
        tipo.SelectedIndexChanged += (_, _) => { destino.IsVisible = tipo.SelectedIndex == 2; descripcion.IsVisible = tipo.SelectedIndex != 2; };
        cuerpo.Add(Tarjeta(new VerticalStackLayout { Spacing = 10, Children = {
            Texto("Cuenta de origen", 14, Oscuro, true), cuenta,
            Texto("Tipo de operación", 14, Oscuro, true), tipo,
            Texto("Importe", 14, Oscuro, true), importe, descripcion, destino,
            Boton("Confirmar operación", async () => {
                if (resultadoIncierto) throw new InvalidOperationException("Consulta los movimientos antes de iniciar otra operación.");
                var cantidad = ApiRules.Importe(importe.Text);
                var seleccion = cuentas[cuenta.SelectedIndex];
                var ruta = tipo.SelectedIndex switch { 0 => "depositos", 1 => "retiros", _ => "transferencias" };
                if (ruta == "transferencias" && string.IsNullOrWhiteSpace(destino.Text))
                    throw new ArgumentException("Ingresa la cuenta de destino.");
                if (!await DisplayAlertAsync("Confirmar operación", $"{tipo.SelectedItem}: {cantidad:N2} {seleccion.Moneda} desde {seleccion.NumeroCuenta}.", "Confirmar", "Cancelar")) return;
                try {
                    if (ruta == "transferencias")
                        await api!.Publicar<RespuestaMensaje>($"cuentas/{seleccion.IdCuenta}/{ruta}", new { importe = cantidad, cuentaDestino = destino.Text!.Trim(), claveOperacion = Guid.NewGuid() });
                    else
                        await api!.Publicar<RespuestaMensaje>($"cuentas/{seleccion.IdCuenta}/{ruta}", new { importe = cantidad, descripcion = descripcion.Text });
                } catch (Exception e) when (e is HttpRequestException or TaskCanceledException) {
                    resultadoIncierto = true;
                    throw new InvalidOperationException("No se pudo confirmar el resultado. Consulta los movimientos antes de repetir la operación.");
                }
                await DisplayAlertAsync("Operación registrada", "La operación se completó.", "Aceptar");
                await MostrarMovimientos(seleccion.IdCuenta);
            })
        } }));
        return Task.CompletedTask;
    }

    private Task MostrarConversion()
    {
        var cuerpo = Pantalla("Conversión de moneda", "Consulta el tipo de cambio; no modifica tus saldos.");
        var importe = Campo("Importe", teclado: Keyboard.Numeric);
        var origen = Campo("Moneda de origen (ej. USD)"); origen.Text = "USD";
        var destino = Campo("Moneda de destino (ej. EUR)"); destino.Text = "EUR";
        var resultado = Texto("");
        cuerpo.Add(Tarjeta(new VerticalStackLayout { Spacing = 10, Children = {
            Texto("Importe", 14, Oscuro, true), importe, Texto("De", 14, Oscuro, true), origen,
            Texto("A", 14, Oscuro, true), destino,
            Boton("Consultar conversión", async () => {
                var cantidad = ApiRules.Importe(importe.Text, permitirCero: true);
                string url = $"conversion?importe={cantidad.ToString(CultureInfo.InvariantCulture)}&origen={Uri.EscapeDataString(origen.Text ?? "")}&destino={Uri.EscapeDataString(destino.Text ?? "")}";
                var conversion = await api!.Obtener<Conversion>(url);
                resultado.Text = $"{conversion.ImporteOriginal:N2} {conversion.MonedaOrigen} = {conversion.ImporteConvertido:N2} {conversion.MonedaDestino}\nTasa: {conversion.Tasa} · Fecha: {conversion.FechaReferencia}";
            }), resultado
        } }));
        return Task.CompletedTask;
    }

    private Task MostrarQr()
    {
        var cuerpo = Pantalla("Pagos QR", "Busca el establecimiento, revisa los datos y confirma el pago.");
        var codigo = Campo("Código del establecimiento");
        async Task LeerImagen(bool camara)
        {
            FileResult? foto = camara ? await MediaPicker.Default.CapturePhotoAsync()
                : (await MediaPicker.Default.PickPhotosAsync(new MediaPickerOptions { SelectionLimit = 1 })).FirstOrDefault();
            if (foto == null) return;
            using var stream = await foto.OpenReadAsync();
            codigo.Text = await api!.LeerQr(stream);
        }
        cuerpo.Add(Tarjeta(new VerticalStackLayout { Spacing = 10, Children = {
            Texto("Leer código QR", 18, Oscuro, true), Texto("Toma una foto o selecciona una imagen del QR."),
            Boton("Tomar foto", () => LeerImagen(true), true), Boton("Elegir imagen", () => LeerImagen(false), true),
            Texto("O ingresa el código manualmente", 14, Oscuro, true), codigo,
            Boton("Buscar establecimiento", async () => {
                string token = ApiRules.TokenQr(codigo.Text);
                var pendiente = await api!.Publicar<PagoPendiente>("pagos/consulta", new { token });
                await MostrarConfirmacionQr(token, pendiente);
            })
        } }));
        return Task.CompletedTask;
    }

    private async Task MostrarConfirmacionQr(string token, PagoPendiente pendiente)
    {
        var cuentas = (await api!.Obtener<List<Cuenta>>("cuentas")).Where(c => c.Estado == "ACTIVA").ToList();
        var cuerpo = Pantalla("Confirmar pago", "Verifica el comercio, la cuenta y el importe.");
        if (cuentas.Count == 0) { cuerpo.Add(Texto("Necesitas una cuenta activa para pagar.")); return; }
        var cuenta = SelectorCuentas(cuentas);
        var importe = Campo("Importe", teclado: Keyboard.Numeric);
        cuerpo.Add(Tarjeta(new VerticalStackLayout { Spacing = 10, Children = {
            Texto(pendiente.Comercio.Nombre, 20, Oscuro, true), Texto(pendiente.Comercio.Direccion),
            Texto("Cuenta de origen", 14, Oscuro, true), cuenta, Texto("Importe", 14, Oscuro, true), importe,
            Boton("Confirmar pago", async () => {
                decimal cantidad = ApiRules.Importe(importe.Text);
                var seleccion = cuentas[cuenta.SelectedIndex];
                if (!await DisplayAlertAsync("Confirmar pago", $"¿Pagar {cantidad:N2} {seleccion.Moneda} a {pendiente.Comercio.Nombre}?", "Pagar", "Cancelar")) return;
                cuenta.IsEnabled = false; importe.IsEnabled = false;
                var pago = await api.Publicar<RespuestaReferencia>("pagos", new { idCuenta = seleccion.IdCuenta, token, importe = cantidad, claveIdempotencia = pendiente.ClaveIdempotencia });
                await DisplayAlertAsync("Pago registrado", $"Referencia: {pago.Referencia}", "Aceptar");
                await MostrarPagos();
            })
        } }));
    }

    private async Task MostrarPagos()
    {
        var pagos = await api!.Obtener<List<Pago>>("pagos");
        var cuerpo = Pantalla("Historial de pagos", "Consulta tus comprobantes y el estado de cada pago.");
        if (pagos.Count == 0) cuerpo.Add(Texto("Todavía no hay pagos registrados."));
        foreach (var pago in pagos)
        {
            var detalle = new VerticalStackLayout { Spacing = 6, Children = {
                Texto(pago.Comercio.Nombre, 18, Oscuro, true), Texto($"{pago.Moneda} {pago.Importe:N2} · {pago.Estado}", 16, Morado, true),
                Texto($"Referencia: {pago.Referencia}"), Texto($"Cuenta: {pago.NumeroCuenta}\nFecha: {pago.FechaPago}", 12)
            } };
            if (pago.Estado == "CONFIRMADO") detalle.Add(Boton("Anular pago", async () => {
                if (!await DisplayAlertAsync("Anular pago", $"¿Anular el pago {pago.Referencia}?", "Anular pago", "Cancelar")) return;
                await api.Publicar<RespuestaMensaje>($"pagos/{Uri.EscapeDataString(pago.Referencia)}/anulacion", new { });
                await MostrarPagos();
            }, true));
            cuerpo.Add(Tarjeta(detalle));
        }
    }

    private async Task MostrarAgencias()
    {
        var agencias = await api!.Obtener<List<Agencia>>("agencias");
        var cuerpo = Pantalla("Agencias y rutas", "Encuentra una agencia, usa tu ubicación y compara rutas.");
        if (agencias.Count == 0) { cuerpo.Add(Texto("No hay agencias disponibles.")); return; }
        var selector = Selector("Agencia", agencias.Select(a => $"{a.Nombre} · {a.Ciudad}").ToArray());
        var informacion = Texto("");
        var estado = Texto("Ubicación: usa GPS o coordenadas manuales.");
        var latManual = Campo("Latitud (ej. -0.3126)", teclado: Keyboard.Numeric);
        var lonManual = Campo("Longitud (ej. -78.4458)", teclado: Keyboard.Numeric);
        var mapa = new WebView { HeightRequest = 360 };
        double? miLat = null, miLon = null;

        void Actualizar()
        {
            if (selector.SelectedIndex < 0) return;
            var a = agencias[selector.SelectedIndex];
            informacion.Text = $"{a.Direccion}\n{a.Ciudad}{(string.IsNullOrWhiteSpace(a.Provincia) ? "" : ", " + a.Provincia)}\nTel: {a.Telefono}\nHorario: {a.Horario}\nServicios: {a.Servicios}";
            mapa.Source = new HtmlWebViewSource { Html = HtmlMapaAgencias(agencias, a.IdAgencia, miLat, miLon) };
        }

        async Task UsarGps()
        {
            try
            {
                var estadoPermiso = await Permissions.CheckStatusAsync<Permissions.LocationWhenInUse>();
                if (estadoPermiso != PermissionStatus.Granted)
                    estadoPermiso = await Permissions.RequestAsync<Permissions.LocationWhenInUse>();
                if (estadoPermiso != PermissionStatus.Granted)
                {
                    miLat = -0.3126; miLon = -78.4458;
                    estado.Text = "Permiso GPS denegado. Se usó ubicación de referencia ESPE (-0.3126, -78.4458).";
                    Actualizar();
                    return;
                }
                var loc = await Geolocation.Default.GetLocationAsync(new GeolocationRequest(GeolocationAccuracy.Medium, TimeSpan.FromSeconds(10)));
                if (loc == null) throw new InvalidOperationException("No se pudo obtener ubicación.");
                miLat = loc.Latitude; miLon = loc.Longitude;
                estado.Text = $"Ubicación actual: {miLat:F6}, {miLon:F6}";
                Actualizar();
            }
            catch (Exception ex)
            {
                miLat = -0.3126; miLon = -78.4458;
                estado.Text = $"No se pudo usar GPS ({ex.Message}). Se usó ESPE (-0.3126, -78.4458).";
                Actualizar();
            }
        }

        selector.SelectedIndexChanged += (_, _) => { if (selector.SelectedIndex >= 0) Actualizar(); };
        cuerpo.Add(selector);
        cuerpo.Add(informacion);
        cuerpo.Add(Tarjeta(new VerticalStackLayout { Spacing = 8, Children = {
            Texto("Tu ubicación", 16, Oscuro, true), estado,
            Boton("Usar mi GPS", UsarGps, true),
            Texto("O ingresa coordenadas manuales", 12), latManual, lonManual,
            Boton("Aplicar coordenadas", async () => {
                if (!double.TryParse((latManual.Text ?? "").Replace(',', '.'), NumberStyles.Float, CultureInfo.InvariantCulture, out var la) || la < -90 || la > 90 ||
                    !double.TryParse((lonManual.Text ?? "").Replace(',', '.'), NumberStyles.Float, CultureInfo.InvariantCulture, out var lo) || lo < -180 || lo > 180)
                    throw new ArgumentException("Ingresa latitud/longitud válidas.");
                miLat = la; miLon = lo; estado.Text = $"Ubicación manual: {miLat:F6}, {miLon:F6}"; Actualizar(); await Task.CompletedTask;
            }, true)
        }}));
        cuerpo.Add(mapa);
        cuerpo.Add(Texto("El mapa muestra agencias y, con tu ubicación, compara rutas OSRM por distancia/tiempo.", 12));
        cuerpo.Add(Boton("Cómo llegar (abrir mapa)", async () => {
            var a = agencias[selector.SelectedIndex];
            await Map.Default.OpenAsync(a.Latitud, a.Longitud, new MapLaunchOptions { Name = a.Nombre, NavigationMode = NavigationMode.Driving });
        }));
        Actualizar();
    }

    private static string HtmlMapaAgencias(List<Agencia> agencias, long seleccionada, double? miLat, double? miLon)
    {
        static string F(double v) => v.ToString("F6", CultureInfo.InvariantCulture);
        var datos = System.Text.Json.JsonSerializer.Serialize(agencias.Select(a => new { id = a.IdAgencia, nombre = a.Nombre, direccion = a.Direccion, ciudad = a.Ciudad, provincia = a.Provincia, telefono = a.Telefono, horario = a.Horario, lat = a.Latitud, lon = a.Longitud }));
        var origen = miLat.HasValue && miLon.HasValue ? $"[{F(miLat.Value)},{F(miLon.Value)}]" : "null";
        return $@"<!DOCTYPE html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'/>
<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>
<style>html,body,#map{{height:100%;margin:0}} .info{{position:absolute;z-index:999;left:8px;right:8px;bottom:8px;background:#fff;padding:8px;border-radius:8px;font:13px sans-serif;max-height:35%;overflow:auto;box-shadow:0 2px 8px rgba(0,0,0,.2)}}</style></head>
<body><div id='map'></div><div id='info' class='info'>Selecciona una agencia. Activa GPS para comparar rutas.</div>
<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>
<script>
const agencias={datos}; const origen={origen}; let sel={seleccionada};
const map=L.map('map'); L.tileLayer('https://{{s}}.tile.openstreetmap.org/{{z}}/{{x}}/{{y}}.png',{{attribution:'© OpenStreetMap'}}).addTo(map);
const grupo=[]; let rutaLine=null; let origenMarker=null;
function esc(s){{return String(s??'').replace(/[&<>""']/g,c=>({{ '&':'&amp;','<':'&lt;','>':'&gt;','""':'&quot;',""'"":'&#39;' }}[c]));}}
agencias.forEach(a=>{{ const m=L.marker([a.lat,a.lon]).addTo(map).bindPopup('<b>'+esc(a.nombre)+'</b><br>'+esc(a.direccion)+'<br>'+esc(a.ciudad||'')+(a.telefono?'<br>Tel: '+esc(a.telefono):'')+(a.horario?'<br>'+esc(a.horario):'')); m.on('click',()=>{{sel=a.id; dibujar();}}); grupo.push([a.lat,a.lon]); }});
if(origen){{ origenMarker=L.marker(origen).addTo(map).bindPopup('Tu ubicación'); grupo.push(origen); }}
map.fitBounds(grupo.length?grupo:[[-0.18,-78.47]]);
async function dibujar(){{
  const a=agencias.find(x=>x.id===sel) || agencias[0]; if(!a) return;
  if(rutaLine){{map.removeLayer(rutaLine); rutaLine=null;}}
  let html='<b>'+esc(a.nombre)+'</b><br>'+esc(a.direccion)+'<br>'+esc(a.ciudad||'')+(a.provincia?' - '+esc(a.provincia):'')+(a.telefono?'<br>Tel: '+esc(a.telefono):'')+(a.horario?'<br>'+esc(a.horario):'');
  if(!origen){{ document.getElementById('info').innerHTML=html+'<br><em>Activa GPS o ingresa coordenadas para ver rutas.</em>'; map.setView([a.lat,a.lon],14); return; }}
  document.getElementById('info').innerHTML=html+'<br>Calculando rutas OSRM...';
  try{{
    const url=`https://router.project-osrm.org/route/v1/driving/${{origen[1]}},${{origen[0]}};${{a.lon}},${{a.lat}}?alternatives=true&overview=full&geometries=geojson`;
    const r=await fetch(url); const j=await r.json(); const rutas=(j.routes||[]).slice(0,3);
    if(!rutas.length) throw new Error('sin rutas');
    let mejor=0; rutas.forEach((rt,i)=>{{rt.km=rt.distance/1000; rt.min=rt.duration/60; if(rt.duration<rutas[mejor].duration || (rt.duration===rutas[mejor].duration && rt.distance<rutas[mejor].distance)) mejor=i;}});
    rutaLine=L.geoJSON(rutas[mejor].geometry,{{style:{{color:'#5C35B2',weight:5}}}}).addTo(map);
    rutas.forEach((rt,i)=>{{ if(i!==mejor) L.geoJSON(rt.geometry,{{style:{{color:'#999',weight:3,dashArray:'6 6',opacity:.7}}}}).addTo(map); }});
    map.fitBounds(rutaLine.getBounds(),{{padding:[20,20]}});
    document.getElementById('info').innerHTML=html+'<br><b>Rutas (mejor: menor tiempo/distancia):</b><br>'+rutas.map((rt,i)=>`${{i===mejor?'✅':'•'}} Ruta ${{i+1}}: ${{rt.km.toFixed(2)}} km, ${{Math.round(rt.min)}} min`).join('<br>');
  }}catch(e){{ document.getElementById('info').innerHTML=html+'<br><em>No se pudieron calcular rutas OSRM. Usa “Cómo llegar”.</em>'; map.fitBounds([origen,[a.lat,a.lon]],{{padding:[20,20]}}); }}
}}
dibujar();
</script></body></html>";
    }

    private async Task MostrarPerfil()
    {
        var p = await api!.Obtener<Perfil>("perfil");
        var cuerpo = Pantalla("Mi perfil", "Datos del cliente autenticado.");
        cuerpo.Add(Tarjeta(new VerticalStackLayout { Spacing = 8, Children = {
            Texto(p.Nombre, 20, Oscuro, true), Texto($"Identificación: {p.Identificacion}"),
            Texto($"Correo: {p.Correo}"), Texto($"Teléfono: {p.Telefono}")
        } }));
    }

    private async Task MostrarAdministracionQr()
    {
        var comercios = await api!.Obtener<List<Comercio>>("comercios");
        var codigos = await api.Obtener<List<CodigoQr>>("codigos-qr");
        var cuerpo = Pantalla("Códigos QR", "Emite códigos para los establecimientos activos.");
        if (comercios.Count > 0)
        {
            var comercio = Selector("Establecimiento", comercios.Select(c => c.Nombre).ToArray());
            cuerpo.Add(comercio);
            cuerpo.Add(Boton("Emitir código", async () => {
                await api.Publicar<RespuestaIdQr>("codigos-qr", new { idEstablecimiento = comercios[comercio.SelectedIndex].IdEstablecimiento });
                await MostrarAdministracionQr();
            }));
        }
        foreach (var codigo in codigos)
        {
            var caja = new VerticalStackLayout { Spacing = 6, Children = {
                Texto(codigo.Comercio.Nombre, 17, Oscuro, true), Texto(codigo.Token, 12)
            } };
            caja.Add(Boton("Mostrar QR", async () => {
                var bytes = await api.ImagenQr(codigo.IdQr);
                caja.Add(new Image { Source = ImageSource.FromStream(() => new MemoryStream(bytes)), HeightRequest = 220, Aspect = Aspect.AspectFit });
            }, true));
            cuerpo.Add(Tarjeta(caja));
        }
    }

    private Button Boton(string texto, Func<Task> accion, bool secundario = false)
    {
        var boton = new Button { Text = texto, BackgroundColor = secundario ? Suave : Morado, TextColor = secundario ? Morado : Colors.White,
            CornerRadius = 10, MinimumHeightRequest = 48, FontAttributes = FontAttributes.Bold };
        boton.Clicked += async (_, _) => {
            if (ocupada) return;
            ocupada = true; boton.IsEnabled = false;
            try { await accion(); }
            catch (Exception e) { await Error(e); }
            finally { boton.IsEnabled = true; ocupada = false; }
        };
        return boton;
    }

    private Task Error(Exception e) => DisplayAlertAsync("No se pudo completar", e switch {
        HttpRequestException => "No se pudo conectar. Si estabas realizando una operación, consulta el historial antes de repetirla.",
        TaskCanceledException => "El servidor tardó demasiado. Consulta el historial antes de repetir una operación.",
        ArgumentException or InvalidOperationException => e.Message,
        _ => "Ocurrió un error. Comprueba la conexión e inténtalo de nuevo."
    }, "Aceptar");

    private static Label Texto(string texto, double tamano = 14, Color? color = null, bool negrita = false) => new() {
        Text = texto, FontSize = tamano, TextColor = color ?? Color.FromArgb("#655D74"),
        FontAttributes = negrita ? FontAttributes.Bold : FontAttributes.None
    };

    private static Entry Campo(string placeholder, bool secreto = false, Keyboard? teclado = null) => new() {
        Placeholder = placeholder, IsPassword = secreto, Keyboard = teclado ?? Keyboard.Default,
        TextColor = Oscuro, BackgroundColor = Colors.White, MinimumHeightRequest = 48
    };

    private static Border Tarjeta(View contenido, Color? fondo = null) => new() {
        Content = contenido, Padding = 16, BackgroundColor = fondo ?? Colors.White,
        Stroke = Color.FromArgb("#E7E0EF"), StrokeShape = new RoundRectangle { CornerRadius = 16 }
    };

    private static Picker Selector(string titulo, string[] opciones)
    {
        var picker = new Picker { Title = titulo, ItemsSource = opciones, TextColor = Oscuro, BackgroundColor = Colors.White };
        if (opciones.Length > 0) picker.SelectedIndex = 0;
        return picker;
    }

    private static Picker SelectorCuentas(List<Cuenta> cuentas, string? id = null)
    {
        var picker = Selector("Cuenta", cuentas.Select(c => $"{c.NumeroCuenta} · {c.Tipo} · {c.Moneda} {c.Saldo:N2}").ToArray());
        int indice = cuentas.FindIndex(c => c.IdCuenta == id);
        if (indice >= 0) picker.SelectedIndex = indice;
        return picker;
    }

}

public record ClaveRegistro(string Clave);
public record RespuestaIdQr(long IdQr);
