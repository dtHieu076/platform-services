namespace WorkflowPlatform.Sdk.Api.Exceptions;

/// <summary>
/// Lỗi nghiệp vụ BPMN do handler cố ý throw — không phải thất bại kỹ thuật.
/// Cố ý KHÔNG kế thừa PlatformException để catch (PlatformException) không nuốt mất.
/// </summary>
public sealed class BpmnErrorException : Exception
{
    public string ErrorCode { get; }
    public IReadOnlyDictionary<string, object?> Variables { get; }

    public BpmnErrorException(string errorCode, string message)
        : this(errorCode, message, null) { }

    public BpmnErrorException(
        string errorCode,
        string message,
        IReadOnlyDictionary<string, object?>? variables)
        : base(message)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(errorCode);
        ErrorCode = errorCode;
        Variables = variables ?? new Dictionary<string, object?>();
    }
}