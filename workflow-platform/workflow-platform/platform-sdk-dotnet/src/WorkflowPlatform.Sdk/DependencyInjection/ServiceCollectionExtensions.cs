using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Options;
using WorkflowPlatform.Sdk.Client;
using WorkflowPlatform.Sdk.Transport;
using WorkflowPlatform.Sdk.Transport.Retry;
using WorkflowPlatform.Sdk.Worker;

namespace WorkflowPlatform.Sdk.DependencyInjection;

public static class ServiceCollectionExtensions
{
    public const string HttpClientName = "WorkflowPlatform";

    /// <summary>Đăng ký SDK từ IConfiguration section "WorkflowPlatform".</summary>
    public static IServiceCollection AddWorkflowPlatform(
        this IServiceCollection services,
        IConfiguration configuration)
    {
        ArgumentNullException.ThrowIfNull(configuration);

        services.AddOptions<WorkflowPlatformOptions>()
            .Bind(configuration.GetSection("WorkflowPlatform"))
            .Validate(o => !string.IsNullOrWhiteSpace(o.Url),
                "WorkflowPlatform.Url is required")
            .Validate(o => !string.IsNullOrWhiteSpace(o.ApiKey),
                "WorkflowPlatform.ApiKey is required")
            .ValidateOnStart();

        return services.AddWorkflowPlatformCore();
    }

    /// <summary>Đăng ký SDK với configure action (dùng cho test hoặc override thủ công).</summary>
    public static IServiceCollection AddWorkflowPlatform(
        this IServiceCollection services,
        Action<WorkflowPlatformOptions> configure)
    {
        ArgumentNullException.ThrowIfNull(configure);
        services.Configure(configure);
        return services.AddWorkflowPlatformCore();
    }

    private static IServiceCollection AddWorkflowPlatformCore(this IServiceCollection services)
    {
        services.AddTransient<CorrelationDelegatingHandler>();

        services.AddTransient<RetryDelegatingHandler>(sp =>
        {
            var opts = sp.GetRequiredService<IOptions<WorkflowPlatformOptions>>().Value;
            var policy = new RetryPolicy
            {
                MaxAttempts = opts.Retry.MaxAttempts,
                InitialBackoff = opts.Retry.InitialBackoff,
                Multiplier = opts.Retry.Multiplier,
                MaxBackoff = opts.Retry.MaxBackoff,
                Jitter = opts.Retry.Jitter,
            };
            return new RetryDelegatingHandler(policy);
        });

        services.AddHttpClient(HttpClientName, (sp, http) =>
        {
            var opts = sp.GetRequiredService<IOptions<WorkflowPlatformOptions>>().Value;
            var baseUrl = opts.Url.TrimEnd('/');
            http.BaseAddress = new Uri($"{baseUrl}/api/{opts.ApiVersion}/");
            http.Timeout = opts.DefaultTimeout;
            http.DefaultRequestHeaders.TryAddWithoutValidation("X-Api-Key", opts.ApiKey);
            http.DefaultRequestHeaders.TryAddWithoutValidation("X-Environment", opts.Environment);
            http.DefaultRequestHeaders.TryAddWithoutValidation("Accept", "application/json");
        })
        .AddHttpMessageHandler<CorrelationDelegatingHandler>()
        .AddHttpMessageHandler<RetryDelegatingHandler>();

        services.AddTransient<WorkflowPlatformClient>(sp =>
        {
            var factory = sp.GetRequiredService<IHttpClientFactory>();
            return new WorkflowPlatformClient(factory.CreateClient(HttpClientName));
        });

        // Worker host — luôn đăng ký. HostedService tự no-op nếu không có @JobWorker nào.
        services.AddHostedService<JobWorkerHostedService>();

        // Gọi generated registration nếu có.
        services.AddGeneratedJobWorkersIfPresent();

        return services;
    }

    /// <summary>
    /// Gọi Generated.JobWorkerRegistry.RegisterAll nếu assembly gọi method này
    /// có class đó (do source generator sinh ra). Nếu chưa dùng generator, method này no-op.
    /// </summary>
    private static IServiceCollection AddGeneratedJobWorkersIfPresent(this IServiceCollection services)
    {
        var caller = System.Reflection.Assembly.GetCallingAssembly();
        var generatedType = caller.GetType("WorkflowPlatform.Sdk.Generated.JobWorkerRegistry");

        if (generatedType is null) return services;

        var method = generatedType.GetMethod(
            "RegisterAll",
            System.Reflection.BindingFlags.Public | System.Reflection.BindingFlags.Static);

        method?.Invoke(null, new object[] { services });
        return services;
    }
}