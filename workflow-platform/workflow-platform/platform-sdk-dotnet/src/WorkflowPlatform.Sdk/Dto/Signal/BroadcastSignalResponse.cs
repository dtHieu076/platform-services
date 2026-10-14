namespace WorkflowPlatform.Sdk.Dto.Signal;

public sealed class BroadcastSignalResponse
{
    public long? SignalKey { get; set; }
    public int? SubscriberCount { get; set; }
    public DateTimeOffset? BroadcastedAt { get; set; }
}