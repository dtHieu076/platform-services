namespace WorkflowPlatform.Sdk.Worker;

public sealed class WorkerConfig
{
    public required string WorkerId { get; init; }
    public string? ServiceName { get; init; }
    public string? PodName { get; init; }
    public string? Version { get; init; }
    public string? Zone { get; init; }
    public required IReadOnlyList<string> Topics { get; init; }
    public required int MaxJobsActive { get; init; }
    public required long JobTimeoutMs { get; init; }

    public IReadOnlyDictionary<string, object?> ToMetadata()
    {
        var md = new Dictionary<string, object?>();
        if (!string.IsNullOrWhiteSpace(ServiceName)) md["serviceName"] = ServiceName;
        if (!string.IsNullOrWhiteSpace(PodName)) md["podName"] = PodName;
        if (!string.IsNullOrWhiteSpace(Version)) md["version"] = Version;
        if (!string.IsNullOrWhiteSpace(Zone)) md["zone"] = Zone;
        md["startedAt"] = DateTimeOffset.UtcNow.ToString("O");
        md["sdkVersion"] = typeof(WorkerConfig).Assembly.GetName().Version?.ToString() ?? "unknown";
        return md;
    }
}