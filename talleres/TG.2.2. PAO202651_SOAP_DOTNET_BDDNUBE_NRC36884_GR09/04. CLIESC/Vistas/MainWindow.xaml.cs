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
        if (string.IsNullOrWhiteSpace(Usuario.Text) || string.IsNullOrEmpty(Contrasena.Password))
        {
            MensajeLogin.Text = "Ingrese usuario y contraseña.";
            return;
        }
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
                MensajeLogin.Text = "Usuario o contraseña incorrectos.";
            }
        }
        catch (Exception error) when (error is System.Net.Http.HttpRequestException or OperationCanceledException)
        {
            MensajeLogin.Text = "No se pudo conectar con el servidor. Verifique que esté en ejecución.";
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

    private void CuentaDestino_TextChanged(object sender, TextChangedEventArgs e) => ActualizarResumenTransferencia();

    // El destino se escribe a mano (puede ser de otro cliente); las cuentas propias de la misma moneda solo se sugieren.
    private string DestinoEscrito() => (CuentaDestino.SelectedItem as string ?? CuentaDestino.Text ?? "").Trim();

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

        CuentaDestino.ItemsSource = destinos.Select(c => c.Numero).ToList();
        CuentaDestino.Text = "";
        ActualizarResumenTransferencia();
    }

    private void ActualizarResumenTransferencia()
    {
        if (_cuentaActiva is null)
        {
            ResumenTransferencia.Text = "Seleccione una cuenta activa arriba.";
        }
        else if (System.Text.RegularExpressions.Regex.IsMatch(DestinoEscrito(), "^[0-9]{8}$"))
        {
            ResumenTransferencia.Text = $"Desde {_cuentaActiva.Numero} hacia {DestinoEscrito()} ({_cuentaActiva.NombreMoneda})";
        }
        else
        {
            ResumenTransferencia.Text = "Escriba el número de la cuenta de destino (8 dígitos).";
        }
    }

    private async void Consultar_Click(object sender, RoutedEventArgs e)
    {
        if (_cuentaActiva is not null)
        {
            await ConsultarAsync(_cuentaActiva.Numero, avisar: true);
        }
    }

    // avisar solo desde "Ver movimientos": tras una operación, este aviso taparía el de éxito.
    private async Task ConsultarAsync(string? cuenta, bool avisar = false)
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
            if (avisar) MostrarMensaje($"Se listaron {movs.Count} movimiento(s) de la cuenta {cuenta}.", false);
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
                await _controlador.RecargarCuentasAsync();
                RefrescarCuentas(cuentaTarget);
                await ConsultarAsync(cuentaTarget);
                MostrarMensaje($"Depósito de {_cuentaActiva.Simbolo} {monto:N2} registrado exitosamente en la cuenta {cuentaTarget}.", false);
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
                await _controlador.RecargarCuentasAsync();
                RefrescarCuentas(cuentaTarget);
                await ConsultarAsync(cuentaTarget);
                MostrarMensaje($"Retiro de {_cuentaActiva.Simbolo} {monto:N2} registrado exitosamente de la cuenta {cuentaTarget}.", false);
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
        var cuentaDestino = DestinoEscrito();

        if (!System.Text.RegularExpressions.Regex.IsMatch(cuentaDestino, "^[0-9]{8}$"))
        {
            MostrarMensaje("Escriba el número de la cuenta de destino (8 dígitos).", true);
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
                await _controlador.RecargarCuentasAsync();
                RefrescarCuentas(cuentaOrigen);
                await ConsultarAsync(cuentaOrigen);
                MostrarMensaje($"Transferencia de {_cuentaActiva.Simbolo} {monto:N2} desde {cuentaOrigen} hacia {cuentaDestino} realizada exitosamente.", false);
            }
            else
            {
                MostrarMensaje("Transferencia rechazada. Verifique que la cuenta de destino exista, esté activa, sea de la misma moneda y que tenga saldo suficiente.", true);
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
}
