namespace WorkflowPlatform.Sdk.Transport;

public static class CorrelationContext
{
    public const string HeaderName = "X-Correlation-Id";
    public const string MdcKey = "sdk.correlationId";

    private static readonly AsyncLocal<string?> _current = new();

    public static string? Current => _current.Value;

    public static string CurrentOr(string fallback) => _current.Value ?? fallback;

    public static Scope Set(string correlationId)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(correlationId);
        var previous = _current.Value;
        _current.Value = correlationId;
        return new Scope(previous);
    }

    public static Scope SetIfAbsent()
        => SetIfAbsent(Guid.NewGuid().ToString());

    public static Scope SetIfAbsent(string fallback)
    {
        var existing = _current.Value;
        if (existing is not null) return new Scope(existing);
        _current.Value = fallback;
        return new Scope(null);
    }

    public sealed class Scope : IDisposable
    {
        private readonly string? _previous;
        private bool _disposed;

        internal Scope(string? previous) => _previous = previous;

        public void Dispose()
        {
            if (_disposed) return;
            _disposed = true;
            _current.Value = _previous;
        }
    }
}