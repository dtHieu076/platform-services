namespace WorkflowPlatform.Sdk.Dto.Process;

public sealed class CancelInstanceRequest
{
    public string Reason { get; set; } = string.Empty;
    public bool? NotifyActiveWorkers { get; set; }
}