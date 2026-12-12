using System.Diagnostics;
using ZXing.Net.Maui;
using ZXing.Net.Maui.Controls;

namespace ec.edu.monster.Vistas;

/// <summary>Escaneo en vivo: la cámara detecta el QR sola y la página se cierra devolviendo su texto (null si se cancela).</summary>
public sealed class EscaneoQrPage : ContentPage
{
    private const string PrefijoQr = "EUREKABANK|PAY|";
    private readonly TaskCompletionSource<string?> _resultado = new();
    private readonly CameraBarcodeReaderView _lector;

    static EscaneoQrPage() =>
        Debug.Assert(ExtraerToken(" EUREKABANK|PAY| abc ") == "abc" && ExtraerToken(" abc ") == "abc" && ExtraerToken("x|EUREKABANK|PAY|y") == "x|EUREKABANK|PAY|y");

    private EscaneoQrPage()
    {
        Title = "Escanear QR";
        BackgroundColor = Colors.Black;
        _lector = new CameraBarcodeReaderView
        {
            Options = new BarcodeReaderOptions { Formats = BarcodeFormat.QrCode, AutoRotate = true, Multiple = false }
        };
        _lector.BarcodesDetected += (_, e) =>
        {
            var texto = e.Results?.FirstOrDefault()?.Value;
            if (string.IsNullOrWhiteSpace(texto)) return;
            _lector.IsDetecting = false;
            MainThread.BeginInvokeOnMainThread(() => Cerrar(texto));
        };
        var indicacion = new Label { Text = "Apunte la cámara al código QR del comercio", TextColor = Colors.White, HorizontalTextAlignment = TextAlignment.Center, Margin = 16 };
        var cancelar = new Button { Text = "Cancelar", Margin = 16 };
        cancelar.Clicked += (_, _) => Cerrar(null);
        var grid = new Grid { RowDefinitions = { new RowDefinition(GridLength.Auto), new RowDefinition(GridLength.Star), new RowDefinition(GridLength.Auto) } };
        grid.Add(indicacion, 0, 0);
        grid.Add(_lector, 0, 1);
        grid.Add(cancelar, 0, 2);
        Content = grid;
    }

    /// <summary>Abre la cámara en modo modal y espera el texto del primer QR detectado.</summary>
    public static async Task<string?> EscanearAsync(INavigation navegacion)
    {
        var pagina = new EscaneoQrPage();
        await navegacion.PushModalAsync(pagina);
        return await pagina._resultado.Task;
    }

    /// <summary>Misma regla que el servidor: quita el prefijo EUREKABANK|PAY| si viene.</summary>
    public static string ExtraerToken(string texto)
    {
        var t = texto.Trim();
        return t.StartsWith(PrefijoQr, StringComparison.Ordinal) ? t[PrefijoQr.Length..].Trim() : t;
    }

    private async void Cerrar(string? texto)
    {
        if (!_resultado.TrySetResult(texto)) return;
        _lector.IsDetecting = false;
        await Navigation.PopModalAsync();
    }

    protected override bool OnBackButtonPressed()
    {
        Cerrar(null);
        return true;
    }

    protected override void OnAppearing()
    {
        base.OnAppearing();
        _lector.CameraLocation = CameraLocation.Rear;
        _lector.IsDetecting = true;
    }

    protected override void OnDisappearing()
    {
        base.OnDisappearing();
        _lector.IsDetecting = false;
        _resultado.TrySetResult(null);
    }
}
