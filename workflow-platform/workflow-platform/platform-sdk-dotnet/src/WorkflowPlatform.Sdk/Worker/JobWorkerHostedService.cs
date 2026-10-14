using Microsoft.Extensions.Hosting;
using Microsoft.Extensions.Logging;
using Microsoft.Extensions.Options;
using WorkflowPlatform.Sdk.DependencyInjection;
using WorkflowPlatform.Sdk.Worker.Resilience;

namespace WorkflowPlatform.Sdk.Worker;

public sealed class JobWorkerHostedService : BackgroundService
{
    private readonly IServiceProvider _services;
    private readonly IReadOnlyList<JobWorkerRegistration> _registrations;
    private readonly WorkflowPlatformOptions _options;
    private readonly ILogger<JobWorkerHostedService>? _logger;

    private readonly List<WorkerRuntime> _runtimes = new();

    public JobWorkerHostedService(
        IServiceProvider services,
        IEnumerable<JobWorkerRegistration> registrations,
        IOptions<WorkflowPlatformOptions> options,
        ILogger<JobWorkerHostedService>? logger = null)
    {
        _services = services;
        _registrations = registrations.ToList();
        _options = options.Value;
        _logger = logger;
    }

    protected override async Task ExecuteAsync(CancellationToken stoppingToken)
    {
        if (_registrations.Count == 0)
        {
            _logger?.LogInformation("No @JobWorker registered — worker host idle");
            return;
        }

        var wsUrl = DeriveWsUrl(_options.Url, _options.ApiVersion);
        _logger?.LogInformation("Starting {Count} worker(s) at {WsUrl}",
            _registrations.Count, wsUrl);

        foreach (var reg in _registrations)
        {
            var workerId = string.IsNullOrWhiteSpace(reg.WorkerId)
                ? GenerateWorkerId(_options.Worker.ServiceName, reg.Topic)
                : reg.WorkerId;

            var config = new WorkerConfig
            {
                WorkerId = workerId,
                ServiceName = _options.Worker.ServiceName,
                PodName = _options.Worker.PodName,
                Version = _options.Worker.Version,
                Zone = _options.Worker.Zone,
                Topics = new[] { reg.Topic },
                MaxJobsActive = reg.MaxJobsActive,
                JobTimeoutMs = reg.JobTimeoutMs,
            };

            var circuit = new CircuitBreaker(workerId);
            var reconnect = new ReconnectStrategy(new BackoffPolicy
            {
                Initial = _options.WebSocket.ReconnectInitialDelay,
                Cap = _options.WebSocket.ReconnectMaxDelay,
            });

            var stream = new WebSocketJobStream(
                config, wsUrl, _options.ApiKey, _options.Environment, reconnect, circuit);

            var dispatcher = new JobDispatcher(
                workerId, stream, _services, new[] { reg });

            var heartbeat = new HeartbeatLoop(
                workerId, stream, dispatcher, _options.WebSocket.HeartbeatInterval);

            await stream.StartAsync(dispatcher.DispatchAsync, stoppingToken);
            await heartbeat.StartAsync(stoppingToken);

            _runtimes.Add(new WorkerRuntime(workerId, stream, heartbeat));
            _logger?.LogInformation("Worker {WorkerId} started on topic '{Topic}'",
                workerId, reg.Topic);
        }

        try
        {
            await Task.Delay(Timeout.Infinite, stoppingToken);
        }
        catch (OperationCanceledException) { /* expected on shutdown */ }
    }

    public override async Task StopAsync(CancellationToken cancellationToken)
    {
        _logger?.LogInformation("Stopping {Count} worker(s)", _runtimes.Count);
        foreach (var rt in _runtimes)
        {
            try
            {
                await rt.Heartbeat.DisposeAsync();
                await rt.Stream.DisposeAsync();
            }
            catch (Exception ex)
            {
                _logger?.LogWarning(ex, "Error stopping worker {WorkerId}", rt.WorkerId);
            }
        }
        _runtimes.Clear();
        await base.StopAsync(cancellationToken);
    }

    private static string DeriveWsUrl(string baseUrl, string apiVersion)
    {
        var wsScheme = baseUrl.StartsWith("https://", StringComparison.OrdinalIgnoreCase)
            ? "wss://" : "ws://";
        var stripped = baseUrl.Replace("https://", "").Replace("http://", "").TrimEnd('/');
        return $"{wsScheme}{stripped}/api/{apiVersion}/sdk/workers/ws";
    }

    private static string GenerateWorkerId(string? serviceName, string topic)
    {
        var svc = string.IsNullOrWhiteSpace(serviceName) ? "sdk" : serviceName;
        var suffix = Guid.NewGuid().ToString("N")[..8];
        return $"{svc}-{topic}-{suffix}";
    }

    private sealed record WorkerRuntime(
        string WorkerId, WebSocketJobStream Stream, HeartbeatLoop Heartbeat);
}