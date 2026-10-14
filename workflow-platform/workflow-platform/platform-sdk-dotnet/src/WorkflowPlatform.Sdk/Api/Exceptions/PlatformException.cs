namespace WorkflowPlatform.Sdk.Api.Exceptions;

public class PlatformException : Exception
{
    public int HttpStatus { get; }
    public string ErrorCode { get; }
    public IReadOnlyList<object?> Details { get; }

    public PlatformException(
        int httpStatus,
        string errorCode,
        string message,
        IReadOnlyList<object?>? details = null)
        : base(message)
    {
        HttpStatus = httpStatus;
        ErrorCode = errorCode;
        Details = details ?? Array.Empty<object?>();
    }

    public PlatformException(string message, Exception inner)
        : base(message, inner)
    {
        HttpStatus = -1;
        ErrorCode = "TRANSPORT_ERROR";
        Details = Array.Empty<object?>();
    }

    public override string ToString()
        => $"{GetType().Name}[httpStatus={HttpStatus}, errorCode={ErrorCode}, message={Message}]";
}