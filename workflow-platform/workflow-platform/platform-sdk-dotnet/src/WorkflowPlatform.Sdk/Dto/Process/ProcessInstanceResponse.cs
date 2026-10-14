namespace WorkflowPlatform.Sdk.Dto.Process;

public sealed class ProcessInstanceResponse
{
    public string? Id { get; set; }
    public long? ZeebeProcessInstanceKey { get; set; }
    public string? ProcessDefinitionId { get; set; }
    public string? ProcessKey { get; set; }
    public int? ProcessVersion { get; set; }
    public string? BusinessKey { get; set; }
    public string? Status { get; set; }
    public string? StartedByType { get; set; }
    public DateTimeOffset? StartTime { get; set; }
    public DateTimeOffset? EndTime { get; set; }
}