namespace WorkflowPlatform.Sdk.Dto.Process;

public sealed class ProcessInstanceHistoryResponse
{
    public string? InstanceId { get; set; }
    public string? ProcessKey { get; set; }
    public string? BusinessKey { get; set; }
    public DateTimeOffset? StartTime { get; set; }
    public DateTimeOffset? EndTime { get; set; }
    public string? Status { get; set; }
    public List<ElementHistoryItem>? ElementHistory { get; set; }
    public List<VariableHistoryItem>? VariableHistory { get; set; }
    public List<IncidentHistoryItem>? IncidentHistory { get; set; }
    public List<AdminActionItem>? AdminActions { get; set; }
}

public sealed class ElementHistoryItem
{
    public long? ElementInstanceKey { get; set; }
    public string? ElementId { get; set; }
    public string? ElementName { get; set; }
    public string? ElementType { get; set; }
    public string? State { get; set; }
    public DateTimeOffset? EnteredAt { get; set; }
    public DateTimeOffset? ExitedAt { get; set; }
    public string? AssigneeServiceName { get; set; }
}

public sealed class VariableHistoryItem
{
    public string? VariableName { get; set; }
    public object? OldValue { get; set; }
    public object? NewValue { get; set; }
    public string? ChangeReason { get; set; }
    public string? ChangedBy { get; set; }
    public DateTimeOffset? ChangedAt { get; set; }
}

public sealed class IncidentHistoryItem
{
    public string? IncidentId { get; set; }
    public string? IncidentType { get; set; }
    public string? IncidentMessage { get; set; }
    public string? Status { get; set; }
    public int? RetryAttempts { get; set; }
    public DateTimeOffset? ResolvedAt { get; set; }
    public string? ResolutionNote { get; set; }
}

public sealed class AdminActionItem
{
    public string? Action { get; set; }
    public string? Description { get; set; }
    public string? PerformedBy { get; set; }
    public DateTimeOffset? PerformedAt { get; set; }
    public string? Reason { get; set; }
}