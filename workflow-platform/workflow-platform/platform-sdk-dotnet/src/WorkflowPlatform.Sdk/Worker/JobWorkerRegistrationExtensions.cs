using Microsoft.Extensions.DependencyInjection;

namespace WorkflowPlatform.Sdk.Worker;

public static class JobWorkerRegistrationExtensions
{
    /// <summary>
    /// Đăng ký một job worker. Generator gọi method này tự động khi tìm thấy [JobWorker].
    /// Có thể gọi thủ công như escape hatch khi không dùng generator.
    /// </summary>
    public static IServiceCollection AddJobWorker(
        this IServiceCollection services,
        string topic,
        int maxJobsActive,
        long jobTimeoutMs,
        JobWorkerHandler handler,
        string? workerId = null)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(topic);
        ArgumentNullException.ThrowIfNull(handler);

        // Tạo instance trực tiếp — không dùng factory để đảm bảo registration
        // được add vào IServiceCollection ngay lập tức.
        var registration = new JobWorkerRegistration(
            topic, maxJobsActive, jobTimeoutMs, workerId, handler);

        services.AddSingleton(registration);
        return services;
    }
}