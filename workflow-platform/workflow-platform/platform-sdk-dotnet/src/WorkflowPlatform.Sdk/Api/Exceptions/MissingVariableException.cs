namespace WorkflowPlatform.Sdk.Api.Exceptions;

public sealed class MissingVariableException : Exception
{
    public string VariableName { get; }
    public IReadOnlyList<string> AvailableVariables { get; }
    public long? JobKey { get; }

    public MissingVariableException(
        string variableName,
        IReadOnlyList<string>? availableVariables = null,
        long? jobKey = null,
        string? message = null)
        : base(message ?? BuildMessage(variableName, availableVariables, jobKey))
    {
        VariableName = variableName;
        AvailableVariables = availableVariables ?? Array.Empty<string>();
        JobKey = jobKey;
    }

    private static string BuildMessage(string name, IReadOnlyList<string>? available, long? jobKey)
    {
        var keys = available is null || available.Count == 0
            ? "(none)"
            : string.Join(", ", available);
        return $"Required variable '{name}' is missing on job {jobKey}. Available: [{keys}]";
    }
}