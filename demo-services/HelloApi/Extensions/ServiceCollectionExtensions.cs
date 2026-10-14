using HelloApi.Repositories;
using HelloApi.Services;

namespace HelloApi.Extensions;

/// <summary>
/// Extension method để gom toàn bộ DI registration của feature.
/// Giữ Program.cs sạch — mỗi layer tự đăng ký service của mình.
/// </summary>
public static class ServiceCollectionExtensions
{
    public static IServiceCollection AddProductFeature(this IServiceCollection services)
    {
        // Repository: Singleton vì InMemory giữ state.
        // Khi đổi sang EF Core sẽ đổi thành Scoped.
        services.AddSingleton<IProductRepository, InMemoryProductRepository>();

        // Service: Scoped (1 instance / HTTP request)
        services.AddScoped<IProductService, ProductService>();

        return services;
    }
}