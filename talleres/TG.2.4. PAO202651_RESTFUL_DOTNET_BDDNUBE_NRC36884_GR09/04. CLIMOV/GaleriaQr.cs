using Android.Content;
using Android.Provider;

namespace EurekaBank.ClienteMovil;

/// <summary>Guarda el PNG del QR (tal como lo generó el servidor) en Imágenes/EurekaBank, visible en la galería.</summary>
internal static class GaleriaQr
{
    public static async Task<string> GuardarAsync(byte[]? png, string nombreArchivo)
    {
        if (png is null) return "Aún no hay un código QR para guardar.";
        try
        {
            if (OperatingSystem.IsAndroidVersionAtLeast(29))
            {
                // Android 10+: MediaStore, sin permiso de almacenamiento.
                var resolver = Platform.AppContext.ContentResolver!;
                var valores = new ContentValues();
                valores.Put(MediaStore.IMediaColumns.DisplayName, nombreArchivo);
                valores.Put(MediaStore.IMediaColumns.MimeType, "image/png");
                valores.Put(MediaStore.IMediaColumns.RelativePath, Android.OS.Environment.DirectoryPictures + "/EurekaBank");
                valores.Put(MediaStore.IMediaColumns.IsPending, 1);
                var uri = resolver.Insert(MediaStore.Images.Media.ExternalContentUri!, valores)
                          ?? throw new IOException("la galería no aceptó la imagen.");
                try
                {
                    using (var salida = resolver.OpenOutputStream(uri) ?? throw new IOException("no se pudo escribir la imagen."))
                        await salida.WriteAsync(png);
                    valores.Clear();
                    valores.Put(MediaStore.IMediaColumns.IsPending, 0);
                    resolver.Update(uri, valores, null, null);
                }
                catch
                {
                    resolver.Delete(uri, null, null);
                    throw;
                }
            }
            else
            {
                // Android 9 o anterior: carpeta pública de imágenes (WRITE_EXTERNAL_STORAGE, maxSdkVersion 28).
                if (await Permissions.RequestAsync<Permissions.StorageWrite>() != PermissionStatus.Granted)
                    return "Se necesita permiso de almacenamiento para guardar el QR.";
#pragma warning disable CS0618 // API obsoleta solo desde Android 10; aquí se usa en versiones anteriores.
                var carpeta = Path.Combine(Android.OS.Environment.GetExternalStoragePublicDirectory(Android.OS.Environment.DirectoryPictures)!.AbsolutePath, "EurekaBank");
#pragma warning restore CS0618
                Directory.CreateDirectory(carpeta);
                var ruta = Path.Combine(carpeta, nombreArchivo);
                await File.WriteAllBytesAsync(ruta, png);
                Android.Media.MediaScannerConnection.ScanFile(Platform.AppContext, [ruta], ["image/png"], null);
            }
            return "QR guardado en la galería.";
        }
        catch (Exception ex)
        {
            return $"No se pudo guardar el QR: {ex.Message}";
        }
    }
}
