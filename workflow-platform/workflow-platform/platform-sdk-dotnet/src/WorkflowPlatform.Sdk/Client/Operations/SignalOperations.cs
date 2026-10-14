using System.Net.Http.Json;
using WorkflowPlatform.Sdk.Api.Exceptions;
using WorkflowPlatform.Sdk.Dto.Signal;
using WorkflowPlatform.Sdk.Transport;

namespace WorkflowPlatform.Sdk.Client.Operations;

internal sealed class SignalOperations : ISignalOperations
{
    private readonly HttpClient _http;

    public SignalOperations(HttpClient http) => _http = http;

    public async Task<BroadcastSignalResponse> BroadcastAsync(
        BroadcastSignalRequest request, CancellationToken ct = default)
    {
        ArgumentNullException.ThrowIfNull(request);
        ArgumentException.ThrowIfNullOrWhiteSpace(request.Name);

        using var content = JsonContent.Create(request, options: JsonDefaults.Options);
        using var response = await _http.PostAsync("signals/broadcast", content, ct);
        var body = await response.Content.ReadAsStringAsync(ct);

        return EnvelopeParser.Parse<BroadcastSignalResponse>(response, body)
            ?? throw new PlatformException((int)response.StatusCode, "NULL_DATA",
                "Empty response data");
    }
}