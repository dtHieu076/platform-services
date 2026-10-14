namespace WorkflowPlatform.Sdk;

[AttributeUsage(AttributeTargets.Parameter, AllowMultiple = false)]
public sealed class VariablesAttribute : Attribute
{
    public string Path { get; init; } = "";
    public bool Required { get; init; } = true;
}