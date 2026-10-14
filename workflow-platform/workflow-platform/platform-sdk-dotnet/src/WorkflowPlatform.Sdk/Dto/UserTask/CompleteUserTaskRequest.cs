namespace WorkflowPlatform.Sdk.Dto.UserTask;

public sealed class CompleteUserTaskRequest
{
    public Dictionary<string, object?>? Variables { get; set; }
    public string? Action { get; set; }
}