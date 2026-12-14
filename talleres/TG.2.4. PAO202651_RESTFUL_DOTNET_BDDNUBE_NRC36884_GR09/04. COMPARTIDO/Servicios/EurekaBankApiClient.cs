using System.Net.Http.Json;
using System.Net.Http.Headers;
using EurekaBank.Cliente.Modelos;

namespace EurekaBank.Cliente.Servicios;

public sealed class EurekaBankApiClient(HttpClient httpClient) : IEurekaBankApiClient
{
    private static readonly string[] EndpointsCandidatos =
    [
        "http://localhost:5081/",
        "http://127.0.0.1:5081/",
        "http://192.168.137.1:5081/",
        "http://192.168.9.104:5081/",
        "http://192.168.9.200:5081/",
        "http://10.0.2.2:5081/"
    ];

    private Uri? _activeBaseUri = httpClient.BaseAddress;

    public async Task<LoginResponse> LoginAsync(LoginRequest request, CancellationToken cancellationToken = default)
    {
        var candidatos = new List<Uri>();
        if (_activeBaseUri is not null) candidatos.Add(_activeBaseUri);
        else if (httpClient.BaseAddress is not null) candidatos.Add(httpClient.BaseAddress);

        foreach (var c in EndpointsCandidatos)
        {
            var uri = new Uri(c);
            if (!candidatos.Contains(uri)) candidatos.Add(uri);
        }

        HttpRequestException? ultimoError = null;

        for (int i = 0; i < candidatos.Count; i++)
        {
            var cand = candidatos[i];
            // Solo se pasa al siguiente candidato si no hay servidor escuchando; si responde, su respuesta vale (aunque tarde).
            if (!await PuertoAbiertoAsync(cand, cancellationToken))
            {
                ultimoError = new HttpRequestException($"No se pudo conectar a {cand}.");
                continue;
            }
            try
            {
                var urlCompleta = new Uri(cand, "api/eureka/login");
                using var cts = CancellationTokenSource.CreateLinkedTokenSource(cancellationToken);
                cts.CancelAfter(TimeSpan.FromSeconds(30));
                using var response = await httpClient.PostAsJsonAsync(urlCompleta, request, cts.Token);
                await AsegurarExitoAsync(response, cancellationToken);
                var loginResponse = await response.Content.ReadFromJsonAsync<LoginResponse>(cancellationToken: cancellationToken)
                    ?? throw new InvalidDataException("El servidor devolvió una respuesta de inicio de sesión vacía.");
                _activeBaseUri = cand;
                return loginResponse;
            }
            catch (OperationCanceledException) when (!cancellationToken.IsCancellationRequested)
            {
                throw new HttpRequestException($"Tiempo de espera agotado esperando respuesta de {cand}.");
            }
        }

        if (ultimoError is not null) throw ultimoError;
        throw new HttpRequestException("No se pudo conectar a ningún servidor EurekaBank.");
    }

    private static async Task<bool> PuertoAbiertoAsync(Uri baseUri, CancellationToken cancellationToken)
    {
        using var cts = CancellationTokenSource.CreateLinkedTokenSource(cancellationToken);
        cts.CancelAfter(TimeSpan.FromSeconds(3));
        try
        {
            using var tcp = new System.Net.Sockets.TcpClient();
            await tcp.ConnectAsync(baseUri.Host, baseUri.Port, cts.Token);
            return true;
        }
        catch (Exception ex) when (ex is System.Net.Sockets.SocketException
            || (ex is OperationCanceledException && !cancellationToken.IsCancellationRequested))
        {
            return false;
        }
    }

    public async Task<IReadOnlyList<CuentaDto>> ConsultarCuentasAsync(string token, CancellationToken cancellationToken = default)
    {
        using var request = CrearSolicitud(HttpMethod.Get, "api/eureka/cuentas", token);
        using var response = await httpClient.SendAsync(request, cancellationToken);
        await AsegurarExitoAsync(response, cancellationToken);
        return await response.Content.ReadFromJsonAsync<List<CuentaDto>>(cancellationToken: cancellationToken)
            ?? throw new InvalidDataException("El servidor devolvió una lista de cuentas vacía.");
    }

    public async Task<IReadOnlyList<MovimientoDto>> ConsultarMovimientosAsync(
        string cuenta,
        string? token = null,
        CancellationToken cancellationToken = default)
    {
        var ruta = $"api/eureka/movimientos?cuenta={Uri.EscapeDataString(cuenta)}";
        using var request = CrearSolicitud(HttpMethod.Get, ruta, token);
        using var response = await httpClient.SendAsync(request, cancellationToken);
        await AsegurarExitoAsync(response, cancellationToken);
        return await response.Content.ReadFromJsonAsync<List<MovimientoDto>>(cancellationToken: cancellationToken)
            ?? throw new InvalidDataException("El servidor devolvió una lista de movimientos vacía.");
    }

    public async Task<DepositoResponse> DepositarAsync(
        DepositoRequest request,
        string? token = null,
        CancellationToken cancellationToken = default)
    {
        using var message = CrearSolicitud(HttpMethod.Post, "api/eureka/depositos", token);
        message.Content = JsonContent.Create(request);
        using var response = await httpClient.SendAsync(message, cancellationToken);
        await AsegurarExitoAsync(response, cancellationToken);
        return await response.Content.ReadFromJsonAsync<DepositoResponse>(cancellationToken: cancellationToken)
            ?? throw new InvalidDataException("El servidor devolvió una respuesta de depósito vacía.");
    }

    public async Task<RetiroResponse> RetirarAsync(RetiroRequest request, string token, CancellationToken cancellationToken = default)
    {
        using var mensaje = CrearSolicitud(HttpMethod.Post, "api/eureka/retiros", token);
        mensaje.Content = JsonContent.Create(request);
        using var response = await httpClient.SendAsync(mensaje, cancellationToken);
        await AsegurarExitoAsync(response, cancellationToken);
        return await response.Content.ReadFromJsonAsync<RetiroResponse>(cancellationToken: cancellationToken)
            ?? new RetiroResponse(false);
    }

    public async Task<TransferenciaResponse> TransferirAsync(
        TransferenciaRequest request,
        string token,
        CancellationToken cancellationToken = default)
    {
        using var message = CrearSolicitud(HttpMethod.Post, "api/eureka/transferencias", token);
        message.Content = JsonContent.Create(request);
        using var response = await httpClient.SendAsync(message, cancellationToken);
        await AsegurarExitoAsync(response, cancellationToken);
        return await response.Content.ReadFromJsonAsync<TransferenciaResponse>(cancellationToken: cancellationToken)
            ?? throw new InvalidDataException("El servidor devolvió una respuesta de transferencia vacía.");
    }

    public async Task CerrarSesionAsync(string? token, CancellationToken cancellationToken = default)
    {
        using var request = CrearSolicitud(HttpMethod.Post, "api/eureka/logout", token);
        using var response = await httpClient.SendAsync(request, cancellationToken);
        await AsegurarExitoAsync(response, cancellationToken);
    }

    public async Task<TasaCambioDto> ConvertirMonedaAsync(string origen, string destino, decimal monto, string token, CancellationToken cancellationToken = default)
    {
        var ruta = $"api/eureka/conversion?origen={Uri.EscapeDataString(origen)}&destino={Uri.EscapeDataString(destino)}&monto={monto.ToString("0.00", System.Globalization.CultureInfo.InvariantCulture)}";
        using var request = CrearSolicitud(HttpMethod.Get, ruta, token);
        using var response = await httpClient.SendAsync(request, cancellationToken);
        await AsegurarExitoAsync(response, cancellationToken);
        return await response.Content.ReadFromJsonAsync<TasaCambioDto>(cancellationToken: cancellationToken)
            ?? throw new InvalidDataException("Respuesta de conversión vacía.");
    }

    public async Task<IReadOnlyList<AgenciaDto>> ListarAgenciasAsync(string token, CancellationToken cancellationToken = default)
    {
        using var request = CrearSolicitud(HttpMethod.Get, "api/eureka/agencias", token);
        using var response = await httpClient.SendAsync(request, cancellationToken);
        await AsegurarExitoAsync(response, cancellationToken);
        return await response.Content.ReadFromJsonAsync<IReadOnlyList<AgenciaDto>>(cancellationToken: cancellationToken) ?? [];
    }

    public async Task<IReadOnlyList<EstablecimientoDto>> ListarEstablecimientosAsync(string token, CancellationToken cancellationToken = default)
    {
        using var request = CrearSolicitud(HttpMethod.Get, "api/eureka/qr/establecimientos", token);
        using var response = await httpClient.SendAsync(request, cancellationToken);
        await AsegurarExitoAsync(response, cancellationToken);
        return await response.Content.ReadFromJsonAsync<IReadOnlyList<EstablecimientoDto>>(cancellationToken: cancellationToken) ?? [];
    }

    public async Task<string> GenerarQrBase64Async(string tokenQr, string token, CancellationToken cancellationToken = default)
    {
        using var request = CrearSolicitud(HttpMethod.Get, $"api/eureka/qr/base64?tokenQr={Uri.EscapeDataString(tokenQr)}", token);
        using var response = await httpClient.SendAsync(request, cancellationToken);
        await AsegurarExitoAsync(response, cancellationToken);
        using var doc = await System.Text.Json.JsonDocument.ParseAsync(await response.Content.ReadAsStreamAsync(cancellationToken), cancellationToken: cancellationToken);
        return doc.RootElement.TryGetProperty("qrBase64", out var prop) ? prop.GetString() ?? "" : "";
    }

    public async Task<PagoQrDto> PagarConQrAsync(string cuentaOrigen, string tokenQr, decimal importe, string? claveIdempotencia, string token, CancellationToken cancellationToken = default)
    {
        using var request = CrearSolicitud(HttpMethod.Post, "api/eureka/qr/pagar", token);
        request.Content = JsonContent.Create(new { cuentaOrigen, tokenQr, importe, claveIdempotencia });
        using var response = await httpClient.SendAsync(request, cancellationToken);
        await AsegurarExitoAsync(response, cancellationToken);
        return await response.Content.ReadFromJsonAsync<PagoQrDto>(cancellationToken: cancellationToken)
            ?? throw new InvalidDataException("Respuesta de pago QR vacía.");
    }

    public async Task<IReadOnlyList<PagoQrDto>> ListarPagosQrAsync(string token, CancellationToken cancellationToken = default)
    {
        using var request = CrearSolicitud(HttpMethod.Get, "api/eureka/qr/pagos", token);
        using var response = await httpClient.SendAsync(request, cancellationToken);
        await AsegurarExitoAsync(response, cancellationToken);
        return await response.Content.ReadFromJsonAsync<IReadOnlyList<PagoQrDto>>(cancellationToken: cancellationToken) ?? [];
    }

    public async Task<bool> AnularPagoQrAsync(string referencia, string token, CancellationToken cancellationToken = default)
    {
        using var request = CrearSolicitud(HttpMethod.Post, "api/eureka/qr/anular", token);
        request.Content = JsonContent.Create(new { referencia });
        using var response = await httpClient.SendAsync(request, cancellationToken);
        await AsegurarExitoAsync(response, cancellationToken);
        using var doc = await System.Text.Json.JsonDocument.ParseAsync(await response.Content.ReadAsStreamAsync(cancellationToken), cancellationToken: cancellationToken);
        return doc.RootElement.TryGetProperty("anulado", out var prop) && prop.GetBoolean();
    }

    public Task<PerfilDto> ObtenerPerfilAsync(string token, CancellationToken cancellationToken = default) =>
        EnviarAsync<PerfilDto>(HttpMethod.Get, "api/eureka/perfil", token, null, cancellationToken);

    public Task<EstablecimientoDto> RegistrarEstablecimientoAsync(RegistrarEstablecimientoRequest request, string token, CancellationToken cancellationToken = default) =>
        EnviarAsync<EstablecimientoDto>(HttpMethod.Post, "api/eureka/qr/establecimientos", token, JsonContent.Create(request), cancellationToken);

    public async Task<IReadOnlyList<CodigoQrDto>> ListarCodigosQrAsync(string token, CancellationToken cancellationToken = default) =>
        await EnviarAsync<List<CodigoQrDto>>(HttpMethod.Get, "api/eureka/qr/codigos", token, null, cancellationToken);

    public Task<CodigoQrDto> EmitirCodigoQrAsync(int idEstablecimiento, string token, CancellationToken cancellationToken = default) =>
        EnviarAsync<CodigoQrDto>(HttpMethod.Post, "api/eureka/qr/emitir", token, JsonContent.Create(new { idEstablecimiento }), cancellationToken);

    public async Task<IReadOnlyList<ClienteResumenDto>> ListarClientesAsync(string? filtro, string token, CancellationToken cancellationToken = default) =>
        await EnviarAsync<List<ClienteResumenDto>>(HttpMethod.Get,
            "api/eureka/admin/clientes" + (string.IsNullOrWhiteSpace(filtro) ? "" : "?filtro=" + Uri.EscapeDataString(filtro.Trim())),
            token, null, cancellationToken);

    public Task<ClienteDetalleDto> ObtenerClienteAsync(string codigo, string token, CancellationToken cancellationToken = default) =>
        EnviarAsync<ClienteDetalleDto>(HttpMethod.Get, $"api/eureka/admin/clientes/{Uri.EscapeDataString(codigo)}", token, null, cancellationToken);

    public Task<ClienteRegistradoDto> RegistrarClienteAsync(RegistrarClienteRequest solicitud, string token, CancellationToken cancellationToken = default) =>
        EnviarAsync<ClienteRegistradoDto>(HttpMethod.Post, "api/eureka/admin/clientes", token, JsonContent.Create(solicitud), cancellationToken);

    public Task<SolicitudPagoDto> CrearSolicitudPagoAsync(int idEstablecimiento, decimal importe, string token, CancellationToken cancellationToken = default) =>
        EnviarAsync<SolicitudPagoDto>(HttpMethod.Post, "api/eureka/qr/solicitudes", token, JsonContent.Create(new { idEstablecimiento, importe }), cancellationToken);

    public Task<SolicitudPagoDto> ResolverSolicitudPagoAsync(string tokenSolicitud, string token, CancellationToken cancellationToken = default) =>
        EnviarAsync<SolicitudPagoDto>(HttpMethod.Get, $"api/eureka/qr/solicitudes/{Uri.EscapeDataString(tokenSolicitud.Trim())}", token, null, cancellationToken);

    public Task<LecturaQrDto> LeerQrAsync(byte[] imagen, string token, CancellationToken cancellationToken = default) =>
        EnviarAsync<LecturaQrDto>(HttpMethod.Post, "api/eureka/qr/leer", token,
            JsonContent.Create(new { imagenBase64 = Convert.ToBase64String(imagen) }), cancellationToken);

    public Task<ComprobanteQrDto> ObtenerComprobanteQrAsync(string referencia, string token, CancellationToken cancellationToken = default) =>
        EnviarAsync<ComprobanteQrDto>(HttpMethod.Get, $"api/eureka/qr/pagos/{Uri.EscapeDataString(referencia)}", token, null, cancellationToken);

    private async Task<T> EnviarAsync<T>(HttpMethod metodo, string ruta, string token, HttpContent? contenido, CancellationToken cancellationToken)
    {
        using var request = CrearSolicitud(metodo, ruta, token);
        request.Content = contenido;
        using var response = await httpClient.SendAsync(request, cancellationToken);
        await AsegurarExitoAsync(response, cancellationToken);
        return await response.Content.ReadFromJsonAsync<T>(cancellationToken: cancellationToken)
            ?? throw new InvalidDataException("El servidor devolvió una respuesta vacía.");
    }

    /// <summary>Como EnsureSuccessStatusCode, pero con el mensaje {"error": "..."} que envía la API.</summary>
    private static async Task AsegurarExitoAsync(HttpResponseMessage response, CancellationToken cancellationToken)
    {
        if (response.IsSuccessStatusCode) return;
        string? mensaje = null;
        try
        {
            var cuerpo = await response.Content.ReadAsStringAsync(cancellationToken);
            using var doc = System.Text.Json.JsonDocument.Parse(cuerpo);
            if (doc.RootElement.ValueKind == System.Text.Json.JsonValueKind.Object
                && doc.RootElement.TryGetProperty("error", out var error))
                mensaje = error.GetString();
        }
        catch (System.Text.Json.JsonException) { }
        mensaje ??= response.StatusCode switch
        {
            System.Net.HttpStatusCode.Unauthorized => "La sesión caducó. Inicie sesión nuevamente.",
            System.Net.HttpStatusCode.Forbidden => "Esta operación requiere el rol ADMIN.",
            System.Net.HttpStatusCode.NotFound => "Recurso no encontrado.",
            >= System.Net.HttpStatusCode.InternalServerError => "El servidor de EurekaBank tuvo un problema y no completó la operación. Inténtelo en unos minutos.",
            _ => $"El servidor rechazó la solicitud (HTTP {(int)response.StatusCode})."
        };
        throw new HttpRequestException(mensaje, null, response.StatusCode);
    }

    private HttpRequestMessage CrearSolicitud(HttpMethod metodo, string ruta, string? token)
    {
        var uri = _activeBaseUri is not null ? new Uri(_activeBaseUri, ruta) : new Uri(ruta, UriKind.RelativeOrAbsolute);
        var request = new HttpRequestMessage(metodo, uri);
        if (!string.IsNullOrWhiteSpace(token))
            request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", token);
        return request;
    }
}
