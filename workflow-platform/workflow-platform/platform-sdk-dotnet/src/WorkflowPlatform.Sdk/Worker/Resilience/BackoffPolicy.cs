namespace WorkflowPlatform.Sdk.Worker.Resilience;

public sealed record BackoffPolicy
{
    public TimeSpan Initial { get; init; } = TimeSpan.FromSeconds(1);
    public double Multiplier { get; init; } = 2.0;
    public TimeSpan Cap { get; init; } = TimeSpan.FromSeconds(30);
    public double Jitter { get; init; } = 0.2;

    public static BackoffPolicy Default => new();

    public TimeSpan BaseDelay(int attempt)
    {
        if (attempt <= 0) return TimeSpan.Zero;
        var ms = Initial.TotalMilliseconds * Math.Pow(Multiplier, attempt - 1);
        return TimeSpan.FromMilliseconds(Math.Min(ms, Cap.TotalMilliseconds));
    }

    public TimeSpan NextDelay(int attempt)
    {
        var baseDelay = BaseDelay(attempt);
        if (baseDelay == TimeSpan.Zero || Jitter <= 0) return baseDelay;
        var factor = 1.0 + Jitter * (Random.Shared.NextDouble() * 2.0 - 1.0);
        return TimeSpan.FromMilliseconds(Math.Max(0, baseDelay.TotalMilliseconds * factor));
    }
}