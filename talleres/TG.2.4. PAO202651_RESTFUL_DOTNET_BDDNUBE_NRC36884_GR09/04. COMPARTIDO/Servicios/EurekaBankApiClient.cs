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
            try
            {
                var urlCompleta = new Uri(cand, "api/eureka/login");
                using var cts = CancellationTokenSource.CreateLinkedTokenSource(cancellationToken);
                cts.CancelAfter(TimeSpan.FromSeconds(3));
                using var response = await httpClient.PostAsJsonAsync(urlCompleta, request, cts.Token);
                response.EnsureSuccessStatusCode();
                var loginResponse = await response.Content.ReadFromJsonAsync<LoginResponse>(cancellationToken: cancellationToken)
                    ?? throw new InvalidDataException("El servidor devolvió una respuesta de inicio de sesión vacía.");
                _activeBaseUri = cand;
                return loginResponse;
            }
            catch (HttpRequestException ex)
            {
                ultimoError = ex;
            }
            catch (OperationCanceledException) when (!cancellationToken.IsCancellationRequested)
            {
                ultimoError = new HttpRequestException($"Tiempo de espera agotado al conectar a {cand}.");
            }
        }

        if (ultimoError is not null) throw ultimoError;
        throw new HttpRequestException("No se pudo conectar a ningún servidor EurekaBank.");
    }

    public async Task<IReadOnlyList<CuentaDto>> ConsultarCuentasAsync(string token, CancellationToken cancellationToken = default)
    {
        using var request = CrearSolicitud(HttpMethod.Get, "api/eureka/cuentas", token);
        using var response = await httpClient.SendAsync(request, cancellationToken);
        response.EnsureSuccessStatusCode();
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
        response.EnsureSuccessStatusCode();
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
        response.EnsureSuccessStatusCode();
        return await response.Content.ReadFromJsonAsync<DepositoResponse>(cancellationToken: cancellationToken)
            ?? throw new InvalidDataException("El servidor devolvió una respuesta de depósito vacía.");
    }

    public async Task<RetiroResponse> RetirarAsync(RetiroRequest request, string token, CancellationToken cancellationToken = default)
    {
        using var mensaje = CrearSolicitud(HttpMethod.Post, "api/eureka/retiros", token);
        mensaje.Content = JsonContent.Create(request);
        using var response = await httpClient.SendAsync(mensaje, cancellationToken);
        response.EnsureSuccessStatusCode();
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
        response.EnsureSuccessStatusCode();
        return await response.Content.ReadFromJsonAsync<TransferenciaResponse>(cancellationToken: cancellationToken)
            ?? throw new InvalidDataException("El servidor devolvió una respuesta de transferencia vacía.");
    }

    public async Task CerrarSesionAsync(string? token, CancellationToken cancellationToken = default)
    {
        using var request = CrearSolicitud(HttpMethod.Post, "api/eureka/logout", token);
        using var response = await httpClient.SendAsync(request, cancellationToken);
        response.EnsureSuccessStatusCode();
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
