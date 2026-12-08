using System.Globalization;
using System.Net.Http;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Controls.Primitives;
using System.Windows.Media;
using EurekaBank.Cliente.Controladores;
using EurekaBank.Cliente.Modelos;

namespace EurekaBank.ClienteEscritorio;

public partial class MainWindow : Window
{
    private readonly EurekaBankController controlador;
    private readonly EurekaBank.Cliente.Servicios.MashupApiClient mashup;
    private CuentaDto? _cuentaActiva;

    public MainWindow(EurekaBankController controlador, EurekaBank.Cliente.Servicios.MashupApiClient mashup)
    {
        InitializeComponent();
        this.controlador = controlador;
        this.mashup = mashup;
        SizeChanged += MainWindow_SizeChanged;
    }

    private void NavInicio_Click(object sender, RoutedEventArgs e) => ContenidoScroll.ScrollToTop();

    private void NavCuentas_Click(object sender, RoutedEventArgs e) => ListaTarjetasCuentas.BringIntoView();

    private void NavMovimientos_Click(object sender, RoutedEventArgs e)
    {
        if (_cuentaActiva is null)
        {
            MostrarMensaje("Seleccione una cuenta para consultar sus movimientos.", true);
            return;
        }
        MovimientosGrid.BringIntoView();
    }

    private void Mashup_Click(object sender, RoutedEventArgs e)
    {
        if (!controlador.SesionActiva) return;
        new MashupWindow(mashup, controlador.Token!, controlador.Cuentas, async () =>
        {
            await controlador.RecargarCuentasAsync();
            RefrescarCuentas();
        }) { Owner = this }.Show();
    }

    private async void Perfil_Click(object sender, RoutedEventArgs e)
    {
        if (!controlador.SesionActiva || controlador.Token is null) return;
        try
        {
            var p = await mashup.PerfilAsync(controlador.Token);
            MessageBox.Show(this,
                $"Nombre: {p.Nombre}\nIdentificación: {p.Identificacion}\nCorreo: {(string.IsNullOrWhiteSpace(p.Correo) ? "No registrado" : p.Correo)}\nTeléfono: {(string.IsNullOrWhiteSpace(p.Telefono) ? "No registrado" : p.Telefono)}",
                "Mi perfil", MessageBoxButton.OK, MessageBoxImage.Information);
        }
        catch (Exception ex)
        {
            MostrarMensaje(ex.Message, true);
        }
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
            if (!await controlador.IniciarSesionAsync(UsuarioBox.Text.Trim(), ContrasenaBox.Password))
            {
                MensajeLogin.Text = "Credenciales incorrectas o cuenta sin asociación habilitada.";
                return;
            }

            LoginPanel.Visibility = Visibility.Collapsed;
            BancoPanel.Visibility = Visibility.Visible;
            SaludoText.Text = $"Sesión de {controlador.UsuarioActivo}";
            ContrasenaBox.Clear();
            MensajeLogin.Text = string.Empty;

            RefrescarCuentas();
            if (controlador.Cuentas.Count == 0)
            {
                MostrarMensaje("No tiene cuentas activas asignadas.", true);
            }
        }
        catch (HttpRequestException)
        {
            MensajeLogin.Text = "No se pudo contactar la API. Revise el servicio EurekaBank.";
        }
    }

    private void RefrescarCuentas(string? cuentaPreferida = null)
    {
        var prevSeleccionada = cuentaPreferida ?? _cuentaActiva?.Numero;

        ListaTarjetasCuentas.ItemsSource = null;
        ListaTarjetasCuentas.ItemsSource = controlador.Cuentas;
        CuentasCountText.Text = $"{controlador.Cuentas.Count} activas";

        if (!string.IsNullOrEmpty(prevSeleccionada))
        {
            var cuentaASeleccionar = controlador.Cuentas.FirstOrDefault(c => c.Numero == prevSeleccionada);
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
        if (ListaTarjetasCuentas.SelectedItem is CuentaDto cuenta)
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

    private void CuentaDestinoBox_SelectionChanged(object sender, SelectionChangedEventArgs e)
    {
        ActualizarResumenTransferencia();
    }

    private void ActualizarCuentasDestino()
    {
        if (_cuentaActiva is null)
        {
            CuentaDestinoBox.ItemsSource = null;
            ResumenTransferencia.Text = "Seleccione una cuenta activa arriba.";
            return;
        }

        var destinos = controlador.Cuentas
            .Where(c => c.Numero != _cuentaActiva.Numero && c.Moneda == _cuentaActiva.Moneda)
            .ToList();

        CuentaDestinoBox.ItemsSource = destinos;
        CuentaDestinoBox.IsEnabled = destinos.Count > 0;

        if (destinos.Count > 0)
        {
            CuentaDestinoBox.SelectedIndex = 0;
        }
        else
        {
            CuentaDestinoBox.SelectedItem = null;
        }
        ActualizarResumenTransferencia();
    }

    private void ActualizarResumenTransferencia()
    {
        if (_cuentaActiva is null)
        {
            ResumenTransferencia.Text = "Seleccione una cuenta activa arriba.";
        }
        else if (CuentaDestinoBox.ItemsSource is IReadOnlyCollection<CuentaDto> { Count: 0 } || !CuentaDestinoBox.IsEnabled)
        {
            ResumenTransferencia.Text = "No tienes otra cuenta activa en la misma moneda.";
        }
        else if (CuentaDestinoBox.SelectedItem is CuentaDto destino)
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

            var movs = await controlador.ConsultarMovimientosAsync(cuenta);
            MovimientosGrid.ItemsSource = movs;
            TituloMovimientos.Text = $"Movimientos de la cuenta {cuenta}";

            var c = controlador.Cuentas.FirstOrDefault(item => item.Numero == cuenta);
            SaldoText.Text = c is not null ? $"Saldo disponible: {c.Simbolo} {c.SaldoFormateado}" : "";
            MostrarMensaje($"Se listaron {movs.Count} movimiento(s) de la cuenta {cuenta}.", false);
        }
        catch (HttpRequestException ex)
        {
            MostrarMensaje($"Error al consultar movimientos: {ex.Message}", true);
        }
    }

    private async void Depositar_Click(object sender, RoutedEventArgs e)
    {
        if (_cuentaActiva is null)
        {
            MostrarMensaje("Seleccione una cuenta para realizar el depósito.", true);
            return;
        }

        if (!ValidarImporte(ImporteBox.Text, out var monto)) return;

        try
        {
            var cuentaTarget = _cuentaActiva.Numero;
            var ok = await controlador.RegistrarDepositoAsync(cuentaTarget, monto);
            if (ok)
            {
                ImporteBox.Clear();
                MostrarMensaje($"Depósito de {_cuentaActiva.Simbolo} {monto:N2} registrado exitosamente en la cuenta {cuentaTarget}.", false);
                await controlador.RecargarCuentasAsync();
                RefrescarCuentas(cuentaTarget);
                await ConsultarAsync(cuentaTarget);
            }
            else
            {
                MostrarMensaje("No fue posible registrar el depósito.", true);
            }
        }
        catch (HttpRequestException ex)
        {
            MostrarMensaje($"Error en depósito: {ex.Message}", true);
        }
    }

    private async void Retirar_Click(object sender, RoutedEventArgs e)
    {
        if (_cuentaActiva is null)
        {
            MostrarMensaje("Seleccione una cuenta para realizar el retiro.", true);
            return;
        }

        if (!ValidarImporte(ImporteRetiroBox.Text, out var monto)) return;

        try
        {
            var cuentaTarget = _cuentaActiva.Numero;
            var ok = await controlador.RegistrarRetiroAsync(cuentaTarget, monto);
            if (ok)
            {
                ImporteRetiroBox.Clear();
                MostrarMensaje($"Retiro de {_cuentaActiva.Simbolo} {monto:N2} registrado exitosamente de la cuenta {cuentaTarget}.", false);
                await controlador.RecargarCuentasAsync();
                RefrescarCuentas(cuentaTarget);
                await ConsultarAsync(cuentaTarget);
            }
            else
            {
                MostrarMensaje("No fue posible registrar el retiro. Verifique saldo disponible.", true);
            }
        }
        catch (HttpRequestException ex)
        {
            MostrarMensaje($"Error en retiro: {ex.Message}", true);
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
        var cuentaDestino = CuentaDestinoBox.SelectedValue as string;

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

        if (!ValidarImporte(ImporteTransferenciaBox.Text, out var monto)) return;

        try
        {
            var ok = await controlador.TransferirAsync(cuentaOrigen, cuentaDestino, monto, Guid.NewGuid());
            if (ok)
            {
                ImporteTransferenciaBox.Clear();
                MostrarMensaje($"Transferencia de {_cuentaActiva.Simbolo} {monto:N2} desde {cuentaOrigen} hacia {cuentaDestino} realizada exitosamente.", false);
                await controlador.RecargarCuentasAsync();
                RefrescarCuentas(cuentaOrigen);
                await ConsultarAsync(cuentaOrigen);
            }
            else
            {
                MostrarMensaje("Transferencia rechazada. Verifique fondos suficientes o cuentas válidas.", true);
            }
        }
        catch (HttpRequestException ex)
        {
            MostrarMensaje($"Error en transferencia: {ex.Message}", true);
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
        MensajeOperacion.Text = mensaje;
        if (esError)
        {
            MensajeBorder.Background = new SolidColorBrush(Color.FromRgb(255, 240, 241));
            MensajeBorder.BorderBrush = new SolidColorBrush(Color.FromRgb(240, 203, 208));
            MensajeOperacion.Foreground = new SolidColorBrush(Color.FromRgb(179, 38, 30));
        }
        else
        {
            MensajeBorder.Background = new SolidColorBrush(Color.FromRgb(238, 247, 240));
            MensajeBorder.BorderBrush = new SolidColorBrush(Color.FromRgb(205, 231, 213));
            MensajeOperacion.Foreground = new SolidColorBrush(Color.FromRgb(30, 107, 68));
        }
        MensajeBorder.Visibility = Visibility.Visible;
    }

    private async void CerrarSesion_Click(object sender, RoutedEventArgs e)
    {
        await controlador.CerrarSesionAsync();
        _cuentaActiva = null;
        MovimientosGrid.ItemsSource = null;
        BancoPanel.Visibility = Visibility.Collapsed;
        LoginPanel.Visibility = Visibility.Visible;
        MensajeLogin.Text = string.Empty;
        MensajeBorder.Visibility = Visibility.Collapsed;
    }
}
