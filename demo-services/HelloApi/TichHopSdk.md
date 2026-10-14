
Hướng dẫn HelloApi tích hợp (preview — không cần làm ngay)
Sau khi SDK build xong, tích hợp vào HelloApi như sau:

1. Reference SDK
   Trong HelloApi.csproj:

xml
<ItemGroup>  </ItemGroup>
(Đường dẫn tương đối tùy vị trí HelloApi.)

2. Cấu hình appsettings.json
   json
   {
   "WorkflowPlatform": {
   "Url": "http://localhost:8080",
   "ApiVersion": "v1",
   "ApiKey": "dev-api-key",
   "Environment": "dev",
   "DefaultTimeout": "00:00:15"
   },
   "Logging": { "LogLevel": { "Default": "Information" } }
   }
3. Đăng ký trong Program.cs
   csharp
   using WorkflowPlatform.Sdk.DependencyInjection;

var builder = WebApplication.CreateBuilder(args);
builder.Services.AddControllers();
builder.Services.AddOpenApi();
builder.Services.AddProductFeature();

// 1 dòng này wire toàn bộ SDK
builder.Services.AddWorkflowPlatform(builder.Configuration);

var app = builder.Build();
if (app.Environment.IsDevelopment()) app.MapOpenApi();
app.UseHttpsRedirection();
app.MapControllers();
app.Run();
4. Inject WorkflowPlatformClient vào service
csharp
using WorkflowPlatform.Sdk.Client;
using WorkflowPlatform.Sdk.Dto.Process;

public class OrderService
{
    private readonly WorkflowPlatformClient _workflow;

    public OrderService(WorkflowPlatformClient workflow) => _workflow = workflow;

    public async Task<ProcessInstanceResponse></processinstanceresponse> StartOrderAsync(
        string orderId, CancellationToken ct)
    {
        return await _workflow.ProcessInstances.StartAsync(
            new StartProcessInstanceRequest
            {
                ProcessKey = "order-flow",
                BusinessKey = orderId,
                Variables = new Dictionary<string, object?>
                {
                    ["orderId"] = orderId,
                    ["amount"] = 99.50m
                }
            }, ct);
    }
}
Chạy dotnet run → log SDK khởi tạo. Gọi POST /api/orders → SDK gọi Platform thật (hoặc mock).
