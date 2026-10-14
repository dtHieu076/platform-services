using System.Collections.Immutable;
using System.Linq;
using Microsoft.CodeAnalysis;
using Microsoft.CodeAnalysis.CSharp.Syntax;
using WorkflowPlatform.Sdk.Generators.Diagnostics;
using WorkflowPlatform.Sdk.Generators.Emit;
using WorkflowPlatform.Sdk.Generators.Model;

namespace WorkflowPlatform.Sdk.Generators;

[Generator(LanguageNames.CSharp)]
public sealed class JobWorkerGenerator : IIncrementalGenerator
{
    private const string JobWorkerAttribute = "WorkflowPlatform.Sdk.JobWorkerAttribute";
    private const string VariableAttribute = "WorkflowPlatform.Sdk.VariableAttribute";
    private const string VariablesAttribute = "WorkflowPlatform.Sdk.VariablesAttribute";
    private const string JobType = "WorkflowPlatform.Sdk.Api.Job";

    public void Initialize(IncrementalGeneratorInitializationContext context)
    {
        var candidates = context.SyntaxProvider.ForAttributeWithMetadataName(
            JobWorkerAttribute,
            predicate: static (node, _) => node is MethodDeclarationSyntax,
            transform: static (ctx, ct) => ExtractCandidate(ctx, ct))
            .Where(static c => c is not null)
            .Collect();

        context.RegisterSourceOutput(candidates, static (spc, list) =>
        {
            var valid = list.Where(c => c is not null).Select(c => c!).ToList();
            if (valid.Count == 0) return;

            // Check duplicate topics
            var duplicates = valid.GroupBy(c => c.Topic).Where(g => g.Count() > 1);
            foreach (var group in duplicates)
            {
                var first = group.First();
                var second = group.Skip(1).First();
                spc.ReportDiagnostic(Diagnostic.Create(
                    DiagnosticDescriptors.DuplicateTopic,
                    Location.None,
                    group.Key, first.FullClassName, second.FullClassName));
            }

            var source = SourceTextBuilder.Build(valid);
            spc.AddSource("JobWorkerRegistry.g.cs", source);
        });
    }

    private static HandlerCandidate? ExtractCandidate(
        GeneratorAttributeSyntaxContext ctx, CancellationToken ct)
    {
        if (ctx.TargetSymbol is not IMethodSymbol method) return null;

        var attr = ctx.Attributes.FirstOrDefault();
        if (attr is null) return null;

        var candidate = new HandlerCandidate
        {
            ClassName = method.ContainingType.Name,
            Namespace = method.ContainingNamespace.ToDisplayString(),
            MethodName = method.Name,
            Topic = attr.ConstructorArguments.FirstOrDefault().Value?.ToString() ?? "",
        };

        foreach (var named in attr.NamedArguments)
        {
            switch (named.Key)
            {
                case "MaxJobsActive":
                    candidate.MaxJobsActive = (int)(named.Value.Value ?? 10);
                    break;
                case "JobTimeoutMs":
                    candidate.JobTimeoutMs = (long)(named.Value.Value ?? 300_000L);
                    break;
                case "WorkerId":
                    candidate.WorkerId = named.Value.Value?.ToString() ?? "";
                    break;
            }
        }

        // Validate return type
        var returnType = method.ReturnType;
        if (returnType is not INamedTypeSymbol named ||
            named.Name != "Task" ||
            named.TypeArguments.Length != 1 ||
            named.TypeArguments[0].ToDisplayString() != "WorkflowPlatform.Sdk.Api.JobResult")
        {
            // Không throw, chỉ skip — diagnostic có thể add sau
            return candidate;
        }

        // Extract parameters
        foreach (var p in method.Parameters)
        {
            var binding = new ParameterBinding
            {
                Name = p.Name,
                TypeFullName = p.Type.ToDisplayString(SymbolDisplayFormat.FullyQualifiedFormat)
                    .Replace("global::", ""),
            };

            if (p.Type.ToDisplayString() == JobType)
            {
                binding.Kind = BindingKind.Job;
            }
            else if (p.Type.ToDisplayString() == "System.Threading.CancellationToken")
            {
                binding.Kind = BindingKind.CancellationToken;
            }
            else
            {
                var varAttr = p.GetAttributes().FirstOrDefault(a =>
                    a.AttributeClass?.ToDisplayString() == VariableAttribute);
                var varsAttr = p.GetAttributes().FirstOrDefault(a =>
                    a.AttributeClass?.ToDisplayString() == VariablesAttribute);

                if (varAttr is not null)
                {
                    binding.Kind = BindingKind.Variable;
                    binding.VariableName = varAttr.ConstructorArguments.FirstOrDefault()
                        .Value?.ToString() ?? "";
                    foreach (var named in varAttr.NamedArguments)
                    {
                        if (named.Key == "Required") binding.Required = (bool)(named.Value.Value ?? true);
                        if (named.Key == "DefaultValue") binding.DefaultValue = named.Value.Value?.ToString() ?? "";
                    }
                }
                else if (varsAttr is not null)
                {
                    binding.Kind = BindingKind.Variables;
                    foreach (var named in varsAttr.NamedArguments)
                    {
                        if (named.Key == "Path") binding.Path = named.Value.Value?.ToString() ?? "";
                        if (named.Key == "Required") binding.Required = (bool)(named.Value.Value ?? true);
                    }
                }
                else
                {
                    // Skip unrecognized — diagnostic later
                    continue;
                }
            }

            candidate.Parameters.Add(binding);
        }

        return candidate;
    }
}