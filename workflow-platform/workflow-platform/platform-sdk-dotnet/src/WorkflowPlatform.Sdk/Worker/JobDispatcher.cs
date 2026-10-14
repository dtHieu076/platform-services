using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Logging;
using WorkflowPlatform.Sdk.Api;
using WorkflowPlatform.Sdk.Api.Exceptions;
using WorkflowPlatform.Sdk.Transport;

namespace WorkflowPlatform.Sdk.Worker;

public sealed class JobDispatcher
{
    private readonly string _workerId;
    private readonly IJobStream _stream;
    private readonly IServiceProvider _services;
    private readonly ILogger<JobDispatcher>? _logger;

    private readonly Dictionary<string, JobWorkerHandler> _handlers = new();
    private readonly HashSet<long> _activeJobs = new();
    private readonly object _lock = new();

    public JobDispatcher(
        string workerId,
        IJobStream stream,
        IServiceProvider services,
        IEnumerable<JobWorkerRegistration> registrations,
        ILogger<JobDispatcher>? logger = null)
    {
        _workerId = workerId;
        _stream = stream;
        _services = services;
        _logger = logger;

        foreach (var reg in registrations)
            _handlers[reg.Topic] = reg.Handler;
    }

    public async Task DispatchAsync(Job job, CancellationToken ct)
{
    var jobKey = job.Key.Value;
    lock (_lock) _activeJobs.Add(jobKey);

    using var activity = Diagnostics.WorkflowPlatformActivitySource
        .StartJobHandling(job.TopicName, jobKey);

    var handler = _handlers.GetValueOrDefault(job.TopicName);
    if (handler is null)
    {
        Diagnostics.Metrics.JobsFailed.Add(1, new KeyValuePair<string, object?>("topic", job.TopicName));
        _stream.ReportFail(jobKey, $"No handler for topic '{job.TopicName}'", null, null);
        lock (_lock) _activeJobs.Remove(jobKey);
        return;
    }

    var sw = System.Diagnostics.Stopwatch.StartNew();
    JobResult result;
    try
    {
        using var scope = CorrelationContext.SetIfAbsent(job.CorrelationId ?? Guid.NewGuid().ToString());
        using var diScope = _services.CreateScope();
        result = await handler(diScope.ServiceProvider, job, ct);
    }
    catch (BpmnErrorException ex)
    {
        result = JobResult.BpmnError(ex.ErrorCode, ex.Message, ex.Variables);
    }
    catch (MissingVariableException ex) { result = JobResult.Fail(ex.Message); }
    catch (VariableTypeException ex) { result = JobResult.Fail(ex.Message); }
    catch (Exception ex)
    {
        _logger?.LogError(ex, "job_handler_failed workerId={WorkerId} jobKey={JobKey}",
            _workerId, jobKey);
        result = JobResult.Fail($"{ex.GetType().Name}: {ex.Message}");
    }
    finally
    {
        sw.Stop();
        Diagnostics.Metrics.HandlerDuration.Record(
            sw.Elapsed.TotalSeconds,
            new KeyValuePair<string, object?>("topic", job.TopicName));
    }

    try
    {
        switch (result)
        {
            case CompleteResult c:
                Diagnostics.Metrics.JobsProcessed.Add(1,
                    new KeyValuePair<string, object?>("topic", job.TopicName));
                _stream.ReportComplete(jobKey, c.Variables);
                break;
            case BpmnErrorResult b:
                Diagnostics.Metrics.BpmnErrors.Add(1,
                    new KeyValuePair<string, object?>("error_code", b.Code));
                _stream.ReportBpmnError(jobKey, b.Code, b.Message, b.Variables);
                break;
            case FailResult f:
                Diagnostics.Metrics.JobsFailed.Add(1,
                    new KeyValuePair<string, object?>("topic", job.TopicName));
                _stream.ReportFail(jobKey, f.Message, f.Details,
                    f.RetryBackoff is null ? null : (long?)f.RetryBackoff.Value.TotalMilliseconds);
                break;
            default:
                _stream.ReportFail(jobKey, $"Unknown JobResult: {result.GetType().Name}", null, null);
                break;
        }
    }
    finally
    {
        lock (_lock) _activeJobs.Remove(jobKey);
        _stream.ReportCapacity(0);
    }
}
    public IReadOnlyList<long> ActiveJobKeys
    {
        get { lock (_lock) return _activeJobs.ToList(); }
    }
}