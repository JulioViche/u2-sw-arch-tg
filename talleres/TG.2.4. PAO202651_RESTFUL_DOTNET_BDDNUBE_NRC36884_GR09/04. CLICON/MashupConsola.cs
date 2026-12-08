using System.Globalization;
using EurekaBank.Cliente.Modelos;
using EurekaBank.Cliente.Servicios;

/// <summary>Opciones del Mashup en consola: conversión, pagos QR y agencias cercanas.</summary>
public sealed class MashupConsola(MashupApiClient api, Func<string> token)
{
    // Coordenadas por defecto: ESPE, Sangolquí. El usuario puede escribir las suyas.
    private const double LatEspe = -0.3126, LonEspe = -78.4458;

    public async Task ConvertirAsync(CuentaDto cuenta)
    {
        var importe = LeerImporte("Importe a convertir: ");
        if (importe is null) return;
        var origen = MashupApiClient.MonedaIso(cuenta.Moneda);
        Console.Write($"Moneda de destino (USD, EUR, PEN, GBP...) [origen {origen}]: ");
        var destino = (Console.ReadLine() ?? "").Trim().ToUpperInvariant();
        await Intentar(async () =>
        {
            var r = await api.ConvertirAsync(token(), importe.Value, origen, destino);
            Console.WriteLine($"{r.ImporteOriginal:N2} {r.MonedaOrigen} = {r.ImporteConvertido:N2} {r.MonedaDestino}");
            Console.WriteLine($"Tasa {r.Tasa} · referencia {r.FechaReferencia ?? "misma moneda"} (Frankfurter, informativo).");
        });
    }

    public async Task PagarQrAsync(CuentaDto cuenta)
    {
        Console.Write("Contenido del QR o ruta de la imagen PNG/JPG: ");
        var entrada = (Console.ReadLine() ?? "").Trim().Trim('"');
        await Intentar(async () =>
        {
            string contenido = entrada;
            if (File.Exists(entrada))
            {
                await using var imagen = File.OpenRead(entrada);
                contenido = await api.LeerQrAsync(token(), imagen);
            }
            var pendiente = await api.ConsultarPagoAsync(token(), contenido);
            Console.WriteLine($"Comercio: {pendiente.Comercio.Nombre} · RUC {pendiente.Comercio.Ruc} · {pendiente.Comercio.Direccion}");
            var importe = LeerImporte($"Importe a pagar desde {cuenta.Numero}: ");
            if (importe is null) return;
            Console.Write($"¿Confirmar pago de {importe:N2}? (S/N): ");
            if (!string.Equals(Console.ReadLine()?.Trim(), "S", StringComparison.OrdinalIgnoreCase)) { Console.WriteLine("Pago cancelado."); return; }
            var referencia = await api.PagarAsync(token(), cuenta.Numero, contenido, importe.Value, pendiente.ClaveIdempotencia);
            Console.WriteLine($"Pago confirmado. Comprobante: {referencia}");
        });
    }

    public async Task HistorialPagosAsync()
    {
        await Intentar(async () =>
        {
            var pagos = await api.PagosAsync(token());
            if (pagos.Count == 0) { Console.WriteLine("No hay pagos QR registrados."); return; }
            for (var i = 0; i < pagos.Count; i++)
            {
                var p = pagos[i];
                Console.WriteLine($"[{i + 1}] {p.FechaPago:yyyy-MM-dd HH:mm} {p.Comercio.Nombre,-24} {p.Importe,10:N2} {p.Moneda} {p.Estado,-10} cta {p.NumeroCuenta}");
            }
            Console.Write("Número del pago a anular (Enter para volver): ");
            if (!int.TryParse(Console.ReadLine(), out var n) || n < 1 || n > pagos.Count) return;
            if (pagos[n - 1].Estado != "CONFIRMADO") { Console.WriteLine("El pago ya está anulado."); return; }
            Console.WriteLine((await api.AnularAsync(token(), pagos[n - 1].Referencia.ToString())).Texto);
        });
    }

    public async Task AgenciasAsync()
    {
        Console.Write($"Su ubicación \"lat,lon\" (Enter = ESPE {LatEspe},{LonEspe}): ");
        var (lat, lon) = (LatEspe, LonEspe);
        var texto = Console.ReadLine()?.Split(',');
        if (texto is { Length: 2 } &&
            double.TryParse(texto[0], NumberStyles.Float, CultureInfo.InvariantCulture, out var la) && la is >= -90 and <= 90 &&
            double.TryParse(texto[1], NumberStyles.Float, CultureInfo.InvariantCulture, out var lo) && lo is >= -180 and <= 180)
            (lat, lon) = (la, lo);
        await Intentar(async () =>
        {
            var agencias = (await api.AgenciasAsync(token()))
                .Select(a => (a, km: MashupApiClient.DistanciaKm(lat, lon, a.Latitud, a.Longitud)))
                .OrderBy(x => x.km).ToList();
            foreach (var (a, km) in agencias)
            {
                Console.WriteLine($"{km,8:N1} km  {a.Nombre,-28} {a.Direccion}, {a.Ciudad}");
                if (!string.IsNullOrWhiteSpace(a.Telefono) || !string.IsNullOrWhiteSpace(a.Horario))
                    Console.WriteLine($"          Tel: {a.Telefono ?? "N/D"} | Horario: {a.Horario ?? "N/D"}");
                if (!string.IsNullOrWhiteSpace(a.Servicios))
                    Console.WriteLine($"          Servicios: {a.Servicios}");
            }
            if (agencias.Count > 0)
            {
                var c = agencias[0].a;
                Console.WriteLine("Ruta a la más cercana (OpenStreetMap): " +
                    FormattableString.Invariant($"https://www.openstreetmap.org/directions?engine=fossgis_osrm_car&route={lat},{lon};{c.Latitud},{c.Longitud}"));
            }
        });
    }

    private static decimal? LeerImporte(string mensaje)
    {
        Console.Write(mensaje);
        if (decimal.TryParse(Console.ReadLine(), NumberStyles.Number, CultureInfo.CurrentCulture, out var v) && v > 0 && decimal.Round(v, 2) == v)
            return v;
        Console.WriteLine("Ingrese un importe positivo con hasta 2 decimales.");
        return null;
    }

    public async Task PerfilAsync()
    {
        await Intentar(async () =>
        {
            var p = await api.PerfilAsync(token());
            Console.WriteLine($"Nombre: {p.Nombre}");
            Console.WriteLine($"Identificación: {p.Identificacion}");
            Console.WriteLine($"Correo: {(string.IsNullOrWhiteSpace(p.Correo) ? "No registrado" : p.Correo)}");
            Console.WriteLine($"Teléfono: {(string.IsNullOrWhiteSpace(p.Telefono) ? "No registrado" : p.Telefono)}");
        });
    }

    public async Task AdministrarQrAsync()
    {
        await Intentar(async () =>
        {
            var comercios = await api.ComerciosAsync(token());
            if (comercios.Count == 0) { Console.WriteLine("No hay comercios disponibles (o no eres ADMIN)."); return; }
            Console.WriteLine("Comercios:");
            for (var i = 0; i < comercios.Count; i++)
                Console.WriteLine($"[{i + 1}] {comercios[i].Nombre} - RUC {comercios[i].Ruc}");
            Console.Write("Selecciona comercio para emitir QR (Enter para solo listar códigos): ");
            var sel = Console.ReadLine();
            if (int.TryParse(sel, out var n) && n >= 1 && n <= comercios.Count)
            {
                var emitido = await api.EmitirQrAsync(token(), comercios[n - 1].IdEstablecimiento);
                Console.WriteLine($"QR emitido. Id: {emitido.IdQr}");
            }
            var codigos = await api.CodigosQrAsync(token());
            Console.WriteLine("Códigos activos:");
            foreach (var c in codigos)
                Console.WriteLine($"- #{c.IdQr} {c.Comercio.Nombre} token={c.Token} estado={c.Estado}");
        });
    }

    private static async Task Intentar(Func<Task> accion)
    {
        try { await accion(); }
        catch (Exception e) when (e is InvalidOperationException or ArgumentException or HttpRequestException or TaskCanceledException)
        {
            Console.WriteLine(e.Message);
        }
    }
}
