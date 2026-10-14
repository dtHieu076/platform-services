namespace WorkflowPlatform.Sdk;

[AttributeUsage(AttributeTargets.Method, AllowMultiple = false, Inherited = false)]
public sealed class JobWorkerAttribute : Attribute
{
    public JobWorkerAttribute(string topic)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(topic);
        Topic = topic;
    }

    public string Topic { get; }
    public int MaxJobsActive { get; init; } = 10;
    public long JobTimeoutMs { get; init; } = 300_000;
    public string WorkerId { get; init; } = "";
}