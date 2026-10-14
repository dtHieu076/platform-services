using System.Net.Http.Json;
using WorkflowPlatform.Sdk.Api.Exceptions;
using WorkflowPlatform.Sdk.Dto.Process;
using WorkflowPlatform.Sdk.Transport;

namespace WorkflowPlatform.Sdk.Client.Operations;

internal sealed class ProcessInstanceOperations : IProcessInstanceOperations
{
    private readonly HttpClient _http;

    public ProcessInstanceOperations(HttpClient http) => _http = http;

    public async Task<ProcessInstanceResponse> StartAsync(
        StartProcessInstanceRequest request, CancellationToken ct = default)
    {
        ArgumentNullException.ThrowIfNull(request);
        ArgumentException.ThrowIfNullOrWhiteSpace(request.ProcessKey);

        using var content = JsonContent.Create(request, options: JsonDefaults.Options);
        using var response = await _http.PostAsync("process-instances", content, ct);
        var body = await response.Content.ReadAsStringAsync(ct);

        return EnvelopeParser.Parse<ProcessInstanceResponse>(response, body)
            ?? throw new PlatformException((int)response.StatusCode, "NULL_DATA",
                "Empty response data");
    }

    public async Task<ProcessInstanceDetailResponse> GetAsync(
        string instanceId, CancellationToken ct = default)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(instanceId);

        using var response = await _http.GetAsync($"process-instances/{instanceId}", ct);
        var body = await response.Content.ReadAsStringAsync(ct);

        return EnvelopeParser.Parse<ProcessInstanceDetailResponse>(response, body)
            ?? throw new PlatformException((int)response.StatusCode, "NULL_DATA",
                "Empty response data");
    }

    public async Task<CancelInstanceResponse> CancelAsync(
        string instanceId, CancelInstanceRequest request, CancellationToken ct = default)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(instanceId);
        ArgumentNullException.ThrowIfNull(request);
        ArgumentException.ThrowIfNullOrWhiteSpace(request.Reason);

        using var content = JsonContent.Create(request, options: JsonDefaults.Options);
        using var response = await _http.PostAsync(
            $"process-instances/{instanceId}/terminate", content, ct);
        var body = await response.Content.ReadAsStringAsync(ct);

        return EnvelopeParser.Parse<CancelInstanceResponse>(response, body)
            ?? throw new PlatformException((int)response.StatusCode, "NULL_DATA",
                "Empty response data");
    }

    public async Task<string> GetBpmnXmlAsync(string instanceId, CancellationToken ct = default)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(instanceId);

        using var response = await _http.GetAsync($"process-instances/{instanceId}/bpmn", ct);
        var body = await response.Content.ReadAsStringAsync(ct);

        return EnvelopeParser.Parse<string>(response, body) ?? string.Empty;
    }

    public async Task<ProcessInstanceHistoryResponse> GetHistoryAsync(
        string instanceId, CancellationToken ct = default)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(instanceId);

        using var response = await _http.GetAsync(
            $"process-instances/{instanceId}/history", ct);
        var body = await response.Content.ReadAsStringAsync(ct);

        return EnvelopeParser.Parse<ProcessInstanceHistoryResponse>(response, body)
            ?? throw new PlatformException((int)response.StatusCode, "NULL_DATA",
                "Empty response data");
    }
}