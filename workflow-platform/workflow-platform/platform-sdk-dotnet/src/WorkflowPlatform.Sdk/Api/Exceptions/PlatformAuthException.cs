namespace WorkflowPlatform.Sdk.Api.Exceptions;

public sealed class PlatformAuthException : PlatformException
{
    public PlatformAuthException(int httpStatus, string errorCode, string message)
        : base(httpStatus, errorCode, message) { }
}