using WorkflowPlatform.Sdk.Api.Exceptions;

namespace WorkflowPlatform.Sdk.Transport.Retry;

public sealed record RetryPolicy
{
    public int MaxAttempts { get; init; } = 3;
    public TimeSpan InitialBackoff { get; init; } = TimeSpan.FromMilliseconds(500);
    public double Multiplier { get; init; } = 2.0;
    public TimeSpan MaxBackoff { get; init; } = TimeSpan.FromSeconds(30);
    public double Jitter { get; init; } = 0.2;

    public static RetryPolicy Default => new();
    public static RetryPolicy NoRetry => new() { MaxAttempts = 1 };

    public TimeSpan BaseBackoff(int attempt)
    {
        if (attempt <= 1) return TimeSpan.Zero;
        var ms = InitialBackoff.TotalMilliseconds * Math.Pow(Multiplier, attempt - 2);
        var capped = Math.Min(ms, MaxBackoff.TotalMilliseconds);
        return TimeSpan.FromMilliseconds(Math.Max(0, capped));
    }

    public TimeSpan NextBackoff(int attempt)
    {
        var baseDelay = BaseBackoff(attempt);
        if (baseDelay == TimeSpan.Zero || Jitter <= 0) return baseDelay;
        var factor = 1.0 + Jitter * (Random.Shared.NextDouble() * 2.0 - 1.0);
        return TimeSpan.FromMilliseconds(Math.Max(0, baseDelay.TotalMilliseconds * factor));
    }

    public bool IsRetryable(PlatformException ex)
    {
        if (ex is PlatformAuthException) return false;
        if (ex.HttpStatus == -1) return true;
        if (ex.HttpStatus is 429 or 500 or 502 or 503 or 504) return true;
        return false;
    }
}