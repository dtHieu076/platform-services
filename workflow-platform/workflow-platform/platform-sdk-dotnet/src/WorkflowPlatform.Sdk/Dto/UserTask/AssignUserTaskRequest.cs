namespace WorkflowPlatform.Sdk.Dto.UserTask;

public sealed class AssignUserTaskRequest
{
    public string? Assignee { get; set; }
    public string? Action { get; set; }
}