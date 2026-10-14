using System.Collections.Generic;

namespace WorkflowPlatform.Sdk.Generators.Model;

internal sealed class HandlerCandidate
{
    public string ClassName { get; set; } = "";
    public string Namespace { get; set; } = "";
    public string MethodName { get; set; } = "";
    public string Topic { get; set; } = "";
    public int MaxJobsActive { get; set; } = 10;
    public long JobTimeoutMs { get; set; } = 300_000;
    public string WorkerId { get; set; } = "";
    public string ReturnTypeIsTask { get; set; } = "Task<global::WorkflowPlatform.Sdk.Api.JobResult>";
    public List<ParameterBinding> Parameters { get; set; } = new();
    public string FullClassName => string.IsNullOrEmpty(Namespace)
        ? ClassName : $"{Namespace}.{ClassName}";
}

internal sealed class ParameterBinding
{
    public string Name { get; set; } = "";
    public string TypeFullName { get; set; } = "";
    public BindingKind Kind { get; set; }
    public string VariableName { get; set; } = "";
    public bool Required { get; set; } = true;
    public string DefaultValue { get; set; } = "";
    public string Path { get; set; } = "";
}

internal enum BindingKind
{
    Job,               // tham số kiểu Job
    Variable,          // [Variable("x")]
    Variables,         // [Variables(Path="...")]
    CancellationToken, // tham số CancellationToken
}