using WorkflowPlatform.Sdk.Api;

namespace WorkflowPlatform.Sdk.Worker;

public delegate Task<JobResult> JobWorkerHandler(
    IServiceProvider services, Job job, CancellationToken ct);

public sealed record JobWorkerRegistration(
    string Topic,
    int MaxJobsActive,
    long JobTimeoutMs,
    string? WorkerId,
    JobWorkerHandler Handler);

public sealed class WorkerRegistry
{
    private readonly Dictionary<string, JobWorkerRegistration> _registrations = new();
    private readonly object _lock = new();

    public void Register(JobWorkerRegistration registration)
    {
        lock (_lock)
        {
            if (_registrations.ContainsKey(registration.Topic))
                throw new InvalidOperationException(
                    $"Duplicate @JobWorker topic '{registration.Topic}'");
            _registrations[registration.Topic] = registration;
        }
    }

    public IReadOnlyList<JobWorkerRegistration> All
    {
        get { lock (_lock) return _registrations.Values.ToList(); }
    }

    public int Count
    {
        get { lock (_lock) return _registrations.Count; }
    }

    public JobWorkerRegistration? FindByTopic(string topic)
    {
        lock (_lock) return _registrations.GetValueOrDefault(topic);
    }
}