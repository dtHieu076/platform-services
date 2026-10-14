namespace WorkflowPlatform.Sdk.Dto.Process;

public sealed class ProcessInstanceDetailResponse
{
    public string? Id { get; set; }
    public long? ZeebeProcessInstanceKey { get; set; }
    public string? ProcessKey { get; set; }
    public string? ProcessName { get; set; }
    public int? ProcessVersion { get; set; }
    public string? BusinessKey { get; set; }
    public string? Status { get; set; }
    public string? StartedByType { get; set; }
    public DateTimeOffset? StartTime { get; set; }
    public DateTimeOffset? EndTime { get; set; }
    public List<Dictionary<string, object?>>? ActiveElements { get; set; }
    public List<Dictionary<string, object?>>? Variables { get; set; }
    public List<Dictionary<string, object?>>? ActiveJobs { get; set; }
    public List<Dictionary<string, object?>>? OpenIncidents { get; set; }
}