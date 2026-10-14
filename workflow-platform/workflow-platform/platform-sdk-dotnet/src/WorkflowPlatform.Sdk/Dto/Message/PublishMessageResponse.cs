namespace WorkflowPlatform.Sdk.Dto.Message;

public sealed class PublishMessageResponse
{
    public long? MessageKey { get; set; }
    public DateTimeOffset? PublishedAt { get; set; }
}