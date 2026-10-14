using Microsoft.CodeAnalysis;

namespace WorkflowPlatform.Sdk.Generators.Diagnostics;

internal static class DiagnosticDescriptors
{
    public static readonly DiagnosticDescriptor MustReturnTaskOfJobResult = new(
        id: "WFPSDK001",
        title: "[JobWorker] method must return Task<JobResult>",
        messageFormat: "Method '{0}' returns '{1}', but must return Task<JobResult>",
        category: "WorkflowPlatform.Sdk",
        defaultSeverity: DiagnosticSeverity.Error,
        isEnabledByDefault: true);

    public static readonly DiagnosticDescriptor InvalidParameter = new(
        id: "WFPSDK002",
        title: "[JobWorker] parameter must have [Variable], [Variables], Job, or CancellationToken",
        messageFormat: "Parameter '{0}' of method '{1}' has no recognized binding",
        category: "WorkflowPlatform.Sdk",
        defaultSeverity: DiagnosticSeverity.Error,
        isEnabledByDefault: true);

    public static readonly DiagnosticDescriptor DuplicateTopic = new(
        id: "WFPSDK003",
        title: "Duplicate [JobWorker] topic",
        messageFormat: "Topic '{0}' is registered by both '{1}' and '{2}'",
        category: "WorkflowPlatform.Sdk",
        defaultSeverity: DiagnosticSeverity.Error,
        isEnabledByDefault: true);
}