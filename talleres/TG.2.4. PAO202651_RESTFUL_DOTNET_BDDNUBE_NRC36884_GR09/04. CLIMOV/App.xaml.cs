namespace EurekaBank.ClienteMovil;

public partial class App : Application
{
    private readonly IServiceProvider _servicios;

    public App(IServiceProvider servicios)
    {
        // Carga App.xaml (colores y estilos) antes de crear MainPage, que usa esos StaticResource.
        InitializeComponent();
        _servicios = servicios;
    }

    protected override Window CreateWindow(IActivationState? activationState) =>
        new(_servicios.GetRequiredService<MainPage>());
}
