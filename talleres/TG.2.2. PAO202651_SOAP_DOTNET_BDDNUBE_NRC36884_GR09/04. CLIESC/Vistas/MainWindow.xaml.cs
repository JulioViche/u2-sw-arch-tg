using System.Globalization;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Controls.Primitives;
using System.Windows.Media;
using ec.edu.monster.Controladores;
using ec.edu.monster.Modelos;
using ec.edu.monster.Servicios;

namespace ec.edu.monster.Vistas;

public partial class MainWindow : Window
{
    private readonly EurekaSoapClient _servicio = new();
    private readonly EurekaBankController _controlador;
    private string _usuarioActual = "";
    private Cuenta? _cuentaActiva;

    public MainWindow()
    {
        InitializeComponent();
        _controlador = new EurekaBankController(_servicio);
        Closed += (_, _) => _servicio.Dispose();
        SizeChanged += MainWindow_SizeChanged;
    }

    private void MainWindow_SizeChanged(object sender, SizeChangedEventArgs e)
    {
        if (ListaTarjetasCuentas.ItemsPanel != null)
        {
            var cols = ActualWidth switch
            {
                > 1000 => 3,
                > 740 => 2,
                _ => 1
            };
            if (FindVisualChild<UniformGrid>(ListaTarjetasCuentas) is { } grid)
            {
                grid.Columns = cols;
            }
        }
    }

    private static T? FindVisualChild<T>(DependencyObject parent) where T : DependencyObject
    {
        for (int i = 0; i < VisualTreeHelper.GetChildrenCount(parent); i++)
        {
            var child = VisualTreeHelper.GetChild(parent, i);
            if (child is T typed) return typed;
            if (FindVisualChild<T>(child) is { } descendant) return descendant;
        }
        return null;
    }

    private async void IniciarSesion_Click(object sender, RoutedEventArgs e)
    {
        try
        {
            var u = Usuario.Text.Trim();
            if (!_controlador.SesionActiva && await _controlador.IniciarSesionAsync(u, Contrasena.Password))
            {
                _usuarioActual = u;
                PanelLogin.Visibility = Visibility.Collapsed;
                PanelBanco.Visibility = Visibility.Visible;
                lblUsuarioSesion.Text = $"Sesión de {_usuarioActual}";
                Contrasena.Clear();
                RefrescarCuentas();
                if (_controlador.Cuentas.Count == 0)
                {
                    MostrarMensaje("No hay cuentas activas asignadas.", true);
                }
            }
            else
            {
                MensajeLogin.Text = "Credenciales inválidas.";
            }
        }
        catch (Exception error)
        {
            MensajeLogin.Text = $"No se pudo iniciar sesión: {error.Message}";
        }
    }

    private void RefrescarCuentas(string? cuentaPreferida = null)
    {
        var prevSeleccionada = cuentaPreferida ?? _cuentaActiva?.Numero;

        ListaTarjetasCuentas.ItemsSource = null;
        ListaTarjetasCuentas.ItemsSource = _controlador.Cuentas;
        lblCuentasActivas.Text = $"{_controlador.Cuentas.Count} activas";

        if (!string.IsNullOrEmpty(prevSeleccionada))
        {
            var cuentaASeleccionar = _controlador.Cuentas.FirstOrDefault(c => c.Numero == prevSeleccionada);
            if (cuentaASeleccionar != null)
            {
                ListaTarjetasCuentas.SelectedItem = cuentaASeleccionar;
                return;
            }
        }

        if (_cuentaActiva == null)
        {
            CardVacioSeleccion.Visibility = Visibility.Visible;
            PanelOperacionesContainer.Visibility = Visibility.Collapsed;
        }
    }

    private async void ListaTarjetasCuentas_SelectionChanged(object sender, SelectionChangedEventArgs e)
    {
        if (ListaTarjetasCuentas.SelectedItem is Cuenta cuenta)
        {
            _cuentaActiva = cuenta;
            CardVacioSeleccion.Visibility = Visibility.Collapsed;
            PanelOperacionesContainer.Visibility = Visibility.Visible;

            lblBannerCuentaActiva.Text = $"{cuenta.Numero} · {cuenta.NombreMoneda} ({cuenta.Simbolo} {cuenta.SaldoFormateado})";

            lblChipConsultaCuenta.Text = cuenta.Numero;
            lblChipConsultaMoneda.Text = $"{cuenta.NombreMoneda} ({cuenta.Simbolo})";

            lblChipDepositoCuenta.Text = cuenta.Numero;
            lblChipDepositoMoneda.Text = $"{cuenta.NombreMoneda} ({cuenta.Simbolo})";

            lblChipRetiroCuenta.Text = cuenta.Numero;
            lblChipRetiroMoneda.Text = $"{cuenta.NombreMoneda} ({cuenta.Simbolo})";

            lblChipOrigenCuenta.Text = cuenta.Numero;
            lblChipOrigenMoneda.Text = $"{cuenta.NombreMoneda} ({cuenta.Simbolo})";

            ActualizarCuentasDestino();
            await ConsultarAsync(cuenta.Numero);
        }
        else
        {
            _cuentaActiva = null;
            CardVacioSeleccion.Visibility = Visibility.Visible;
            PanelOperacionesContainer.Visibility = Visibility.Collapsed;
        }
    }

    private void CuentaDestino_SelectionChanged(object sender, SelectionChangedEventArgs e)
    {
        ActualizarResumenTransferencia();
    }

    private void ActualizarCuentasDestino()
    {
        if (_cuentaActiva is null)
        {
            CuentaDestino.ItemsSource = null;
            ResumenTransferencia.Text = "Seleccione una cuenta activa arriba.";
            return;
        }

        var destinos = _controlador.Cuentas
            .Where(c => c.Numero != _cuentaActiva.Numero && c.Moneda == _cuentaActiva.Moneda)
            .ToList();

        CuentaDestino.ItemsSource = destinos;
        CuentaDestino.IsEnabled = destinos.Count > 0;

        if (destinos.Count > 0)
        {
            CuentaDestino.SelectedIndex = 0;
        }
        else
        {
            CuentaDestino.SelectedItem = null;
        }
        ActualizarResumenTransferencia();
    }

    private void ActualizarResumenTransferencia()
    {
        if (_cuentaActiva is null)
        {
            ResumenTransferencia.Text = "Seleccione una cuenta activa arriba.";
        }
        else if (CuentaDestino.ItemsSource is IReadOnlyCollection<Cuenta> { Count: 0 } || !CuentaDestino.IsEnabled)
        {
            ResumenTransferencia.Text = "No tienes otra cuenta activa en la misma moneda.";
        }
        else if (CuentaDestino.SelectedItem is Cuenta destino)
        {
            ResumenTransferencia.Text = $"Desde {_cuentaActiva.Numero} hacia {destino.Numero} ({_cuentaActiva.NombreMoneda})";
        }
        else
        {
            ResumenTransferencia.Text = "Elige una cuenta de destino para continuar.";
        }
    }

    private async void Consultar_Click(object sender, RoutedEventArgs e)
    {
        if (_cuentaActiva is not null)
        {
            await ConsultarAsync(_cuentaActiva.Numero);
        }
    }

    private async Task ConsultarAsync(string? cuenta)
    {
        try
        {
            if (string.IsNullOrWhiteSpace(cuenta))
            {
                MostrarMensaje("Seleccione una cuenta activa para consultar movimientos.", true);
                return;
            }

            await _controlador.ConsultarMovimientosAsync(cuenta);
            var movs = _controlador.Movimientos;
            TablaMovimientos.ItemsSource = movs;
            TituloMovimientos.Text = $"Movimientos de la cuenta {cuenta}";

            var c = _controlador.Cuentas.FirstOrDefault(item => item.Numero == cuenta);
            Saldo.Text = c is not null ? $"Saldo disponible: {c.Simbolo} {c.SaldoFormateado}" : "";
            MostrarMensaje($"Se listaron {movs.Count} movimiento(s) de la cuenta {cuenta}.", false);
        }
        catch (Exception error)
        {
            MostrarMensaje($"Error al consultar movimientos: {error.Message}", true);
        }
    }

    private async void Depositar_Click(object sender, RoutedEventArgs e)
    {
        if (_cuentaActiva is null)
        {
            MostrarMensaje("Seleccione una cuenta para realizar el depósito.", true);
            return;
        }

        if (!ValidarImporte(Importe.Text, out var monto)) return;

        try
        {
            var cuentaTarget = _cuentaActiva.Numero;
            var ok = await _controlador.RegistrarDepositoAsync(cuentaTarget, monto);
            if (ok)
            {
                Importe.Clear();
                MostrarMensaje($"Depósito de {_cuentaActiva.Simbolo} {monto:N2} registrado exitosamente en la cuenta {cuentaTarget}.", false);
                await _controlador.RecargarCuentasAsync();
                RefrescarCuentas(cuentaTarget);
                await ConsultarAsync(cuentaTarget);
            }
            else
            {
                MostrarMensaje("No fue posible registrar el depósito.", true);
            }
        }
        catch (Exception error)
        {
            MostrarMensaje($"Error en depósito: {error.Message}", true);
        }
    }

    private async void Retirar_Click(object sender, RoutedEventArgs e)
    {
        if (_cuentaActiva is null)
        {
            MostrarMensaje("Seleccione una cuenta para realizar el retiro.", true);
            return;
        }

        if (!ValidarImporte(ImporteRetiro.Text, out var monto)) return;

        try
        {
            var cuentaTarget = _cuentaActiva.Numero;
            var ok = await _controlador.RegistrarRetiroAsync(cuentaTarget, monto);
            if (ok)
            {
                ImporteRetiro.Clear();
                MostrarMensaje($"Retiro de {_cuentaActiva.Simbolo} {monto:N2} registrado exitosamente de la cuenta {cuentaTarget}.", false);
                await _controlador.RecargarCuentasAsync();
                RefrescarCuentas(cuentaTarget);
                await ConsultarAsync(cuentaTarget);
            }
            else
            {
                MostrarMensaje("No fue posible registrar el retiro. Verifique saldo disponible.", true);
            }
        }
        catch (Exception error)
        {
            MostrarMensaje($"Error en retiro: {error.Message}", true);
        }
    }

    private async void Transferir_Click(object sender, RoutedEventArgs e)
    {
        if (_cuentaActiva is null)
        {
            MostrarMensaje("Seleccione una cuenta de origen.", true);
            return;
        }

        var cuentaOrigen = _cuentaActiva.Numero;
        var cuentaDestino = CuentaDestino.SelectedValue as string;

        if (string.IsNullOrWhiteSpace(cuentaDestino))
        {
            MostrarMensaje("Seleccione una cuenta de destino.", true);
            return;
        }

        if (cuentaOrigen == cuentaDestino)
        {
            MostrarMensaje("La cuenta de destino debe ser diferente a la de origen.", true);
            return;
        }

        if (!ValidarImporte(ImporteTransferencia.Text, out var monto)) return;

        try
        {
            var ok = await _controlador.TransferirAsync(cuentaOrigen, cuentaDestino, monto);
            if (ok)
            {
                ImporteTransferencia.Clear();
                MostrarMensaje($"Transferencia de {_cuentaActiva.Simbolo} {monto:N2} desde {cuentaOrigen} hacia {cuentaDestino} realizada exitosamente.", false);
                await _controlador.RecargarCuentasAsync();
                RefrescarCuentas(cuentaOrigen);
                await ConsultarAsync(cuentaOrigen);
            }
            else
            {
                MostrarMensaje("Transferencia rechazada. Verifique fondos suficientes o cuentas válidas.", true);
            }
        }
        catch (Exception error)
        {
            MostrarMensaje($"Error en transferencia: {error.Message}", true);
        }
    }

    private bool ValidarImporte(string texto, out decimal monto)
    {
        var clean = (texto ?? "").Trim().Replace(',', '.');
        if (!decimal.TryParse(clean, NumberStyles.Number, CultureInfo.InvariantCulture, out monto) || monto <= 0)
        {
            MostrarMensaje("Ingrese un importe numérico positivo válido.", true);
            return false;
        }
        if (decimal.Round(monto, 2) != monto)
        {
            MostrarMensaje("El importe no puede tener más de 2 decimales.", true);
            return false;
        }
        return true;
    }

    private void MostrarMensaje(string mensaje, bool esError)
    {
        MensajeBanco.Text = mensaje;
        if (esError)
        {
            BannerMensaje.Background = new SolidColorBrush(Color.FromRgb(255, 240, 241));
            BannerMensaje.BorderBrush = new SolidColorBrush(Color.FromRgb(240, 203, 208));
            MensajeBanco.Foreground = new SolidColorBrush(Color.FromRgb(163, 52, 69));
        }
        else
        {
            BannerMensaje.Background = new SolidColorBrush(Color.FromRgb(234, 246, 244));
            BannerMensaje.BorderBrush = new SolidColorBrush(Color.FromRgb(191, 226, 220));
            MensajeBanco.Foreground = new SolidColorBrush(Color.FromRgb(23, 100, 95));
        }
        BannerMensaje.Visibility = Visibility.Visible;
    }

    private async void CerrarSesion_Click(object sender, RoutedEventArgs e)
    {
        await _controlador.CerrarSesionAsync();
        _cuentaActiva = null;
        TablaMovimientos.ItemsSource = null;
        PanelBanco.Visibility = Visibility.Collapsed;
        PanelLogin.Visibility = Visibility.Visible;
        MensajeLogin.Text = "";
        BannerMensaje.Visibility = Visibility.Collapsed;
    }

    private void Conversion_Click(object sender, RoutedEventArgs e)
    {
        var dlg = new Window { Title = "Conversión Monetaria (Frankfurter API)", Width = 440, Height = 330, WindowStartupLocation = WindowStartupLocation.CenterOwner, Owner = this, Background = Brushes.White };
        var panel = new StackPanel { Margin = new Thickness(18) };
        var monedas = new[] { "USD", "EUR", "GBP", "MXN", "COP", "PEN", "BRL", "CHF", "JPY" };
        var cbOrig = new ComboBox { ItemsSource = monedas, SelectedIndex = 0, Margin = new Thickness(0, 4, 0, 10) };
        var cbDest = new ComboBox { ItemsSource = monedas, SelectedIndex = 1, Margin = new Thickness(0, 4, 0, 10) };
        var txtMonto = new TextBox { Text = "100.00", Margin = new Thickness(0, 4, 0, 12), Padding = new Thickness(6) };
        var lblRes = new TextBlock { Text = "Presiona Convertir para consultar la tasa.", TextWrapping = TextWrapping.Wrap, FontWeight = FontWeights.SemiBold, Foreground = new SolidColorBrush(Color.FromRgb(20, 59, 96)), Margin = new Thickness(0, 10, 0, 0) };
        var btn = new Button { Content = "Convertir divisa", Padding = new Thickness(12, 8, 12, 8), Background = new SolidColorBrush(Color.FromRgb(20, 59, 96)), Foreground = Brushes.White, FontWeight = FontWeights.Bold };
        btn.Click += async (_, _) =>
        {
            try
            {
                var monto = decimal.Parse(txtMonto.Text.Trim().Replace(',', '.'), System.Globalization.CultureInfo.InvariantCulture);
                var tc = await _controlador.ConvertirMonedaAsync((string)cbOrig.SelectedItem, (string)cbDest.SelectedItem, monto);
                lblRes.Text = $"{tc.MontoOriginal:N2} {tc.Origen} = {tc.MontoConvertido:N2} {tc.Destino} (Tasa {tc.Tasa} · {tc.Fecha})";
            }
            catch (Exception ex) { MessageBox.Show(dlg, ex.Message, "Error", MessageBoxButton.OK, MessageBoxImage.Error); }
        };
        panel.Children.Add(new TextBlock { Text = "Moneda origen:" }); panel.Children.Add(cbOrig);
        panel.Children.Add(new TextBlock { Text = "Moneda destino:" }); panel.Children.Add(cbDest);
        panel.Children.Add(new TextBlock { Text = "Monto:" }); panel.Children.Add(txtMonto);
        panel.Children.Add(btn); panel.Children.Add(lblRes);
        dlg.Content = panel;
        dlg.ShowDialog();
    }

    private async void PagosQr_Click(object sender, RoutedEventArgs e)
    {
        var dlg = new Window { Title = "Pagos con Código QR", Width = 760, Height = 520, WindowStartupLocation = WindowStartupLocation.CenterOwner, Owner = this, Background = new SolidColorBrush(Color.FromRgb(243, 247, 250)) };
        var root = new DockPanel { Margin = new Thickness(16) };
        var top = new Grid { Margin = new Thickness(0, 0, 0, 12) };
        top.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(1, GridUnitType.Star) });
        top.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });

        var form = new StackPanel { Background = Brushes.White };
        var cbCuentas = new ComboBox { ItemsSource = _controlador.Cuentas.Select(c => c.Numero).ToList(), SelectedItem = _cuentaActiva?.Numero, Margin = new Thickness(0, 4, 0, 8) };
        var txtTokenQr = new TextBox { Margin = new Thickness(0, 4, 0, 8), Padding = new Thickness(6) };
        var txtImporte = new TextBox { Text = "25.00", Margin = new Thickness(0, 4, 0, 8), Padding = new Thickness(6) };
        var imgQr = new Image { Width = 140, Height = 140, Margin = new Thickness(12, 0, 0, 0) };
        var gridPagos = new DataGrid { AutoGenerateColumns = true, IsReadOnly = true };

        async Task CargarAsync()
        {
            var comercios = await _controlador.ListarEstablecimientosAsync();
            if (comercios.Count > 0 && !string.IsNullOrEmpty(comercios[0].TokenQr))
            {
                txtTokenQr.Text = comercios[0].TokenQr;
                var b64 = await _controlador.GenerarQrBase64Async(comercios[0].TokenQr);
                var bmp = new System.Windows.Media.Imaging.BitmapImage();
                bmp.BeginInit();
                bmp.StreamSource = new System.IO.MemoryStream(Convert.FromBase64String(b64));
                bmp.CacheOption = System.Windows.Media.Imaging.BitmapCacheOption.OnLoad;
                bmp.EndInit();
                imgQr.Source = bmp;
            }
            gridPagos.ItemsSource = await _controlador.ListarPagosQrAsync();
        }

        var botones = new StackPanel { Orientation = Orientation.Horizontal };
        var btnPagar = new Button { Content = "Pagar con QR", Padding = new Thickness(12, 7, 12, 7), Margin = new Thickness(0, 0, 8, 0), Background = new SolidColorBrush(Color.FromRgb(20, 59, 96)), Foreground = Brushes.White };
        var btnAnular = new Button { Content = "Anular seleccionado", Padding = new Thickness(12, 7, 12, 7) };
        btnPagar.Click += async (_, _) =>
        {
            try
            {
                var cta = cbCuentas.SelectedItem as string ?? "";
                var imp = decimal.Parse(txtImporte.Text.Trim().Replace(',', '.'), System.Globalization.CultureInfo.InvariantCulture);
                var pago = await _controlador.PagarConQrAsync(cta, txtTokenQr.Text.Trim(), imp);
                MessageBox.Show(dlg, $"Pago confirmado: {pago.Referencia}");
                gridPagos.ItemsSource = await _controlador.ListarPagosQrAsync();
                await _controlador.RecargarCuentasAsync();
                RefrescarCuentas(_cuentaActiva?.Numero);
            }
            catch (Exception ex) { MessageBox.Show(dlg, ex.Message, "Error", MessageBoxButton.OK, MessageBoxImage.Error); }
        };
        btnAnular.Click += async (_, _) =>
        {
            if (gridPagos.SelectedItem is not ec.edu.monster.Modelos.PagoQr sel) return;
            if (await _controlador.AnularPagoQrAsync(sel.Referencia))
            {
                gridPagos.ItemsSource = await _controlador.ListarPagosQrAsync();
                await _controlador.RecargarCuentasAsync();
                RefrescarCuentas(_cuentaActiva?.Numero);
            }
            else MessageBox.Show(dlg, "No se pudo anular el pago QR.");
        };
        botones.Children.Add(btnPagar); botones.Children.Add(btnAnular);

        form.Children.Add(new TextBlock { Text = "Cuenta origen:" }); form.Children.Add(cbCuentas);
        form.Children.Add(new TextBlock { Text = "Token QR:" }); form.Children.Add(txtTokenQr);
        form.Children.Add(new TextBlock { Text = "Importe:" }); form.Children.Add(txtImporte);
        form.Children.Add(botones);
        Grid.SetColumn(form, 0); Grid.SetColumn(imgQr, 1);
        top.Children.Add(form); top.Children.Add(imgQr);
        DockPanel.SetDock(top, Dock.Top);
        root.Children.Add(top); root.Children.Add(gridPagos);
        dlg.Content = root;
        try { await CargarAsync(); } catch { }
        dlg.ShowDialog();
    }

    private async void Agencias_Click(object sender, RoutedEventArgs e)
    {
        var dlg = new Window { Title = "Localizador de Agencias y Rutas", Width = 760, Height = 440, WindowStartupLocation = WindowStartupLocation.CenterOwner, Owner = this, Background = new SolidColorBrush(Color.FromRgb(243, 247, 250)) };
        var root = new DockPanel { Margin = new Thickness(16) };
        var grid = new DataGrid { AutoGenerateColumns = true, IsReadOnly = true };
        var btnMapa = new Button { Content = "Abrir ruta en OpenStreetMap", Padding = new Thickness(12, 8, 12, 8), Margin = new Thickness(0, 10, 0, 0), Background = new SolidColorBrush(Color.FromRgb(20, 59, 96)), Foreground = Brushes.White };
        btnMapa.Click += (_, _) =>
        {
            if (grid.SelectedItem is not ec.edu.monster.Modelos.Agencia a) return;
            var url = $"https://www.openstreetmap.org/directions?to={a.Latitud.ToString(System.Globalization.CultureInfo.InvariantCulture)}%2C{a.Longitud.ToString(System.Globalization.CultureInfo.InvariantCulture)}";
            System.Diagnostics.Process.Start(new System.Diagnostics.ProcessStartInfo(url) { UseShellExecute = true });
        };
        DockPanel.SetDock(btnMapa, Dock.Bottom);
        root.Children.Add(btnMapa); root.Children.Add(grid);
        dlg.Content = root;
        try { grid.ItemsSource = await _controlador.ListarAgenciasAsync(); } catch (Exception ex) { MostrarMensaje(ex.Message, true); }
        dlg.ShowDialog();
    }
}
