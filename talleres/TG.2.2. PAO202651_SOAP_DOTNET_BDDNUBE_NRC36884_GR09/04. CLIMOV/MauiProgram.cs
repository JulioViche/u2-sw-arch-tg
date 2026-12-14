using ZXing.Net.Maui.Controls;

namespace ec.edu.monster;

public static class MauiProgram
{
    public static MauiApp CreateMauiApp()
    {
        var builder = MauiApp.CreateBuilder();
        builder.UseMauiApp<App>().UseBarcodeReader();
#if ANDROID
        CederDesplazamientoVertical();
#endif
        return builder.Build();
    }

    /// <summary>Franja vertical del mapa en su página (px CSS, que en el WebView son dp). La informa la página.</summary>
    public static (int Arriba, int Abajo) ZonaMapa { get; set; }

#if ANDROID
    /// <summary>
    /// El WebView del mapa crece con su contenido y no se desplaza solo, pero Chromium impide al ScrollView de la
    /// pantalla quedarse con el gesto. Un gesto que empieza sobre el mapa es todo del mapa (arrastre en cualquier
    /// dirección y zoom). Fuera del mapa, un arrastre vertical de un dedo se le devuelve al ScrollView.
    /// </summary>
    private static void CederDesplazamientoVertical() =>
        Microsoft.Maui.Handlers.WebViewHandler.Mapper.AppendToMapping(nameof(CederDesplazamientoVertical), (handler, _) =>
        {
            var web = handler.PlatformView;
            var umbral = Android.Views.ViewConfiguration.Get(web.Context!)!.ScaledTouchSlop;
            var densidad = web.Resources!.DisplayMetrics!.Density;
            float x0 = 0, y0 = 0;
            var enMapa = false;
            web.Touch += (_, e) =>
            {
                var ev = e.Event!;
                e.Handled = false;
                if (ev.ActionMasked == Android.Views.MotionEventActions.Down)
                {
                    x0 = ev.GetX(); y0 = ev.GetY();
                    var y = (y0 + web.ScrollY) / densidad;
                    enMapa = y >= ZonaMapa.Arriba && y <= ZonaMapa.Abajo;
                    if (enMapa) web.Parent?.RequestDisallowInterceptTouchEvent(true);
                    return;
                }
                if (enMapa) return;
                var dy = Math.Abs(ev.GetY() - y0);
                if (ev.ActionMasked == Android.Views.MotionEventActions.Move && ev.PointerCount == 1
                    && dy > umbral && dy > Math.Abs(ev.GetX() - x0)
                    && !web.CanScrollVertically(-1) && !web.CanScrollVertically(1))
                {
                    web.Parent?.RequestDisallowInterceptTouchEvent(false);
                    e.Handled = true;
                }
            };
        });
#endif
}
