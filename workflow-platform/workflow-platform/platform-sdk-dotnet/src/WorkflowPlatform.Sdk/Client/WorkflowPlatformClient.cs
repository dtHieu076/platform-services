namespace WorkflowPlatform.Sdk.Client;

using WorkflowPlatform.Sdk.Client.Operations;

/// <summary>
/// Facade chính cho mọi REST API call tới Platform.
/// Được đăng ký trong DI bởi AddWorkflowPlatform().
/// </summary>
public sealed class WorkflowPlatformClient
{
    public WorkflowPlatformClient(HttpClient http)
    {
        ArgumentNullException.ThrowIfNull(http);
        Messages = new MessageOperations(http);
        Signals = new SignalOperations(http);
        ProcessInstances = new ProcessInstanceOperations(http);
        UserTasks = new UserTaskOperations(http);
    }

    public IMessageOperations Messages { get; }
    public ISignalOperations Signals { get; }
    public IProcessInstanceOperations ProcessInstances { get; }
    public IUserTaskOperations UserTasks { get; }
}