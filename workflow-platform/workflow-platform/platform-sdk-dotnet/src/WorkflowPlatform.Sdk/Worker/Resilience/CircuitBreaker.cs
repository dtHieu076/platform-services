using Microsoft.Extensions.Logging;
using WorkflowPlatform.Sdk.Api.Exceptions;

namespace WorkflowPlatform.Sdk.Worker.Resilience;

public sealed class CircuitBreaker
{
    public enum State { Closed, Open, HalfOpen }

    private readonly int _failureThreshold;
    private readonly TimeSpan _initialRecoveryDelay;
    private readonly TimeSpan _maxRecoveryDelay;
    private readonly double _recoveryMultiplier;
    private readonly string _workerId;
    private readonly ILogger<CircuitBreaker>? _logger;

    private readonly object _lock = new();
    private State _state = State.Closed;
    private int _failureCount;
    private int _openIteration;
    private DateTimeOffset _nextRetryAt;

    public CircuitBreaker(
        string workerId,
        int failureThreshold = 20,
        TimeSpan? initialRecoveryDelay = null,
        TimeSpan? maxRecoveryDelay = null,
        double recoveryMultiplier = 2.0,
        ILogger<CircuitBreaker>? logger = null)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(workerId);
        _workerId = workerId;
        _failureThreshold = failureThreshold;
        _initialRecoveryDelay = initialRecoveryDelay ?? TimeSpan.FromSeconds(60);
        _maxRecoveryDelay = maxRecoveryDelay ?? TimeSpan.FromSeconds(600);
        _recoveryMultiplier = recoveryMultiplier;
        _logger = logger;
    }

    public State Current
    {
        get { lock (_lock) return _state; }
    }

    public void BeforeAttempt()
    {
        lock (_lock)
        {
            if (_state != State.Open) return;
            var now = DateTimeOffset.UtcNow;
            if (now < _nextRetryAt)
                throw new CircuitOpenException(
                    $"Circuit is OPEN for worker={_workerId}; next probe at {_nextRetryAt}",
                    _nextRetryAt, _failureCount);

            _state = State.HalfOpen;
            _logger?.LogInformation("worker={WorkerId} — circuit HALF_OPEN, permitting probe", _workerId);
        }
    }

    public void RecordSuccess()
    {
        lock (_lock)
        {
            if (_state == State.Closed)
            {
                _failureCount = 0;
                return;
            }
            if (_state == State.HalfOpen)
            {
                _state = State.Closed;
                _failureCount = 0;
                _openIteration = 0;
                _logger?.LogInformation("worker={WorkerId} — circuit CLOSED (recovered)", _workerId);
            }
        }
    }

    public void RecordFailure()
    {
        lock (_lock)
        {
            if (_state == State.HalfOpen)
            {
                OpenCircuit();
                return;
            }
            if (_state == State.Closed)
            {
                _failureCount++;
                if (_failureCount >= _failureThreshold) OpenCircuit();
            }
        }
    }

    private void OpenCircuit()
    {
        _openIteration++;
        var ms = _initialRecoveryDelay.TotalMilliseconds *
                 Math.Pow(_recoveryMultiplier, _openIteration - 1);
        var capped = Math.Min(ms, _maxRecoveryDelay.TotalMilliseconds);
        _nextRetryAt = DateTimeOffset.UtcNow.AddMilliseconds(capped);
        _state = State.Open;
        _logger?.LogError(
            "worker={WorkerId} — circuit OPEN (iteration={Iter}, failures={Failures}); next probe at {Next}",
            _workerId, _openIteration, _failureCount, _nextRetryAt);
    }
}