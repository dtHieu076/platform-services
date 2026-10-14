using System.Net.Http.Json;
using WorkflowPlatform.Sdk.Api.Exceptions;
using WorkflowPlatform.Sdk.Dto.Message;
using WorkflowPlatform.Sdk.Transport;

namespace WorkflowPlatform.Sdk.Client.Operations;

internal sealed class MessageOperations : IMessageOperations
{
    private readonly HttpClient _http;

    public MessageOperations(HttpClient http) => _http = http;

    public async Task<PublishMessageResponse> PublishAsync(
        PublishMessageRequest request, CancellationToken ct = default)
    {
        ArgumentNullException.ThrowIfNull(request);
        ArgumentException.ThrowIfNullOrWhiteSpace(request.Name);

        using var content = JsonContent.Create(request, options: JsonDefaults.Options);
        using var response = await _http.PostAsync("messages/publish", content, ct);
        var body = await response.Content.ReadAsStringAsync(ct);

        return EnvelopeParser.Parse<PublishMessageResponse>(response, body)
            ?? throw new PlatformException((int)response.StatusCode, "NULL_DATA",
                "Empty response data");
    }
}