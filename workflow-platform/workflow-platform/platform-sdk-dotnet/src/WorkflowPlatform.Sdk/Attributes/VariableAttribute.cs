namespace WorkflowPlatform.Sdk;

[AttributeUsage(AttributeTargets.Parameter, AllowMultiple = false)]
public sealed class VariableAttribute : Attribute
{
    public VariableAttribute(string name)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(name);
        Name = name;
    }

    public string Name { get; }
    public bool Required { get; init; } = true;
    public string DefaultValue { get; init; } = "";
}