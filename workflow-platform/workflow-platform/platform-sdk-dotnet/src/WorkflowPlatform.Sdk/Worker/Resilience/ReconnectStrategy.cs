namespace WorkflowPlatform.Sdk.Worker.Resilience;

public sealed class ReconnectStrategy
{
    private readonly BackoffPolicy _backoff;
    private int _consecutiveFailures;
    private readonly object _lock = new();

    public ReconnectStrategy(BackoffPolicy backoff) => _backoff = backoff;

    public int ConsecutiveFailures
    {
        get { lock (_lock) return _consecutiveFailures; }
    }

    public void RecordSuccess()
    {
        lock (_lock) _consecutiveFailures = 0;
    }

    public void RecordFailure()
    {
        lock (_lock) _consecutiveFailures++;
    }

    public TimeSpan NextBackoff()
    {
        lock (_lock)
        {
            if (_consecutiveFailures == 0) return TimeSpan.Zero;
            return _backoff.NextDelay(_consecutiveFailures);
        }
    }
}