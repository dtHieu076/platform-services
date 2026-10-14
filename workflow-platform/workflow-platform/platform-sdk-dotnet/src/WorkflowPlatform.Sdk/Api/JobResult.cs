using System.Text.Json;
using WorkflowPlatform.Sdk.Transport;

namespace WorkflowPlatform.Sdk.Api;

public abstract record JobResult
{
    public static CompleteResult Complete(IReadOnlyDictionary<string, object?>? variables = null)
        => new(variables ?? new Dictionary<string, object?>());

    public static CompleteResult Complete(object? variables)
        => new(ToDictionary(variables));

    public static FailResult Fail(string message, string? details = null)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(message);
        return new FailResult(message, details, null);
    }

    public static BpmnErrorResult BpmnError(
        string code, string message, IReadOnlyDictionary<string, object?>? variables = null)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(code);
        ArgumentException.ThrowIfNullOrWhiteSpace(message);
        return new BpmnErrorResult(code, message, variables ?? new Dictionary<string, object?>());
    }

    private static IReadOnlyDictionary<string, object?> ToDictionary(object? obj)
    {
        if (obj is null) return new Dictionary<string, object?>();
        if (obj is IReadOnlyDictionary<string, object?> ro) return ro;
        if (obj is IDictionary<string, object?> d) return new Dictionary<string, object?>(d);

        var json = JsonSerializer.Serialize(obj, JsonDefaults.Options);
        return JsonSerializer.Deserialize<Dictionary<string, object?>>(json, JsonDefaults.Options)
            ?? new Dictionary<string, object?>();
    }
}

public sealed record CompleteResult(IReadOnlyDictionary<string, object?> Variables) : JobResult;

public sealed record FailResult(string Message, string? Details, TimeSpan? RetryBackoff) : JobResult;

public sealed record BpmnErrorResult(
    string Code,
    string Message,
    IReadOnlyDictionary<string, object?> Variables) : JobResult;