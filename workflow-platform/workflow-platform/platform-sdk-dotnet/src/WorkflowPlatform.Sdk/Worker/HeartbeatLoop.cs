using Microsoft.Extensions.Logging;

namespace WorkflowPlatform.Sdk.Worker;

public sealed class HeartbeatLoop : IAsyncDisposable
{
    private readonly string _workerId;
    private readonly IJobStream _stream;
    private readonly JobDispatcher _dispatcher;
    private readonly TimeSpan _interval;
    private readonly ILogger<HeartbeatLoop>? _logger;
    private CancellationTokenSource? _cts;
    private Task? _runTask;

    public HeartbeatLoop(
        string workerId, IJobStream stream, JobDispatcher dispatcher,
        TimeSpan interval, ILogger<HeartbeatLoop>? logger = null)
    {
        _workerId = workerId;
        _stream = stream;
        _dispatcher = dispatcher;
        _interval = interval;
        _logger = logger;
    }

    public Task StartAsync(CancellationToken ct)
    {
        _cts = CancellationTokenSource.CreateLinkedTokenSource(ct);
        _runTask = Task.Run(() => RunLoopAsync(_cts.Token), _cts.Token);
        _logger?.LogInformation("heartbeat_loop_started workerId={WorkerId} interval={Interval}",
            _workerId, _interval);
        return Task.CompletedTask;
    }

    public async Task StopAsync()
    {
        _cts?.Cancel();
        if (_runTask is not null)
        {
            try { await _runTask.WaitAsync(TimeSpan.FromSeconds(5)); }
            catch { /* timeout */ }
        }
        _logger?.LogInformation("heartbeat_loop_stopped workerId={WorkerId}", _workerId);
    }

    private async Task RunLoopAsync(CancellationToken ct)
    {
        using var timer = new PeriodicTimer(_interval);
        while (await timer.WaitForNextTickAsync(ct))
        {
            try
            {
                var active = _dispatcher.ActiveJobKeys;
                _stream.ReportHeartbeat(active);
                _logger?.LogDebug("heartbeat_sent workerId={WorkerId} active={Count}",
                    _workerId, active.Count);
            }
            catch (Exception ex)
            {
                _logger?.LogWarning(ex, "heartbeat_failed workerId={WorkerId}", _workerId);
            }
        }
    }

    public async ValueTask DisposeAsync()
    {
        await StopAsync();
        _cts?.Dispose();
    }
}