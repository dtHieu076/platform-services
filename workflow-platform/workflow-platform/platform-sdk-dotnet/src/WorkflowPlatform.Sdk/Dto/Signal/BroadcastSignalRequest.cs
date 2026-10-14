namespace WorkflowPlatform.Sdk.Dto.Signal;

public sealed class BroadcastSignalRequest
{
    public string Name { get; set; } = string.Empty;
    public Dictionary<string, object?>? Variables { get; set; }
}