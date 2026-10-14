namespace WorkflowPlatform.Sdk.Dto.Message;

public sealed class PublishMessageRequest
{
    public string Name { get; set; } = string.Empty;
    public string? CorrelationKey { get; set; }
    public Dictionary<string, object?>? Variables { get; set; }
    public TimeSpan? TimeToLive { get; set; }
    public string? MessageId { get; set; }
}