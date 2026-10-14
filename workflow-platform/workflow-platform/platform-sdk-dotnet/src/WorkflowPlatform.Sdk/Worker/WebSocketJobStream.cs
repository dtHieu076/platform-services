using System.Buffers;
using System.Net.WebSockets;
using System.Text;
using Microsoft.Extensions.Logging;
using WorkflowPlatform.Sdk.Api;
using WorkflowPlatform.Sdk.Api.Exceptions;
using WorkflowPlatform.Sdk.Worker.Resilience;

namespace WorkflowPlatform.Sdk.Worker;

public sealed class WebSocketJobStream : IJobStream
{
    private readonly WorkerConfig _config;
    private readonly string _wsUrl;
    private readonly string _apiKey;
    private readonly string _environment;
    private readonly ReconnectStrategy _reconnect;
    private readonly CircuitBreaker _circuit;
    private readonly WsMessageSerializer _serializer = new();
    private readonly ILogger<WebSocketJobStream>? _logger;

    private ClientWebSocket? _socket;
    private Task? _runTask;
    private CancellationTokenSource? _cts;
    private Func<Job, CancellationToken, Task>? _onJob;
    private readonly SemaphoreSlim _sendLock = new(1, 1);
    private volatile bool _registered;

    public bool IsRunning => _runTask is { IsCompleted: false };

    public WebSocketJobStream(
        WorkerConfig config,
        string wsUrl,
        string apiKey,
        string environment,
        ReconnectStrategy reconnect,
        CircuitBreaker circuit,
        ILogger<WebSocketJobStream>? logger = null)
    {
        _config = config;
        _wsUrl = wsUrl;
        _apiKey = apiKey;
        _environment = environment;
        _reconnect = reconnect;
        _circuit = circuit;
        _logger = logger;
    }

    public Task StartAsync(Func<Job, CancellationToken, Task> onJobReceived, CancellationToken ct)
    {
        _onJob = onJobReceived;
        _cts = CancellationTokenSource.CreateLinkedTokenSource(ct);
        _runTask = Task.Run(() => RunLoopAsync(_cts.Token), _cts.Token);
        _logger?.LogInformation("ws_stream_started workerId={WorkerId} url={Url}",
            _config.WorkerId, _wsUrl);
        return Task.CompletedTask;
    }

    public async Task StopAsync(CancellationToken ct = default)
    {
        _cts?.Cancel();
        if (_socket is { State: WebSocketState.Open } && _registered)
        {
            try { await SendAsync(WsMessage.Deregister.Of("graceful"), ct); }
            catch { /* best-effort */ }
        }

        try
        {
            if (_socket is { State: WebSocketState.Open })
                await _socket.CloseAsync(WebSocketCloseStatus.NormalClosure, "shutdown", ct);
        }
        catch { /* ignore */ }

        if (_runTask is not null)
        {
            try { await _runTask.WaitAsync(TimeSpan.FromSeconds(10), ct); }
            catch { /* timeout or cancellation */ }
        }
    }

    public async ValueTask DisposeAsync()
    {
        await StopAsync();
        _socket?.Dispose();
        _sendLock.Dispose();
        _cts?.Dispose();
    }

    public void ReportCapacity(int slots) => FireAndForget(WsMessage.Capacity.Of(slots));
    public void ReportComplete(long jobKey, IReadOnlyDictionary<string, object?> vars)
        => FireAndForget(WsMessage.Complete.Of(jobKey, vars));
    public void ReportFail(long jobKey, string msg, string? details, long? backoff)
        => FireAndForget(WsMessage.Fail.Of(jobKey, msg, details, backoff));
    public void ReportBpmnError(long jobKey, string code, string msg,
        IReadOnlyDictionary<string, object?> vars)
        => FireAndForget(WsMessage.BpmnError.Of(jobKey, code, msg, vars));
    public void ReportHeartbeat(IReadOnlyList<long> keys)
        => FireAndForget(WsMessage.Heartbeat.Of(keys));

    // ==================== Internals ====================

    private void FireAndForget(object message)
    {
        if (!_registered || _socket is null) return;
        _ = Task.Run(async () =>
        {
            try { await SendAsync(message, CancellationToken.None); }
            catch (Exception ex)
            {
                _logger?.LogWarning(ex, "ws_send_failed workerId={WorkerId}", _config.WorkerId);
            }
        });
    }

    private async Task SendAsync(object message, CancellationToken ct)
    {
        var socket = _socket;
        if (socket is null || socket.State != WebSocketState.Open) return;

        await _sendLock.WaitAsync(ct);
        try
        {
            var json = _serializer.Serialize(message);
            var bytes = Encoding.UTF8.GetBytes(json);
            await socket.SendAsync(
                new ArraySegment<byte>(bytes),
                WebSocketMessageType.Text, true, ct);
        }
        finally
        {
            _sendLock.Release();
        }
    }

    private async Task RunLoopAsync(CancellationToken ct)
    {
        while (!ct.IsCancellationRequested)
        {
            try
            {
                _circuit.BeforeAttempt();
                await ConnectAndProcessAsync(ct);
                _reconnect.RecordSuccess();
                _circuit.RecordSuccess();
            }
            catch (OperationCanceledException) when (ct.IsCancellationRequested) { break; }
            catch (CircuitOpenException ex)
            {
                _logger?.LogWarning("ws_circuit_open workerId={WorkerId}: {Msg}",
                    _config.WorkerId, ex.Message);
                try { await Task.Delay(TimeSpan.FromSeconds(1), ct); } catch { break; }
                continue;
            }
            catch (PlatformException ex)
            {
                _reconnect.RecordFailure();
                _circuit.RecordFailure();
                _logger?.LogWarning("ws_connection_failed workerId={WorkerId} error={Msg}",
                    _config.WorkerId, ex.Message);
            }
            catch (Exception ex)
            {
                _reconnect.RecordFailure();
                _circuit.RecordFailure();
                _logger?.LogError(ex, "ws_loop_iteration_error workerId={WorkerId}",
                    _config.WorkerId);
            }
            finally
            {
                _registered = false;
                _socket?.Dispose();
                _socket = null;
            }

            if (ct.IsCancellationRequested) break;
            var backoff = _reconnect.NextBackoff();
            if (backoff > TimeSpan.Zero)
            {
                _logger?.LogInformation("ws_reconnect_scheduled workerId={WorkerId} backoffMs={Ms}",
                    _config.WorkerId, backoff.TotalMilliseconds);
                try { await Task.Delay(backoff, ct); } catch { break; }
            }
        }
        _logger?.LogInformation("ws_loop_exited workerId={WorkerId}", _config.WorkerId);
    }

    private async Task ConnectAndProcessAsync(CancellationToken ct)
    {
        var socket = new ClientWebSocket();
        socket.Options.SetRequestHeader("X-Api-Key", _apiKey);
        socket.Options.SetRequestHeader("X-Environment", _environment);

        await socket.ConnectAsync(new Uri(_wsUrl), ct);
        _socket = socket;

        await SendAsync(WsMessage.Register.Of(
            _config.WorkerId, _config.Topics, _config.MaxJobsActive,
            _config.JobTimeoutMs, _config.ToMetadata()), ct);

        _logger?.LogInformation("ws_register_sent workerId={WorkerId}", _config.WorkerId);

        await ReceiveLoopAsync(socket, ct);
    }

    private async Task ReceiveLoopAsync(ClientWebSocket socket, CancellationToken ct)
    {
        var buffer = ArrayPool<byte>.Shared.Rent(8192);
        try
        {
            while (socket.State == WebSocketState.Open && !ct.IsCancellationRequested)
            {
                using var ms = new MemoryStream();
                WebSocketReceiveResult result;
                do
                {
                    result = await socket.ReceiveAsync(new ArraySegment<byte>(buffer), ct);
                    if (result.MessageType == WebSocketMessageType.Close)
                    {
                        _logger?.LogInformation("ws_closed_by_server workerId={WorkerId}",
                            _config.WorkerId);
                        return;
                    }
                    ms.Write(buffer, 0, result.Count);
                } while (!result.EndOfMessage);

                var payload = Encoding.UTF8.GetString(ms.ToArray());
                try { HandleMessage(payload); }
                catch (Exception ex)
                {
                    _logger?.LogError(ex, "ws_message_handler_error workerId={WorkerId}",
                        _config.WorkerId);
                }
            }
        }
        finally
        {
            ArrayPool<byte>.Shared.Return(buffer);
        }
    }

    private void HandleMessage(string payload)
    {
        var incoming = _serializer.Deserialize(payload);
        switch (incoming)
        {
            case WsMessage.Registered r:
                _registered = true;
                _logger?.LogInformation(
                    "ws_registered workerId={WorkerId} sessionId={Session} granted={Granted}",
                    _config.WorkerId, r.SessionId, r.GrantedTopics);
                ReportCapacity(_config.MaxJobsActive);
                break;

            case WsMessage.IncomingJob j:
                var job = ToJob(j);
                _onJob?.Invoke(job, CancellationToken.None);
                break;

            case WsMessage.Ping:
                _ = SendAsync(WsMessage.Pong.Of(), CancellationToken.None);
                break;

            case WsMessage.Shutdown s:
                _logger?.LogWarning("ws_shutdown_received workerId={WorkerId} reason={Reason}",
                    _config.WorkerId, s.Reason);
                _cts?.Cancel();
                break;

            case WsMessage.ReRegisterRequired r:
                _logger?.LogWarning("ws_reregister_required workerId={WorkerId} reason={Reason}",
                    _config.WorkerId, r.Reason);
                _cts?.Cancel();
                break;
        }
    }

    private Job ToJob(WsMessage.IncomingJob j)
    {
        string? correlationId = null;
        if (j.Variables.TryGetValue("correlationId", out var cid) && cid is not null)
            correlationId = cid.ToString();

        return new Job(
            JobKey.Of(j.JobKey), j.TopicName,
            j.Variables, j.ProcessInstanceId, j.ProcessKey,
            null, j.ElementId, j.ElementName, j.ElementInstanceKey,
            j.Deadline, j.RetryCount, correlationId);
    }
}