using WorkflowPlatform.Sdk.Dto.Message;

namespace WorkflowPlatform.Sdk.Client.Operations;

public interface IMessageOperations
{
    Task<PublishMessageResponse> PublishAsync(
        PublishMessageRequest request, CancellationToken ct = default);
}