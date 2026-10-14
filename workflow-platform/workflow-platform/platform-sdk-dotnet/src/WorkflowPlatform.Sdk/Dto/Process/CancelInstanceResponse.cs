namespace WorkflowPlatform.Sdk.Dto.Process;

public sealed class CancelInstanceResponse
{
    public string? InstanceId { get; set; }
    public string? Status { get; set; }
    public DateTimeOffset? CancelledAt { get; set; }
    public List<long>? CancelledJobKeys { get; set; }
}