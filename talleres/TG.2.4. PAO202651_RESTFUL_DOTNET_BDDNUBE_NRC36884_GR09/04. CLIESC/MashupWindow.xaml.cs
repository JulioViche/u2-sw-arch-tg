using System.Diagnostics;
using System.Globalization;
using System.IO;
using System.Net.Http;
using System.Windows;
using EurekaBank.Cliente.Modelos;
using EurekaBank.Cliente.Servicios;
using Microsoft.Win32;

namespace EurekaBank.ClienteEscritorio;

/// <summary>Bloques del Mashup: conversión de divisas, pagos con código QR y agencias cercanas.</summary>
public partial class MashupWindow : Window
{
    private readonly MashupApiClient api;
    private readonly string token;
    private readonly Func<Task> alCambiarSaldo;
    private PagoPendiente? pendiente;
    private string? contenidoQr;

    public sealed record AgenciaCercana(Agencia Agencia, double Km);

    public MashupWindow(MashupApiClient api, string token, IReadOnlyList<CuentaDto> cuentas, Func<Task> alCambiarSaldo)
    {
        InitializeComponent();
        this.api = api;
        this.token = token;
        this.alCambiarSaldo = alCambiarSaldo;
        CuentaConversionBox.ItemsSource = cuentas;
        CuentaPagoBox.ItemsSource = cuentas;
        CuentaConversionBox.SelectedIndex = CuentaPagoBox.SelectedIndex = 0;
        Loaded += async (_, _) => { await Intentar(CargarPagos); await Intentar(CargarAgencias); await Intentar(CargarAdminQr); };
    }

    private async void Convertir_Click(object sender, RoutedEventArgs e) => await Intentar(async () =>
    {
        if (CuentaConversionBox.SelectedItem is not CuentaDto cuenta) throw new ArgumentException("Seleccione una cuenta.");
        var r = await api.ConvertirAsync(token, Importe(ImporteConversionBox.Text), MashupApiClient.MonedaIso(cuenta.Moneda), DestinoBox.Text);
        ResultadoConversion.Text = $"{r.ImporteOriginal:N2} {r.MonedaOrigen} = {r.ImporteConvertido:N2} {r.MonedaDestino}";
        Estado($"Tasa {r.Tasa} · referencia {r.FechaReferencia ?? "misma moneda"} (Frankfurter). No mueve dinero.");
    });

    private async void CargarImagen_Click(object sender, RoutedEventArgs e)
    {
        var dialogo = new OpenFileDialog { Filter = "Imágenes|*.png;*.jpg;*.jpeg" };
        if (dialogo.ShowDialog(this) != true) return;
        await Intentar(async () =>
        {
            await using var imagen = File.OpenRead(dialogo.FileName);
            ContenidoQrBox.Text = await api.LeerQrAsync(token, imagen);
            await ConsultarQr();
        });
    }

    private async void ConsultarQr_Click(object sender, RoutedEventArgs e) => await Intentar(ConsultarQr);

    private async Task ConsultarQr()
    {
        contenidoQr = ContenidoQrBox.Text;
        pendiente = await api.ConsultarPagoAsync(token, contenidoQr);
        ComercioText.Text = $"{pendiente.Comercio.Nombre}\nRUC {pendiente.Comercio.Ruc} · {pendiente.Comercio.Direccion}";
        PanelConfirmar.Visibility = Visibility.Visible;
        Estado("Revise el comercio, elija la cuenta y el importe, y confirme.");
    }

    private async void Pagar_Click(object sender, RoutedEventArgs e) => await Intentar(async () =>
    {
        if (pendiente is null || contenidoQr is null || CuentaPagoBox.SelectedItem is not CuentaDto cuenta) return;
        var importe = Importe(ImportePagoBox.Text);
        if (MessageBox.Show(this, $"¿Pagar {importe:N2} a {pendiente.Comercio.Nombre} desde {cuenta.Numero}?", "Confirmar pago",
                MessageBoxButton.YesNo, MessageBoxImage.Question) != MessageBoxResult.Yes) return;
        var referencia = await api.PagarAsync(token, cuenta.Numero, contenidoQr, importe, pendiente.ClaveIdempotencia);
        pendiente = null;
        PanelConfirmar.Visibility = Visibility.Collapsed;
        Estado($"Pago confirmado. Comprobante: {referencia}");
        await CargarPagos();
        await alCambiarSaldo();
    });

    private async void Anular_Click(object sender, RoutedEventArgs e) => await Intentar(async () =>
    {
        if (PagosGrid.SelectedItem is not PagoQr pago) throw new ArgumentException("Seleccione un pago del historial.");
        if (pago.Estado != "CONFIRMADO") throw new ArgumentException("El pago ya está anulado.");
        if (MessageBox.Show(this, $"¿Anular el pago de {pago.Importe:N2} a {pago.Comercio.Nombre}?", "Anular pago",
                MessageBoxButton.YesNo, MessageBoxImage.Warning) != MessageBoxResult.Yes) return;
        Estado((await api.AnularAsync(token, pago.Referencia.ToString())).Texto);
        await CargarPagos();
        await alCambiarSaldo();
    });

    private async void Agencias_Click(object sender, RoutedEventArgs e) => await Intentar(CargarAgencias);

    private void Ruta_Click(object sender, RoutedEventArgs e)
    {
        var (lat, lon) = Ubicacion();
        if ((AgenciasGrid.SelectedItem ?? AgenciasGrid.Items.Cast<object>().FirstOrDefault()) is not AgenciaCercana destino) return;
        Process.Start(new ProcessStartInfo(FormattableString.Invariant(
            $"https://www.openstreetmap.org/directions?engine=fossgis_osrm_car&route={lat},{lon};{destino.Agencia.Latitud},{destino.Agencia.Longitud}"))
            { UseShellExecute = true });
    }

    private async Task CargarPagos() => PagosGrid.ItemsSource = await api.PagosAsync(token);

    private async Task CargarAgencias()
    {
        var (lat, lon) = Ubicacion();
        AgenciasGrid.ItemsSource = (await api.AgenciasAsync(token))
            .Select(a => new AgenciaCercana(a, MashupApiClient.DistanciaKm(lat, lon, a.Latitud, a.Longitud)))
            .OrderBy(a => a.Km).ToList();
    }

    private (double Lat, double Lon) Ubicacion()
    {
        var partes = UbicacionBox.Text.Split(',');
        if (partes.Length == 2 &&
            double.TryParse(partes[0], NumberStyles.Float, CultureInfo.InvariantCulture, out var lat) && lat is >= -90 and <= 90 &&
            double.TryParse(partes[1], NumberStyles.Float, CultureInfo.InvariantCulture, out var lon) && lon is >= -180 and <= 180)
            return (lat, lon);
        UbicacionBox.Text = "-0.3126, -78.4458";
        return (-0.3126, -78.4458);
    }

    private static decimal Importe(string texto) =>
        decimal.TryParse(texto.Replace(',', '.'), NumberStyles.Number, CultureInfo.InvariantCulture, out var v) && v > 0 && decimal.Round(v, 2) == v
            ? v : throw new ArgumentException("Ingrese un importe positivo con hasta 2 decimales.");

    private void Estado(string mensaje, bool error = false)
    {
        EstadoText.Text = mensaje;
        EstadoBorder.Background = new System.Windows.Media.SolidColorBrush(error
            ? System.Windows.Media.Color.FromRgb(0xFF, 0xF0, 0xF1) : System.Windows.Media.Color.FromRgb(0xEA, 0xF3, 0xF4));
    }

    private async void EmitirQr_Click(object sender, RoutedEventArgs e) => await Intentar(async () =>
    {
        if (ComerciosBox.SelectedItem is not Comercio comercio) throw new ArgumentException("Seleccione un comercio.");
        var r = await api.EmitirQrAsync(token, comercio.IdEstablecimiento);
        Estado($"QR emitido. Id: {r.IdQr}");
        await CargarAdminQr();
    });

    private async void RefrescarQr_Click(object sender, RoutedEventArgs e) => await Intentar(CargarAdminQr);

    private async void CodigosQrGrid_SelectionChanged(object sender, System.Windows.Controls.SelectionChangedEventArgs e)
    {
        if (CodigosQrGrid.SelectedItem is not CodigoQrAdmin codigo) return;
        await Intentar(async () =>
        {
            var bytes = await api.ImagenQrAsync(token, codigo.IdQr);
            using var ms = new MemoryStream(bytes);
            var img = new System.Windows.Media.Imaging.BitmapImage();
            img.BeginInit();
            img.CacheOption = System.Windows.Media.Imaging.BitmapCacheOption.OnLoad;
            img.StreamSource = ms;
            img.EndInit();
            img.Freeze();
            QrImagen.Source = img;
        });
    }

    private async Task CargarAdminQr()
    {
        try
        {
            ComerciosBox.ItemsSource = await api.ComerciosAsync(token);
            if (ComerciosBox.Items.Count > 0) ComerciosBox.SelectedIndex = 0;
            CodigosQrGrid.ItemsSource = await api.CodigosQrAsync(token);
        }
        catch
        {
            // No admin o endpoint no disponible; mantener pestaña sin bloquear el resto.
        }
    }

    private async Task Intentar(Func<Task> accion)
    {
        try { await accion(); }
        catch (Exception e) when (e is InvalidOperationException or ArgumentException or HttpRequestException or TaskCanceledException or IOException)
        {
            Estado(e is HttpRequestException or TaskCanceledException ? "No se pudo contactar la API." : e.Message, error: true);
        }
    }
}
