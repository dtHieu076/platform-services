using System.Net.Http.Json;
using WorkflowPlatform.Sdk.Api.Exceptions;
using WorkflowPlatform.Sdk.Dto.UserTask;
using WorkflowPlatform.Sdk.Transport;

namespace WorkflowPlatform.Sdk.Client.Operations;

internal sealed class UserTaskOperations : IUserTaskOperations
{
    private readonly HttpClient _http;

    public UserTaskOperations(HttpClient http) => _http = http;

    public async Task<UserTaskResponse> GetByKeyAsync(
        long userTaskKey, CancellationToken ct = default)
    {
        using var response = await _http.GetAsync($"user-tasks/{userTaskKey}", ct);
        var body = await response.Content.ReadAsStringAsync(ct);

        return EnvelopeParser.Parse<UserTaskResponse>(response, body)
            ?? throw new PlatformException((int)response.StatusCode, "NULL_DATA",
                "Empty response data");
    }

    public async Task<IReadOnlyList<UserTaskResponse>> ListAsync(
        string? assignee = null,
        string? candidateGroup = null,
        string? bpmnProcessId = null,
        string? state = null,
        CancellationToken ct = default)
    {
        var query = new List<string>();
        if (!string.IsNullOrWhiteSpace(assignee))
            query.Add($"assignee={Uri.EscapeDataString(assignee)}");
        if (!string.IsNullOrWhiteSpace(candidateGroup))
            query.Add($"candidateGroup={Uri.EscapeDataString(candidateGroup)}");
        if (!string.IsNullOrWhiteSpace(bpmnProcessId))
            query.Add($"bpmnProcessId={Uri.EscapeDataString(bpmnProcessId)}");
        if (!string.IsNullOrWhiteSpace(state))
            query.Add($"state={Uri.EscapeDataString(state)}");

        var url = query.Count == 0 ? "user-tasks" : $"user-tasks?{string.Join("&", query)}";
        using var response = await _http.GetAsync(url, ct);
        var body = await response.Content.ReadAsStringAsync(ct);

        return EnvelopeParser.Parse<List<UserTaskResponse>>(response, body)
            ?? new List<UserTaskResponse>();
    }

    public async Task<UserTaskResponse> ClaimAsync(
        long userTaskKey, AssignUserTaskRequest request, CancellationToken ct = default)
    {
        ArgumentNullException.ThrowIfNull(request);
        using var content = JsonContent.Create(request, options: JsonDefaults.Options);
        using var response = await _http.PostAsync($"user-tasks/{userTaskKey}/claim", content, ct);
        var body = await response.Content.ReadAsStringAsync(ct);

        return EnvelopeParser.Parse<UserTaskResponse>(response, body)
            ?? throw new PlatformException((int)response.StatusCode, "NULL_DATA",
                "Empty response data");
    }

    public async Task<UserTaskResponse> UnclaimAsync(
        long userTaskKey, AssignUserTaskRequest request, CancellationToken ct = default)
    {
        ArgumentNullException.ThrowIfNull(request);
        using var content = JsonContent.Create(request, options: JsonDefaults.Options);
        using var response = await _http.PostAsync(
            $"user-tasks/{userTaskKey}/unclaim", content, ct);
        var body = await response.Content.ReadAsStringAsync(ct);

        return EnvelopeParser.Parse<UserTaskResponse>(response, body)
            ?? throw new PlatformException((int)response.StatusCode, "NULL_DATA",
                "Empty response data");
    }

    public async Task<UserTaskResponse> CompleteAsync(
        long userTaskKey, CompleteUserTaskRequest request, CancellationToken ct = default)
    {
        ArgumentNullException.ThrowIfNull(request);
        using var content = JsonContent.Create(request, options: JsonDefaults.Options);
        using var response = await _http.PostAsync(
            $"user-tasks/{userTaskKey}/complete", content, ct);
        var body = await response.Content.ReadAsStringAsync(ct);

        return EnvelopeParser.Parse<UserTaskResponse>(response, body)
            ?? throw new PlatformException((int)response.StatusCode, "NULL_DATA",
                "Empty response data");
    }
}