using EurekaBank.Cliente.Configuracion;
using EurekaBank.Cliente.Controladores;
using EurekaBank.Cliente.Servicios;
using ZXing.Net.Maui.Controls;

namespace EurekaBank.ClienteMovil;

public static class MauiProgram
{
    public static MauiApp CreateMauiApp()
    {
        var builder = MauiApp.CreateBuilder();
        builder.UseMauiApp<App>().UseBarcodeReader();
        var isVirtual = Microsoft.Maui.Devices.DeviceInfo.Current.DeviceType == Microsoft.Maui.Devices.DeviceType.Virtual;
        var defaultUrl = isVirtual ? "http://10.0.2.2:5081/" : "http://192.168.137.1:5081/";
        builder.Services.AddSingleton(new HttpClient
        {
            BaseAddress = EurekaBankApiConfiguration.GetBaseAddress(defaultUrl),
            Timeout = TimeSpan.FromSeconds(30)
        });
        builder.Services.AddSingleton<IEurekaBankApiClient, EurekaBankApiClient>();
        builder.Services.AddSingleton<IEurekaBankService, EurekaBankService>();
        builder.Services.AddSingleton<EurekaBankController>();
        builder.Services.AddSingleton<MainPage>();
        return builder.Build();
    }
}
