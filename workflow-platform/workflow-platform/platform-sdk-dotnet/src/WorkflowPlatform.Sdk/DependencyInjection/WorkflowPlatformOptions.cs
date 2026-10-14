namespace WorkflowPlatform.Sdk.DependencyInjection;

public sealed class WorkflowPlatformOptions
{
    public string Url { get; set; } = string.Empty;
    public string ApiVersion { get; set; } = "v1";
    public string ApiKey { get; set; } = string.Empty;
    public string Environment { get; set; } = "dev";
    public TimeSpan DefaultTimeout { get; set; } = TimeSpan.FromSeconds(15);

    public RetryOptions Retry { get; set; } = new();
    public WebSocketOptions WebSocket { get; set; } = new();
    public WorkerIdentityOptions Worker { get; set; } = new();
}

public sealed class RetryOptions
{
    public int MaxAttempts { get; set; } = 3;
    public TimeSpan InitialBackoff { get; set; } = TimeSpan.FromMilliseconds(500);
    public double Multiplier { get; set; } = 2.0;
    public TimeSpan MaxBackoff { get; set; } = TimeSpan.FromSeconds(30);
    public double Jitter { get; set; } = 0.2;
}

public sealed class WebSocketOptions
{
    public TimeSpan HeartbeatInterval { get; set; } = TimeSpan.FromSeconds(30);
    public TimeSpan ReconnectInitialDelay { get; set; } = TimeSpan.FromSeconds(1);
    public TimeSpan ReconnectMaxDelay { get; set; } = TimeSpan.FromSeconds(30);
}

public sealed class WorkerIdentityOptions
{
    public string? ServiceName { get; set; }
    public string? PodName { get; set; }
    public string? Version { get; set; }
    public string? Zone { get; set; }
}