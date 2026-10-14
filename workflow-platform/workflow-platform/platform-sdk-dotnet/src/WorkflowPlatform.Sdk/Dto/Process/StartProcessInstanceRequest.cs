namespace WorkflowPlatform.Sdk.Dto.Process;

public sealed class StartProcessInstanceRequest
{
    public string ProcessKey { get; set; } = string.Empty;
    public Dictionary<string, object?>? Variables { get; set; }
    public string? BusinessKey { get; set; }
    public string? CallerReference { get; set; }
}