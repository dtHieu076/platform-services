using WorkflowPlatform.Sdk.Dto.Process;

namespace WorkflowPlatform.Sdk.Client.Operations;

public interface IProcessInstanceOperations
{
    Task<ProcessInstanceResponse> StartAsync(
        StartProcessInstanceRequest request, CancellationToken ct = default);

    Task<ProcessInstanceDetailResponse> GetAsync(string instanceId, CancellationToken ct = default);

    Task<CancelInstanceResponse> CancelAsync(
        string instanceId, CancelInstanceRequest request, CancellationToken ct = default);

    Task<string> GetBpmnXmlAsync(string instanceId, CancellationToken ct = default);

    Task<ProcessInstanceHistoryResponse> GetHistoryAsync(
        string instanceId, CancellationToken ct = default);
}