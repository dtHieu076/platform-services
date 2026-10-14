using WorkflowPlatform.Sdk.Dto.UserTask;

namespace WorkflowPlatform.Sdk.Client.Operations;

public interface IUserTaskOperations
{
    Task<UserTaskResponse> GetByKeyAsync(long userTaskKey, CancellationToken ct = default);

    Task<IReadOnlyList<UserTaskResponse>> ListAsync(
        string? assignee = null,
        string? candidateGroup = null,
        string? bpmnProcessId = null,
        string? state = null,
        CancellationToken ct = default);

    Task<UserTaskResponse> ClaimAsync(
        long userTaskKey, AssignUserTaskRequest request, CancellationToken ct = default);

    Task<UserTaskResponse> UnclaimAsync(
        long userTaskKey, AssignUserTaskRequest request, CancellationToken ct = default);

    Task<UserTaskResponse> CompleteAsync(
        long userTaskKey, CompleteUserTaskRequest request, CancellationToken ct = default);
}