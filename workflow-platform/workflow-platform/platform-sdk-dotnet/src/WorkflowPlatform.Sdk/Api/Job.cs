using System.Text.Json;
using WorkflowPlatform.Sdk.Api.Exceptions;
using WorkflowPlatform.Sdk.Transport;

namespace WorkflowPlatform.Sdk.Api;

public sealed class Job
{
    private readonly IReadOnlyDictionary<string, object?> _variables;

    public Job(
        JobKey key,
        string topicName,
        IReadOnlyDictionary<string, object?>? variables = null,
        string? processInstanceId = null,
        string? processKey = null,
        int? processVersion = null,
        string? elementId = null,
        string? elementName = null,
        long? elementInstanceKey = null,
        DateTimeOffset? deadline = null,
        int? retryCount = null,
        string? correlationId = null)
    {
        ArgumentNullException.ThrowIfNull(topicName);
        Key = key;
        TopicName = topicName;
        _variables = variables ?? new Dictionary<string, object?>();
        ProcessInstanceId = processInstanceId;
        ProcessKey = processKey;
        ProcessVersion = processVersion;
        ElementId = elementId;
        ElementName = elementName;
        ElementInstanceKey = elementInstanceKey;
        Deadline = deadline;
        RetryCount = retryCount;
        CorrelationId = correlationId;
    }

    public JobKey Key { get; }
    public string TopicName { get; }
    public IReadOnlyDictionary<string, object?> Variables => _variables;
    public string? ProcessInstanceId { get; }
    public string? ProcessKey { get; }
    public int? ProcessVersion { get; }
    public string? ElementId { get; }
    public string? ElementName { get; }
    public long? ElementInstanceKey { get; }
    public DateTimeOffset? Deadline { get; }
    public int? RetryCount { get; }
    public string? CorrelationId { get; }

    public bool HasVariable(string name) => _variables.ContainsKey(name);

    public T GetRequired<T>(string name)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(name);
        if (!_variables.TryGetValue(name, out var raw) || raw is null)
            throw new MissingVariableException(name, _variables.Keys.ToList(), Key.Value);
        return Coerce<T>(name, raw);
    }

    public T? Get<T>(string name, T? defaultValue = default)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(name);
        if (!_variables.TryGetValue(name, out var raw) || raw is null) return defaultValue;
        return Coerce<T>(name, raw);
    }

    public bool TryGet<T>(string name, out T? value)
    {
        value = default;
        if (!_variables.TryGetValue(name, out var raw) || raw is null) return false;
        try
        {
            value = Coerce<T>(name, raw);
            return true;
        }
        catch
        {
            return false;
        }
    }

    public T GetAs<T>() where T : class
    {
        try
        {
            var json = JsonSerializer.Serialize(_variables, JsonDefaults.Options);
            return JsonSerializer.Deserialize<T>(json, JsonDefaults.Options)
                ?? throw new InvalidOperationException("Deserialization returned null");
        }
        catch (Exception ex)
        {
            throw new VariableTypeException(
                $"Cannot deserialize variables into {typeof(T).Name}: {ex.Message}",
                "<root>", _variables, typeof(T), Key.Value, ex);
        }
    }

    private T Coerce<T>(string name, object? raw)
    {
        if (raw is T typed) return typed;

        try
        {
            if (raw is JsonElement el)
                return el.Deserialize<T>(JsonDefaults.Options)
                    ?? throw new InvalidOperationException("Deserialization returned null");

            var json = JsonSerializer.Serialize(raw, JsonDefaults.Options);
            return JsonSerializer.Deserialize<T>(json, JsonDefaults.Options)
                ?? throw new InvalidOperationException("Deserialization returned null");
        }
        catch (Exception ex)
        {
            throw new VariableTypeException(
                $"Cannot convert variable '{name}' to {typeof(T).Name}. Received: {Describe(raw)}",
                name, raw, typeof(T), Key.Value, ex);
        }
    }

    private static string Describe(object? v) => v is null ? "null" : $"'{v}' (type: {v.GetType().Name})";
}