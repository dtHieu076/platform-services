namespace WorkflowPlatform.Sdk.Api.Exceptions;

public sealed class CircuitOpenException : PlatformException
{
    public DateTimeOffset RetryAfter { get; }
    public int FailureCount { get; }

    public CircuitOpenException(string message, DateTimeOffset retryAfter, int failureCount)
        : base(-1, "CIRCUIT_OPEN", message)
    {
        RetryAfter = retryAfter;
        FailureCount = failureCount;
    }

    public TimeSpan RetryAfterDuration
    {
        get
        {
            var remaining = RetryAfter - DateTimeOffset.UtcNow;
            return remaining < TimeSpan.Zero ? TimeSpan.Zero : remaining;
        }
    }
}