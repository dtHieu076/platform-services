using WorkflowPlatform.Sdk.Api;

namespace WorkflowPlatform.Sdk.Worker;

public interface IJobStream : IAsyncDisposable
{
    Task StartAsync(Func<Job, CancellationToken, Task> onJobReceived, CancellationToken ct);
    Task StopAsync(CancellationToken ct = default);
    bool IsRunning { get; }

    void ReportCapacity(int availableSlots);
    void ReportComplete(long jobKey, IReadOnlyDictionary<string, object?> variables);
    void ReportFail(long jobKey, string errorMessage, string? errorDetails, long? retryBackoffMs);
    void ReportBpmnError(long jobKey, string errorCode, string errorMessage,
        IReadOnlyDictionary<string, object?> variables);
    void ReportHeartbeat(IReadOnlyList<long> activeJobKeys);
}