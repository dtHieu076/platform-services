namespace WorkflowPlatform.Sdk.Api.Exceptions;

public sealed class VariableTypeException : Exception
{
    public string VariableName { get; }
    public object? ReceivedValue { get; }
    public Type ExpectedType { get; }
    public long? JobKey { get; }

    public VariableTypeException(
        string message,
        string variableName,
        object? receivedValue,
        Type expectedType,
        long? jobKey = null,
        Exception? inner = null)
        : base(message, inner)
    {
        VariableName = variableName;
        ReceivedValue = receivedValue;
        ExpectedType = expectedType;
        JobKey = jobKey;
    }
}