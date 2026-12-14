using System.Globalization;
using EurekaBank.Cliente.Mapa;
using EurekaBank.Cliente.Modelos;

namespace EurekaBank.ClienteMovil;

/// <summary>Pantallas Mashup: perfil, comprobante, administración QR, lectura de QR con la cámara y mapa de agencias.</summary>
public partial class MainPage
{
    private IReadOnlyList<AgenciaDto> _agencias = [];

    // Cobro con QR dinámico: el importe lo fija el comercio en el servidor; se muestra y se bloquea antes de confirmar.
    private async void TokenQrEntry_TextChanged(object? sender, TextChangedEventArgs e)
    {
        ImporteQrEntry.IsEnabled = true;
        var codigo = e.NewTextValue?.Trim() ?? "";
        if (!SolicitudPagoDto.EsTokenSolicitud(codigo)) return;
        try
        {
            var s = await _controlador.ResolverSolicitudPagoAsync(codigo);
            if ((TokenQrEntry.Text?.Trim() ?? "") != codigo) return; // el usuario ya cambió el código
            ImporteQrEntry.Text = s.Importe.ToString("0.00", CultureInfo.InvariantCulture);
            ImporteQrEntry.IsEnabled = false;
            var cobro = $"{s.Establecimiento} cobra {s.Moneda} {ImporteQrEntry.Text}";
            if (s.Pagada) Avisos.Error(MensajePagosQr, $"{cobro}: este cobro ya fue pagado.");
            else if (!s.Vigente) Avisos.Error(MensajePagosQr, $"{cobro}: el código venció. Pida al comercio uno nuevo.");
            else Avisos.Info(MensajePagosQr, $"{cobro}. Vence {s.Expira.Replace('T', ' ')}.");
        }
        catch (Exception ex) { Avisos.Error(MensajePagosQr, ex); }
    }

    private static readonly Color ColorTexto = Color.FromArgb("#211933");
    private static readonly Color ColorMuted = Color.FromArgb("#655D74");
    private static readonly Color ColorAcento = Color.FromArgb("#5C35B2");

    /// <summary>Fila etiqueta/valor como el detalle del cliente web.</summary>
    private static View Dato(string etiqueta, string? valor) => new VerticalStackLayout
    {
        Spacing = 1,
        Children =
        {
            new Label { Text = etiqueta, FontSize = 12, TextColor = ColorMuted },
            new Label { Text = string.IsNullOrWhiteSpace(valor) ? "No registrado" : valor, FontSize = 15, FontAttributes = FontAttributes.Bold, TextColor = ColorTexto, LineBreakMode = LineBreakMode.WordWrap }
        }
    };

    private async void IrAPerfil_Clicked(object? sender, EventArgs e)
    {
        OcultarTodosLosPaneles();
        TituloSeccion.Text = "Mi perfil";
        DetalleSeccion.Text = "Datos del titular registrados en EurekaBank.";
        ContenedorPerfil.Children.Clear();
        PanelPerfil.IsVisible = true;
        try
        {
            var p = await _controlador.ObtenerPerfilAsync();
            foreach (var (etiqueta, valor) in new[]
            {
                ("Código de cliente", p.CodigoCliente), ("Nombre completo", p.Nombre), ("Identificación (DNI)", p.Identificacion),
                ("Ciudad", p.Ciudad), ("Dirección", p.Direccion), ("Teléfono", p.Telefono), ("Correo electrónico", p.Correo),
                ("Usuario de acceso", p.Usuario), ("Rol", p.EsAdmin ? "Administrador" : "Cliente")
            })
                ContenedorPerfil.Children.Add(Dato(etiqueta, valor));
            BtnAdminQr.IsVisible = p.EsAdmin;
        }
        catch (Exception ex) { Avisos.Error(MensajeGlobal, ex); }
    }

    private async Task MostrarComprobanteAsync(string referencia)
    {
        try
        {
            var c = await _controlador.ObtenerComprobanteQrAsync(referencia);
            OcultarTodosLosPaneles();
            TituloSeccion.Text = "Comprobante de pago QR";
            DetalleSeccion.Text = "EurekaBank · Banca digital";
            ContenedorComprobante.Children.Clear();
            ContenedorComprobante.Children.Add(new Label { Text = $"{c.Importe:N2} {c.Moneda}", FontSize = 30, FontAttributes = FontAttributes.Bold, TextColor = ColorAcento, HorizontalOptions = LayoutOptions.Center });
            ContenedorComprobante.Children.Add(new Label { Text = c.Estado, FontAttributes = FontAttributes.Bold, TextColor = c.Estado == "PAGADO" ? Color.FromArgb("#1E7A4D") : Color.FromArgb("#A33445"), HorizontalOptions = LayoutOptions.Center });
            var fecha = DateTime.TryParse(c.Fecha, CultureInfo.InvariantCulture, out var f) ? f.ToString("dd/MM/yyyy HH:mm") : c.Fecha;
            foreach (var (etiqueta, valor) in new[]
            {
                ("Referencia", c.Referencia), ("Fecha", fecha), ("Comercio", c.Establecimiento), ("RUC", c.Ruc),
                ("Cuenta de origen", c.CuentaOrigen), ("Cuenta del comercio", c.CuentaDestino)
            })
                ContenedorComprobante.Children.Add(Dato(etiqueta, valor));
            PanelComprobante.IsVisible = true;
        }
        catch (Exception ex) { Avisos.Error(MensajePagosQr, ex); }
    }

    // Escaneo en vivo: el QR se decodifica en el teléfono, sin enviar foto al servidor.
    private async void EscanearQrEnVivo_Clicked(object? sender, EventArgs e)
    {
        if (await Permissions.RequestAsync<Permissions.Camera>() != PermissionStatus.Granted)
        {
            Avisos.Error(MensajePagosQr, "Se necesita permiso de cámara para escanear el QR. Actívelo en los ajustes del teléfono.");
            return;
        }
        try
        {
            var texto = await EscaneoQrPage.EscanearAsync(Navigation);
            if (texto is null) return;
            var codigo = EscaneoQrPage.ExtraerToken(texto);
            if (string.IsNullOrWhiteSpace(codigo)) return;
            Avisos.Exito(MensajePagosQr, "Código QR leído. Revise el importe y pulse Pagar.");
            TokenQrEntry.Text = codigo;
            await ActualizarVistaQrAsync(codigo, null);
        }
        catch (Exception ex) { Avisos.Error(MensajePagosQr, ex); }
    }

    // RF13: la foto (cámara o galería) se envía al servidor, que decodifica el QR.
    private async void ElegirImagenQr_Clicked(object? sender, EventArgs e) =>
        await LeerQrAsync(async () =>
        {
            var opciones = OpcionesFoto();
            opciones.SelectionLimit = 1;
            return (await MediaPicker.Default.PickPhotosAsync(opciones))?.FirstOrDefault();
        });

    // Reduce la foto para que el envío sea liviano (el servidor acepta hasta 5 MB).
    private static MediaPickerOptions OpcionesFoto() => new()
    {
        Title = "Código QR del comercio", MaximumWidth = 1280, MaximumHeight = 1280, CompressionQuality = 85, RotateImage = true
    };

    private async Task LeerQrAsync(Func<Task<FileResult?>> obtenerFoto)
    {
        try
        {
            var foto = await obtenerFoto();
            if (foto is null) return;
            Avisos.Info(MensajePagosQr, "Leyendo el código QR en el servidor…");
            var revision = ++_revisionVistaQr;
            using var flujo = await foto.OpenReadAsync();
            using var memoria = new MemoryStream();
            await flujo.CopyToAsync(memoria);
            var bytes = memoria.ToArray();
            var lectura = await _controlador.LeerQrAsync(bytes);
            var codigo = lectura.TokenQr;
            if (revision != _revisionVistaQr || !PanelPagosQr.IsVisible || string.IsNullOrWhiteSpace(codigo)) return;
            Avisos.Exito(MensajePagosQr, "Código QR leído. Revise el importe y pulse Pagar.");
            TokenQrEntry.Text = codigo;
            await ActualizarVistaQrAsync(codigo, lectura.Establecimiento.Nombre, bytes);
        }
        catch (Exception ex) { Avisos.Error(MensajePagosQr, ex); }
    }

    private async void IrAAdminQr_Clicked(object? sender, EventArgs e)
    {
        if (!_controlador.EsAdmin) return;
        OcultarTodosLosPaneles();
        TituloSeccion.Text = "Comercios y QR";
        DetalleSeccion.Text = "Administración: registre comercios y emita sus códigos QR.";
        MensajeAdminQr.Text = "";
        PanelAdminQr.IsVisible = true;
        await CargarCodigosQrAsync();
    }

    private async Task CargarCodigosQrAsync()
    {
        ContenedorCodigosQr.Children.Clear();
        try
        {
            var codigos = await _controlador.ListarCodigosQrAsync();
            foreach (var q in codigos)
            {
                var info = new VerticalStackLayout { Spacing = 2 };
                info.Children.Add(new Label { Text = $"{q.Establecimiento} · QR {q.IdQr}", FontAttributes = FontAttributes.Bold, TextColor = ColorTexto });
                info.Children.Add(new Label { Text = q.TokenQr, FontSize = 11, TextColor = ColorMuted });
                info.Children.Add(new Label { Text = $"{q.Estado} · {q.Creacion.Replace('T', ' ')}", FontSize = 12, TextColor = q.Estado == "ACTIVO" ? Color.FromArgb("#1E7A4D") : ColorMuted });
                var fila = new Grid { ColumnDefinitions = { new ColumnDefinition(GridLength.Auto), new ColumnDefinition(GridLength.Star) }, ColumnSpacing = 10 };
                if (q.Estado == "ACTIVO")
                {
                    var bytes = Convert.FromBase64String(await _controlador.GenerarQrBase64Async(q.TokenQr));
                    fila.Add(new Image { Source = ImageSource.FromStream(() => new MemoryStream(bytes)), WidthRequest = 110, HeightRequest = 110 });
                    var emitir = new Button { Text = "Emitir nuevo QR", Style = (Style)Application.Current!.Resources["BotonSecundario"], Margin = new Thickness(0, 4, 0, 0) };
                    var idComercio = q.IdEstablecimiento;
                    emitir.Clicked += async (_, _) =>
                    {
                        try
                        {
                            var nuevo = await _controlador.EmitirCodigoQrAsync(idComercio);
                            Avisos.Exito(MensajeAdminQr, $"Nuevo QR emitido para {nuevo.Establecimiento}. El anterior quedó INACTIVO.");
                            await CargarCodigosQrAsync();
                        }
                        catch (Exception ex) { Avisos.Error(MensajeAdminQr, ex); }
                    };
                    info.Children.Add(emitir);
                    var descargar = new Button { Text = "Descargar QR", Style = (Style)Application.Current!.Resources["BotonSecundario"] };
                    var archivo = ArchivoQr.Nombre(q.Establecimiento, q.TokenQr);
                    descargar.Clicked += async (_, _) => Avisos.Info(MensajeAdminQr, await GaleriaQr.GuardarAsync(bytes, archivo));
                    info.Children.Add(descargar);
                }
                fila.Add(info, 1);
                ContenedorCodigosQr.Children.Add(new Border { Style = (Style)Application.Current!.Resources["Tarjeta"], Content = fila });
            }
        }
        catch (Exception ex) { Avisos.Error(MensajeAdminQr, ex); }
    }

    private async void RegistrarComercio_Clicked(object? sender, EventArgs e)
    {
        try
        {
            var comercio = await _controlador.RegistrarEstablecimientoAsync(new RegistrarEstablecimientoRequest(
                ComercioNombre.Text?.Trim() ?? "", ComercioRuc.Text?.Trim() ?? "", ComercioDireccion.Text?.Trim() ?? "",
                ComercioTelefono.Text?.Trim(), ComercioCorreo.Text?.Trim(), ComercioCuenta.Text?.Trim() ?? ""));
            foreach (var campo in new[] { ComercioNombre, ComercioRuc, ComercioDireccion, ComercioTelefono, ComercioCorreo, ComercioCuenta })
                campo.Text = "";
            Avisos.Exito(MensajeAdminQr, $"Comercio {comercio.Nombre} registrado con su primer QR activo.");
            await CargarCodigosQrAsync();
        }
        catch (Exception ex) { Avisos.Error(MensajeAdminQr, ex); }
    }

    /// <summary>Carga el mapa del cliente web dentro del panel de agencias (sin ventana modal).</summary>
    private void MostrarMapaAgencias(IReadOnlyList<AgenciaDto> agencias) =>
        MapaAgenciasWebView.Source = new HtmlWebViewSource { Html = MapaAgenciasHtml.Generar(agencias, ubicacionNativa: true, alturaNativa: true) };

    /// <summary>Selecciona la agencia en el mapa embebido, igual que el combo del cliente web.</summary>
    private async Task SeleccionarAgenciaEnMapaAsync(string codigo) =>
        await MapaAgenciasWebView.EvaluateJavaScriptAsync($"document.getElementById('agencia').value='{codigo}';mostrarAgencia();");

    private async void MapaAgenciasWebView_Navigating(object? sender, WebNavigatingEventArgs args)
    {
        if (args.Url.StartsWith(MapaAgenciasHtml.UrlAltura, StringComparison.OrdinalIgnoreCase))
        {
            // La página informa su alto: el WebView crece con su contenido y el scroll lo hace el ScrollView de la pantalla.
            args.Cancel = true;
            var datos = System.Web.HttpUtility.ParseQueryString(new Uri(args.Url).Query);
            if (int.TryParse(datos["h"], out var alto)) MapaAgenciasWebView.HeightRequest = alto;
            if (int.TryParse(datos["mt"], out var arriba) && int.TryParse(datos["mb"], out var abajo)) MauiProgram.ZonaMapa = (arriba, abajo);
            return;
        }
        if (args.Url.StartsWith("https://www.google.com/maps/", StringComparison.OrdinalIgnoreCase))
        {
            // Navegación hasta la agencia: se abre la app de mapas del teléfono, no dentro del WebView.
            args.Cancel = true;
            await Launcher.Default.OpenAsync(args.Url);
            return;
        }
        if (!args.Url.StartsWith(MapaAgenciasHtml.UrlUbicacionNativa, StringComparison.OrdinalIgnoreCase)) return;
        args.Cancel = true;
        await EnviarUbicacionGpsAsync(MapaAgenciasWebView);
    }

    private static async Task EnviarUbicacionGpsAsync(WebView web)
    {
        string script;
        try
        {
            if (await Permissions.RequestAsync<Permissions.LocationWhenInUse>() != PermissionStatus.Granted)
                throw new PermissionException("Permiso de ubicación denegado.");
            var ubicacion = await Geolocation.Default.GetLocationAsync(new GeolocationRequest(GeolocationAccuracy.Medium, TimeSpan.FromSeconds(15)))
                ?? throw new InvalidOperationException("Ubicación no disponible.");
            script = string.Create(CultureInfo.InvariantCulture,
                $"establecerUbicacionCliente({ubicacion.Latitude}, {ubicacion.Longitude}, 'Ubicación GPS obtenida.');");
        }
        catch (Exception)
        {
            script = "document.getElementById('estadoUbicacion').textContent = 'No se pudo obtener la ubicación GPS. Marca un punto en el mapa o ingresa coordenadas.';";
        }
        await web.EvaluateJavaScriptAsync(script);
    }
}
