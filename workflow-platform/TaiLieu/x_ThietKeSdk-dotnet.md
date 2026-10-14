# WorkflowPlatform .NET SDK — Design Document

> Phiên bản: 0.1 (draft)
> Trạng thái: thiết kế ban đầu
> Đối tượng: dev .NET xây dựng và bảo trì SDK

---

## 1. Mục đích & phạm vi

Xây dựng SDK cho nền tảng Workflow Platform, chạy trên **.NET 8+**, tương đương
về mặt tính năng với SDK Java hiện có (`platform-sdk` + `platform-sdk-spring`)
nhưng **idiomatic .NET**:

- Async-first, dùng `Task` / `CancellationToken` xuyên suốt.
- Tích hợp tự nhiên với `Microsoft.Extensions.*` (DI, Options, Hosting, Logging).
- **Không dùng reflection ở runtime** — thay bằng **Roslyn Source Generator**
  sinh code đăng ký job worker lúc compile.
- Ship dưới dạng **một NuGet package duy nhất**, cài bằng một dòng
  `dotnet add package`.

Không nằm trong phạm vi:
- Port 1-1 các class Java (không cần `SmartLifecycle`, `BeanPostProcessor`…).
- Hỗ trợ .NET Framework / .NET Standard 2.0 cho phần runtime (chỉ generator buộc
  netstandard2.0 vì lý do Roslyn).

---

## 2. Quyết định đặt tên

Để tránh nhầm lẫn khi mở song song workspace Java và .NET trong VS Code:

| Loại | Java (hiện có) | .NET (đề xuất) |
|---|---|---|
| Folder workspace VS Code | `platform-sdk` | **`platform-sdk-dotnet`** |
| Solution file | — | `WorkflowPlatform.Sdk.DotNet.sln` |
| NuGet package id | `platform-sdk` / `platform-sdk-spring` | **`WorkflowPlatform.Sdk.DotNet`** |
| Root namespace (code dùng) | `com.workflowplatform.sdk` | **`WorkflowPlatform.Sdk`** |
| Generator package id | — | `WorkflowPlatform.Sdk.DotNet.Generators` (không public) |

**Ghi chú:**
- NuGet package id có hậu tố `.DotNet` để phân biệt rõ ràng khi search NuGet.
- Root namespace **bỏ** `.DotNet` để `using WorkflowPlatform.Sdk;` ngắn gọn —
  đây là pattern phổ biến (xem `Serilog.Sinks.File` vs `namespace Serilog`).
- Solution + folder đều có `.DotNet` / `-dotnet` để VS Code hiển thị rõ workspace.

---

## 3. Cấu trúc thư mục

```
platform-sdk-dotnet/
├── WorkflowPlatform.Sdk.DotNet.sln
├── Directory.Build.props              # version, nullable, langversion chung
├── README.md
├── DESIGN.md                          # file này
│
├── src/
│   ├── WorkflowPlatform.Sdk/          # runtime library (net8.0)
│   │   ├── WorkflowPlatform.Sdk.csproj
│   │   ├── Attributes/
│   │   │   ├── JobWorkerAttribute.cs
│   │   │   ├── VariableAttribute.cs
│   │   │   └── VariablesAttribute.cs
│   │   ├── Api/
│   │   │   ├── Job.cs
│   │   │   ├── JobKey.cs
│   │   │   ├── JobResult.cs
│   │   │   ├── CompleteResult.cs
│   │   │   ├── FailResult.cs
│   │   │   ├── BpmnErrorResult.cs
│   │   │   └── Exceptions/
│   │   │       ├── PlatformException.cs
│   │   │       ├── PlatformAuthException.cs
│   │   │       ├── BpmnErrorException.cs
│   │   │       ├── MissingVariableException.cs
│   │   │       ├── VariableTypeException.cs
│   │   │       └── CircuitOpenException.cs
│   │   ├── Client/
│   │   │   ├── WorkflowPlatformClient.cs
│   │   │   ├── MessageOperations.cs
│   │   │   ├── SignalOperations.cs
│   │   │   ├── ProcessInstanceOperations.cs
│   │   │   └── UserTaskOperations.cs
│   │   ├── Dto/
│   │   │   ├── Common/
│   │   │   ├── Message/
│   │   │   ├── Process/
│   │   │   ├── Signal/
│   │   │   └── UserTask/
│   │   ├── Transport/
│   │   │   ├── JsonDefaults.cs
│   │   │   ├── CorrelationContext.cs           # AsyncLocal<string>
│   │   │   ├── CorrelationDelegatingHandler.cs
│   │   │   ├── ResponseEnvelope.cs
│   │   │   └── Retry/
│   │   │       ├── RetryPolicy.cs
│   │   │       └── RetryDelegatingHandler.cs
│   │   ├── Worker/
│   │   │   ├── JobStream.cs                    # interface
│   │   │   ├── WebSocketJobStream.cs
│   │   │   ├── JobDispatcher.cs
│   │   │   ├── JobWorkerHostedService.cs
│   │   │   ├── HeartbeatLoop.cs
│   │   │   ├── WorkerConfig.cs
│   │   │   ├── WsMessage.cs
│   │   │   └── Resilience/
│   │   │       ├── BackoffPolicy.cs
│   │   │       ├── CircuitBreaker.cs
│   │   │       └── ReconnectStrategy.cs
│   │   ├── DependencyInjection/
│   │   │   ├── ServiceCollectionExtensions.cs  # AddWorkflowPlatform(...)
│   │   │   ├── WorkflowPlatformOptions.cs      # bind appsettings.json
│   │   │   └── JobWorkerRegistration.cs        # API cho code generator
│   │   └── Generated/                          # marker cho namespace generated
│   │       └── .gitkeep
│   │
│   └── WorkflowPlatform.Sdk.Generators/        # source generator (netstandard2.0)
│       ├── WorkflowPlatform.Sdk.Generators.csproj
│       ├── JobWorkerGenerator.cs               # IIncrementalGenerator
│       ├── Emit/
│       │   ├── RegistrationEmitter.cs
│       │   └── SourceTextBuilder.cs
│       ├── Model/
│       │   ├── HandlerCandidate.cs
│       │   └── ParameterBinding.cs
│       ├── Diagnostics/
│       │   └── DiagnosticDescriptors.cs
│       └── Properties/
│           └── AnalyzerReleases.Shipped.md
│
├── tests/
│   ├── WorkflowPlatform.Sdk.Tests/              # unit + integration
│   │   ├── WorkflowPlatform.Sdk.Tests.csproj
│   │   ├── Api/
│   │   ├── Transport/
│   │   └── Worker/
│   └── WorkflowPlatform.Sdk.Generators.Tests/   # snapshot tests cho generator
│       ├── WorkflowPlatform.Sdk.Generators.Tests.csproj
│       └── Snapshots/
│
├── samples/
│   └── WorkflowPlatform.Sdk.Sample/             # app console mẫu để smoke test
│       ├── WorkflowPlatform.Sdk.Sample.csproj
│       ├── Program.cs
│       ├── Handlers/
│       │   └── PaymentHandler.cs
│       └── appsettings.json
│
└── .vscode/
    ├── launch.json
    ├── settings.json
    └── tasks.json
```

### 3.1. Lý do chỉ có 2 project "thật"

- **`WorkflowPlatform.Sdk`** — runtime, mọi thứ dev dùng.
- **`WorkflowPlatform.Sdk.Generators`** — bắt buộc tách vì Roslyn ép
  generator phải target `netstandard2.0` và **không được ProjectReference**
  runtime project.

Không cần module "Spring" riêng như Java, vì DI/Options/Hosting/Logging đều là
BCL của .NET.

Hai project test + một sample chỉ phục vụ dev, **không** ship NuGet.

---

## 4. Cấu hình `.csproj` quan trọng

### 4.1. `WorkflowPlatform.Sdk.csproj` (runtime)

```xml
<Project Sdk="Microsoft.NET.Sdk">
  <PropertyGroup>
    <TargetFramework>net8.0</TargetFramework>
    <Nullable>enable</Nullable>
    <ImplicitUsings>enable</ImplicitUsings>
    <LangVersion>latest</LangVersion>
    <RootNamespace>WorkflowPlatform.Sdk</RootNamespace>

    <PackageId>WorkflowPlatform.Sdk.DotNet</PackageId>
    <Description>.NET SDK for Workflow Platform — async-first, source-generator based.</Description>
    <GeneratePackageOnBuild>false</GeneratePackageOnBuild>
  </PropertyGroup>

  <ItemGroup>
    <PackageReference Include="Microsoft.Extensions.DependencyInjection.Abstractions" Version="8.*" />
    <PackageReference Include="Microsoft.Extensions.Hosting.Abstractions" Version="8.*" />
    <PackageReference Include="Microsoft.Extensions.Options" Version="8.*" />
    <PackageReference Include="Microsoft.Extensions.Logging.Abstractions" Version="8.*" />
    <PackageReference Include="Microsoft.Extensions.Http" Version="8.*" />
    <!-- Không dùng Newtonsoft.Json — chỉ System.Text.Json của BCL -->
  </ItemGroup>

  <!-- Ship generator kèm runtime package -->
  <ItemGroup>
    <ProjectReference Include="..\WorkflowPlatform.Sdk.Generators\WorkflowPlatform.Sdk.Generators.csproj"
                      OutputItemType="Analyzer"
                      ReferenceOutputAssembly="false" />
  </ItemGroup>
</Project>
```

Chú ý dòng **`OutputItemType="Analyzer" ReferenceOutputAssembly="false"`** — đây
là cơ chế để gộp generator vào cùng NuGet package khi `dotnet pack`.

### 4.2. `WorkflowPlatform.Sdk.Generators.csproj`

```xml
<Project Sdk="Microsoft.NET.Sdk">
  <PropertyGroup>
    <TargetFramework>netstandard2.0</TargetFramework>   <!-- BẮT BUỘC -->
    <LangVersion>latest</LangVersion>
    <Nullable>enable</Nullable>
    <IsRoslynComponent>true</IsRoslynComponent>
    <IncludeBuildOutput>false</IncludeBuildOutput>
    <EnforceExtendedAnalyzerRules>true</EnforceExtendedAnalyzerRules>
  </PropertyGroup>

  <ItemGroup>
    <PackageReference Include="Microsoft.CodeAnalysis.CSharp" Version="4.8.0"
                      PrivateAssets="all" />
  </ItemGroup>
</Project>
```

---

## 5. Nguyên tắc thiết kế

1. **Async xuyên suốt.**
   Mọi API public nhận `CancellationToken`. Handler trả `Task<JobResult>`.
   Không block thread.

2. **Attribute + Source Generator, zero reflection.**
   User khai báo `[JobWorker]`, generator sinh code đăng ký tại compile time.
   Runtime chỉ gọi delegate — nhanh, AOT-friendly.

3. **DI là trung tâm.**
   Tất cả service resolve qua `IServiceProvider`. User không tự new.

4. **Options pattern.**
   Config bind từ `appsettings.json` section `"WorkflowPlatform"` qua
   `IOptions<WorkflowPlatformOptions>`.

5. **IHttpClientFactory cho HTTP.**
   Không new `HttpClient` thủ công — tránh socket exhaustion. Interceptor viết
   dưới dạng `DelegatingHandler`.

6. **IHostedService cho worker.**
   Không tự quản thread. `JobWorkerHostedService` start khi host start, stop khi
   host stop, dùng `CancellationToken` để graceful shutdown.

7. **Nullable reference types bật.**
   Dùng `required`, `init`, `record struct` để thay thế guard clause.

8. **Không phá vỡ public API.**
   Namespace của code generator là `WorkflowPlatform.Sdk.Generated` — được coi
   là internal, có thể đổi giữa các version minor.

---

## 6. Public API surface

### 6.1. Attributes

```csharp
namespace WorkflowPlatform.Sdk;

[AttributeUsage(AttributeTargets.Method)]
public sealed class JobWorkerAttribute : Attribute
{
    public JobWorkerAttribute(string topic) { Topic = topic; }
    public string Topic { get; }
    public int MaxJobsActive { get; init; } = 10;
    public long JobTimeoutMs { get; init; } = 300_000;
    public string WorkerId { get; init; } = "";
}

[AttributeUsage(AttributeTargets.Parameter)]
public sealed class VariableAttribute : Attribute
{
    public VariableAttribute(string name) { Name = name; }
    public string Name { get; }
    public bool Required { get; init; } = true;
    public string DefaultValue { get; init; } = "";
}

[AttributeUsage(AttributeTargets.Parameter)]
public sealed class VariablesAttribute : Attribute
{
    public string Path { get; init; } = "";
    public bool Required { get; init; } = true;
}
```

### 6.2. Job & kết quả

```csharp
public sealed class Job
{
    public JobKey Key { get; }
    public string TopicName { get; }
    public string? ProcessInstanceId { get; }
    public string? ElementId { get; }
    public DateTimeOffset? Deadline { get; }
    public int? RetryCount { get; }
    public IReadOnlyDictionary<string, object?> Variables { get; }
    public string? CorrelationId { get; }

    public T GetRequired<T>(string name);
    public T? Get<T>(string name, T? defaultValue = default);
    public bool TryGet<T>(string name, out T? value);
    public T GetAs<T>();   // deserialize cả map thành POJO
}

public abstract record JobResult
{
    public static CompleteResult Complete(object? variables = null);
    public static FailResult Fail(string message, string? details = null);
    public static BpmnErrorResult BpmnError(string code, string message,
                                            object? variables = null);
}

public sealed record CompleteResult(IReadOnlyDictionary<string, object?> Variables) : JobResult;
public sealed record FailResult(string Message, string? Details, TimeSpan? RetryBackoff) : JobResult;
public sealed record BpmnErrorResult(string Code, string Message,
                                     IReadOnlyDictionary<string, object?> Variables) : JobResult;
```

### 6.3. DI extension

```csharp
namespace WorkflowPlatform.Sdk.DependencyInjection;

public static class ServiceCollectionExtensions
{
    public static IServiceCollection AddWorkflowPlatform(
        this IServiceCollection services,
        IConfiguration configuration);

    // Cho phép override Options trực tiếp trong test
    public static IServiceCollection AddWorkflowPlatform(
        this IServiceCollection services,
        Action<WorkflowPlatformOptions> configure);
}
```

Bên trong `AddWorkflowPlatform`:
- Bind `WorkflowPlatformOptions`.
- Đăng ký named `HttpClient` `"WorkflowPlatform"` + các `DelegatingHandler`.
- Đăng ký `WorkflowPlatformClient` singleton.
- Đăng ký `JobWorkerHostedService` như `IHostedService`.
- Gọi `Generated.JobWorkerRegistry.RegisterAll(services)` (do generator sinh).

---

## 7. Minh hoạ phía người dùng

### 7.1. `appsettings.json`

```json
{
  "WorkflowPlatform": {
    "Url": "https://workflow.example.com",
    "ApiVersion": "v1",
    "ApiKey": "••••••••",
    "Environment": "production",
    "DefaultTimeout": "00:00:15",
    "Retry": {
      "MaxAttempts": 3,
      "InitialBackoff": "00:00:00.500",
      "Multiplier": 2.0,
      "MaxBackoff": "00:00:30"
    },
    "WebSocket": {
      "HeartbeatInterval": "00:00:30",
      "ReconnectInitialDelay": "00:00:01",
      "ReconnectMaxDelay": "00:00:30"
    },
    "Worker": {
      "ServiceName": "payment-service",
      "Zone": "ap-southeast-1"
    }
  }
}
```

### 7.2. `Program.cs`

```csharp
using WorkflowPlatform.Sdk.DependencyInjection;

var builder = Host.CreateApplicationBuilder(args);

builder.Services.AddWorkflowPlatform(builder.Configuration);

var host = builder.Build();
await host.RunAsync();
```

Chỉ 3 dòng — không cần đăng ký handler thủ công. Generator đã sinh code scan
assembly và đăng ký tất cả `[JobWorker]`.

### 7.3. Handler

```csharp
using WorkflowPlatform.Sdk;

public sealed class PaymentHandler
{
    private readonly IPaymentGateway _gateway;
    private readonly ILogger<PaymentHandler> _logger;

    public PaymentHandler(IPaymentGateway gateway, ILogger<PaymentHandler> logger)
    {
        _gateway = gateway;
        _logger = logger;
    }

    [JobWorker("payment-topic", MaxJobsActive = 20, JobTimeoutMs = 60_000)]
    public async Task<JobResult> HandlePaymentAsync(
        Job job,
        [Variable("orderId")] string orderId,
        [Variable("amount")] decimal amount,
        [Variable("currency", DefaultValue = "USD")] string currency,
        [Variables(Path = "customer")] CustomerInfo customer,
        CancellationToken ct)
    {
        _logger.LogInformation("Charging {Amount} {Currency} for order {OrderId}",
            amount, currency, orderId);

        try
        {
            var result = await _gateway.ChargeAsync(
                orderId, amount, currency, customer.Email, ct);

            return JobResult.Complete(new { paymentId = result.Id, paidAt = DateTimeOffset.UtcNow });
        }
        catch (InsufficientFundsException)
        {
            // Nghiệp vụ: route sang error boundary của BPMN
            throw new BpmnErrorException("INSUFFICIENT_FUNDS",
                $"Order {orderId} has insufficient funds");
        }
        catch (Exception ex) when (ex is HttpRequestException or TimeoutException)
        {
            // Lỗi kỹ thuật: có thể retry
            return JobResult.Fail("Gateway unavailable", ex.ToString(),
                                  TimeSpan.FromSeconds(5));
        }
    }
}

public sealed record CustomerInfo(string Email, string Name, string Tier);
```

### 7.4. Gọi REST API (message / signal / process / user task)

```csharp
public sealed class OrderService
{
    private readonly WorkflowPlatformClient _client;

    public OrderService(WorkflowPlatformClient client) => _client = client;

    public async Task<ProcessInstanceResponse> StartOrderAsync(
        string orderId, CancellationToken ct)
    {
        return await _client.ProcessInstances.StartAsync(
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

    public async Task PublishPaymentCompletedAsync(
        string correlationKey, CancellationToken ct)
    {
        await _client.Messages.PublishAsync(new PublishMessageRequest
        {
            Name = "payment-completed",
            CorrelationKey = correlationKey,
            TimeToLive = TimeSpan.FromMinutes(10)
        }, ct);
    }
}
```

### 7.5. Code do generator sinh (user không thấy)

```csharp
// <auto-generated/>
#nullable enable
namespace WorkflowPlatform.Sdk.Generated;

internal static class JobWorkerRegistry
{
    public static void RegisterAll(IServiceCollection services)
    {
        // Đăng ký handler type vào DI (transient)
        services.AddTransient<global::PaymentHandler>();

        // Đăng ký worker delegate — không reflection
        services.AddJobWorker("payment-topic",
            maxJobsActive: 20,
            jobTimeoutMs: 60_000,
            static async (sp, job, ct) =>
            {
                var handler = sp.GetRequiredService<global::PaymentHandler>();
                var orderId = job.GetRequired<string>("orderId");
                var amount  = job.GetRequired<decimal>("amount");
                var currency = job.Get<string>("currency") ?? "USD";
                var customer = job.Get<global::CustomerInfo>("customer")!;
                return await handler.HandlePaymentAsync(
                    job, orderId, amount, currency, customer, ct);
            });
    }
}
```

Nếu handler có signature sai (return không phải `JobResult`, parameter không
gắn attribute…), generator phát `Diagnostic` **ngay trong IDE** — build fail
trước khi chạy.

---

## 8. Đóng gói NuGet

`dotnet pack src/WorkflowPlatform.Sdk` sinh ra **một** file
`WorkflowPlatform.Sdk.DotNet.<version>.nupkg` chứa:

```
lib/net8.0/WorkflowPlatform.Sdk.dll                ← runtime
analyzers/dotnet/cs/WorkflowPlatform.Sdk.Generators.dll  ← generator
```

User chỉ cần:

```bash
dotnet add package WorkflowPlatform.Sdk.DotNet
```

MSBuild tự tách runtime và analyzer. Không cần setup gì thêm.

---

## 9. Chiến lược test

| Layer | Công cụ | Mục tiêu |
|---|---|---|
| Api / Job | xUnit | `GetRequired`, `GetAs`, exception |
| Transport | xUnit + `HttpMessageHandler` giả | Envelope, retry, correlation, envelope parse |
| Worker | xUnit + `TestServer` WS | Dispatcher route `JobResult`, heartbeat, graceful shutdown |
| Generator | `Microsoft.CodeAnalysis.CSharp.SourceGenerators.Testing` | Snapshot output, diagnostic khi signature sai |
| E2E | `samples/WorkflowPlatform.Sdk.Sample` | Chạy với Platform thật (manual) |

Generator test dùng snapshot: mỗi input → so sánh file `.g.cs` sinh ra với
snapshot trong `Snapshots/`. Nếu mismatch → fail. Khi refactor generator chủ
động, update snapshot có kiểm soát.

---

## 10. Roadmap triển khai

| Phase | Nội dung | Deliverable |
|---|---|---|
| P1 | Api layer: `Job`, `JobResult`, exceptions, attributes | Unit test pass |
| P2 | Transport layer: `JsonDefaults`, envelope, correlation, retry | Unit test pass |
| P3 | Client REST: message / signal / process / user task | Unit test pass |
| P4 | DI extension + Options + `IHostedService` skeleton | Sample chạy được, chưa worker |
| P5 | WebSocket stream + Dispatcher + Heartbeat (không generator) | E2E với worker viết tay |
| P6 | Source generator + diagnostic + snapshot test | `[JobWorker]` hoạt động |
| P7 | Đóng gói NuGet, CI publish | Package publish lên feed nội bộ |
| P8 | OpenTelemetry + Logging scope + polishing | Publish stable 1.0.0 |

---

## 11. Việc chưa quyết / TODO

- **AOT**: generator đã AOT-friendly nhưng `System.Text.Json` cần thêm
  `JsonSerializerContext` nếu muốn full AOT. Quyết định ở P8.
- **Multi-worker per process**: hiện tại `IHostedService` mở 1 connection /
  workerId. Nếu cần nhiều worker / process (mỗi topic 1 worker) → expose
  `AddJobWorker` thủ công như escape hatch.
- **Metrics**: chưa tích hợp `System.Diagnostics.Metrics`. Cân nhắc thêm
  `Meter` cho counter: jobs processed, failures, latency histogram.
- **Reconnect strategy**: dùng `BackoffPolicy` + `CircuitBreaker` (port từ
  Java). Có thể thay bằng `Polly` nếu team đã dùng Polly — nhưng làm vậy tăng
  dependency; quyết định ở P5.
