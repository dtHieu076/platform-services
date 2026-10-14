namespace WorkflowPlatform.Sdk.Dto.UserTask;

public sealed class UserTaskResponse
{
    public Guid? Id { get; set; }
    public long? ZeebeUserTaskKey { get; set; }
    public Guid? ProcessInstanceId { get; set; }
    public long? ElementInstanceKey { get; set; }
    public string? BpmnElementId { get; set; }
    public string? BpmnProcessId { get; set; }
    public string? State { get; set; }
    public string? Assignee { get; set; }
    public List<string>? CandidateGroups { get; set; }
    public List<string>? CandidateUsers { get; set; }
    public Dictionary<string, object?>? Variables { get; set; }
    public string? FormKey { get; set; }
    public int? Priority { get; set; }
    public DateTimeOffset? DueDate { get; set; }
    public DateTimeOffset? FollowUpDate { get; set; }
    public DateTimeOffset? ClaimedAt { get; set; }
    public DateTimeOffset? CompletedAt { get; set; }
    public DateTimeOffset? CreatedAt { get; set; }
}