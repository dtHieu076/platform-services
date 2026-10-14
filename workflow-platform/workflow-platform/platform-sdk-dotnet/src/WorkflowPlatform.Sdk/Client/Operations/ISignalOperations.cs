using WorkflowPlatform.Sdk.Dto.Signal;

namespace WorkflowPlatform.Sdk.Client.Operations;

public interface ISignalOperations
{
    Task<BroadcastSignalResponse> BroadcastAsync(
        BroadcastSignalRequest request, CancellationToken ct = default);
}