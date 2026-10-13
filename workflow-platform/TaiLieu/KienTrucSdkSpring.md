
# Giải thích `platform-sdk-spring` — Từ tổng quan đến chi tiết

## Phần 1: Module này là gì và giải quyết bài toán gì?

### 1.1. Vai trò

`platform-sdk` là thư viện **thuần Java, zero-framework** — bạn phải tự tay:

- Tạo `WorkflowPlatformConfig`.
- Tạo `WorkflowPlatformClient`.
- Quét class để tìm `@JobWorker` methods.
- Tạo worker thủ công qua `client.newJobWorker()`.
- Quản lý vòng đời worker (start khi app khởi động, stop khi app tắt).

`platform-sdk-spring` là lớp **adapter cho Spring Boot** — nó biến tất cả những việc trên thành **zero-config**. Developer chỉ cần:

1. Thêm dependency `platform-sdk-spring`.
2. Khai báo `workflow-platform.url` + `api-key` trong `application.yml`.
3. Đánh dấu `@JobWorker` lên method.

Toàn bộ phần còn lại Spring Boot tự lo: bean `WorkflowPlatformClient` được tạo, các `@JobWorker` được quét, worker được start/stop theo vòng đời application context.

### 1.2. Bài toán cụ thể nó giải

| Vấn đề nếu dùng`platform-sdk` thuần                 | `platform-sdk-spring` giải quyết                  |
| ----------------------------------------------------------- | ----------------------------------------------------- |
| Developer phải tự đọc`@Value` từ `application.yml` | `@ConfigurationProperties` mapping tự động       |
| Developer phải tự viết`@Bean WorkflowPlatformClient`   | Auto-configuration cung cấp sẵn                     |
| Developer phải tự quét`@JobWorker` methods             | `BeanPostProcessor` quét tự động                |
| Developer phải tự gọi`worker.close()` khi shutdown     | `SmartLifecycle` orchestrate                        |
| Correlation ID không hiện trong log pattern               | Bridge`CorrelationContext` → SLF4J MDC             |
| `@Valid` trên `@Variables` không chạy                | `JakartaValidatorAdapter` tự wire                  |
| OpenTelemetry span không được propagate                 | `TracingHttpInterceptor` tự inject `traceparent` |

### 1.3. Nguyên tắc cốt lõi

**Module này KHÔNG chứa business logic**. Nó chỉ là **glue code** kết nối `platform-sdk` với Spring Boot ecosystem. Điều này có 2 hệ quả quan trọng:

1. **Không cần test logic phức tạp** — chỉ test wiring.
2. **Optional dependency pattern**: Nếu consumer không có `jakarta.validation` hoặc `opentelemetry` trên classpath, module vẫn load bình thường — các integration optional tự động bị skip qua `@ConditionalOnClass`.

---

## Phần 2: Kiến trúc tổng quan — phân lớp

Khác với `platform-sdk` có 6 tầng dọc, `platform-sdk-spring` có **5 nhánh ngang**, mỗi nhánh là một concern độc lập:

```
┌─────────────────────────────────────────────────────────────┐
│  autoconfigure/  — Entry point + config binding             │
│    WorkflowPlatformAutoConfiguration                        │
│    WorkflowPlatformProperties                                │
└──────────────────────┬──────────────────────────────────────┘
                       │ (wires everything below)
        ┌──────────────┼──────────────┬───────────────┐
        │              │              │               │
        ▼              ▼              ▼               ▼
┌──────────────┐ ┌──────────┐ ┌─────────────┐ ┌──────────┐
│  worker/     │ │ logging/ │ │ validation/ │ │ tracing/ │
│              │ │          │ │             │ │          │
│ @JobWorker   │ │ MDC      │ │ Jakarta     │ │ OpenTel  │
│ lifecycle    │ │ bridge   │ │ Validator   │ │ Trace    │
└──────────────┘ └──────────┘ └─────────────┘ └──────────┘
```

**Quy tắc phụ thuộc**:

- `autoconfigure/` là **entry point duy nhất** — biết tất cả nhánh còn lại.
- Các nhánh `worker/`, `logging/`, `validation/`, `tracing/` **không biết nhau**. Chúng chỉ biết `platform-sdk` (core SDK).
- Consumer chỉ tương tác qua `application.yml` — không cần gọi trực tiếp class nào (trừ khi muốn override bean).

---

## Phần 3: Chi tiết từng thư mục

### 3.1. `autoconfigure/` — Trái tim của module

Đây là nơi Spring Boot đọc để biết module cần khởi tạo bean gì khi consumer thêm dependency vào.

#### `WorkflowPlatformAutoConfiguration.java`

Được đánh dấu `@AutoConfiguration` — Spring Boot 2.7+ sẽ **tự động tìm và load** class này mà **không cần** consumer thêm gì vào config. Cơ chế: file `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` chứa tên class.

Class này có 2 vai trò:

**Vai trò 1 — Binding config**: Method `workflowPlatformConfig(WorkflowPlatformProperties props)` chuyển property từ YAML thành object immutable `WorkflowPlatformConfig` của SDK core. Đây là nơi duy nhất biết cấu trúc property của `application.yml`.

```java
@Bean
@ConditionalOnMissingBean
public WorkflowPlatformConfig workflowPlatformConfig(WorkflowPlatformProperties props) {
    // Bước 1: validate api-key bắt buộc
    // Bước 2: build RetryPolicy cho HTTP REST
    // Bước 3: map tất cả property → WorkflowPlatformConfig.builder()
}
```

Sau refactor WebSocket-only, mapping trông như sau (không còn `mode`, `longPollTimeout`):

```java
return WorkflowPlatformConfig.builder()
    .url(props.getUrl())
    .apiVersion(props.getApiVersion())
    .apiKey(props.getApiKey())
    .environment(props.getEnvironment())
    .defaultTimeout(props.getDefaultTimeout())
    .retryPolicy(retryPolicy)
    .wsHeartbeatInterval(ws.getHeartbeatInterval())        // NEW
    .wsReconnectInitialDelay(ws.getReconnectInitialDelay()) // NEW
    .wsReconnectMaxDelay(ws.getReconnectMaxDelay())         // NEW
    .wsPingTimeout(ws.getPingTimeout())                     // NEW
    .build();
```

**Vai trò 2 — Khai báo bean mặc định**: Cung cấp các bean mà developer thường dùng. Tất cả đều có `@ConditionalOnMissingBean` — nghĩa là developer có thể tự tạo bean custom để override.

Các bean được khai báo:

| Bean                           | Vai trò                                      | Consumer có thể override không? |
| ------------------------------ | --------------------------------------------- | ---------------------------------- |
| `WorkflowPlatformConfig`     | SDK core config                               | Có                                |
| `WorkflowPlatformClient`     | Entry point để gọi API                     | Có                                |
| `JobWorkerRegistry`          | In-memory registry các`@JobWorker` methods | Ít khi cần                       |
| `JobWorkerBeanPostProcessor` | Static bean quét`@JobWorker`               | Không (Spring yêu cầu static)   |
| `JobWorkerLifecycle`         | Start/stop workers theo lifecycle             | Có                                |
| `MdcCorrelationInterceptor`  | Bridge correlation ID → MDC                  | Có                                |

**Nested `@Configuration` cho optional dependency**:

```java
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(name = "jakarta.validation.Validator")
public static class JakartaValidationConfiguration {
    @Bean
    @ConditionalOnMissingBean
    public JakartaValidatorAdapter jakartaValidatorAdapter(Validator validator) { ... }

    @Bean
    @ConditionalOnMissingBean(POJOValidator.class)
    public POJOValidator pojoValidator(JakartaValidatorAdapter adapter) {
        return adapter::validate;
    }
}
```

Điểm quan trọng: `@ConditionalOnClass(name = "...")` dùng **string** thay vì `.class` reference. Lý do: nếu dùng `@ConditionalOnClass(Validator.class)` và consumer không có `jakarta.validation-api` trên classpath, **class loading của chính class `WorkflowPlatformAutoConfiguration` sẽ fail** với `NoClassDefFoundError`. Dùng string thì Spring dùng reflection-based detection, an toàn.

Cùng pattern cho OpenTelemetry:

```java
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(name = "io.opentelemetry.api.OpenTelemetry")
public static class OpenTelemetryTracingConfiguration {
    @Bean
    public OpenTelemetryIntegration openTelemetryIntegration(OpenTelemetry otel) { ... }

    @Bean(name = "tracingHttpInterceptor")
    public HttpInterceptor tracingHttpInterceptor(OpenTelemetryIntegration otel) { ... }
}
```

Bean `HttpInterceptor` này được `WorkflowPlatformClient` **tự động nhặt** vì client nhận `List<HttpInterceptor>` trong constructor (Spring inject tất cả bean cùng type).

#### `WorkflowPlatformProperties.java`

POJO bind với prefix `workflow-platform`. Được đánh dấu `@EnableConfigurationProperties` ở class auto-config.

Cấu trúc sau refactor WebSocket-only:

```java
@ConfigurationProperties(prefix = "workflow-platform")
public class WorkflowPlatformProperties {

    // Top-level
    private String url;
    private String apiVersion = "v1";
    private String apiKey;
    private String environment = "dev";
    private Duration defaultTimeout = Duration.ofSeconds(15);  // đổi từ 10s

    // Nested
    private final Worker worker = new Worker();
    private final Retry retry = new Retry();
    private final WebSocket websocket = new WebSocket();  // NEW

    // Không còn: longPollTimeout, mode
}
```

**Tại sao dùng nested class thay vì phẳng?** YAML có prefix rõ ràng hơn:

```yaml
workflow-platform:
  websocket:
    heartbeat-interval: 30s
    reconnect-initial-delay: 1s
```

Nếu phẳng thì tên sẽ dài: `workflow-platform.websocket-heartbeat-interval`. Nested cho phép prefix có grouping ngữ nghĩa.

---

### 3.2. `worker/` — Vòng đời `@JobWorker` trong Spring context

Nhánh này là phần phức tạp nhất của module. Nó xử lý việc Spring Boot context **tự động tìm, đăng ký, khởi động, và tắt** các worker method.

#### `JobWorkerRegistry.java`

Bộ nhớ tạm thời trong suốt quá trình bootstrap. Lưu list `JobWorkerMethodMetadata` (đã tìm thấy) và set topic đã dùng.

```java
public final class JobWorkerRegistry {
    private final List<JobWorkerMethodMetadata> methods = new ArrayList<>();
    private final Set<String> claimedTopics = new HashSet<>();

    public void register(JobWorkerMethodMetadata metadata) {
        String topic = metadata.getAnnotation().topic();
        if (!claimedTopics.add(topic)) {
            // Duplicate topic → fail-fast
            throw new IllegalStateException("Duplicate @JobWorker(topic=...)");
        }
        methods.add(metadata);
    }
}
```

**Tại sao cần check duplicate topic?** Vì Platform Core chỉ cho phép **một handler cho mỗi topic** trong cùng một worker instance. Nếu hai method cùng topic, sẽ có race condition (job nào vào handler nào?). Fail-fast ở đây tốt hơn là fail lúc runtime.

#### `JobWorkerMethodMetadata.java`

Value object bọc 3 thứ:

- `bean` — instance của class chứa method (do Spring quản lý).
- `method` — `Method` reflection.
- `annotation` — `@JobWorker` instance (chứa topic, maxJobsActive, v.v.).

Đây là "chứng từ" để `JobWorkerLifecycle` sau này build worker.

#### `JobWorkerBeanPostProcessor.java`

Spring hook — được gọi **sau khi mỗi bean được khởi tạo** nhưng trước khi vào sử dụng. Nhiệm vụ: quét tất cả method trong bean, tìm `@JobWorker`, đăng ký vào registry.

```java
@Override
public Object postProcessAfterInitialization(Object bean, String beanName) {
    Class<?> targetClass = AopUtils.getTargetClass(bean);  // xử lý proxy
    ReflectionUtils.doWithMethods(targetClass, method -> {
        JobWorker annotation = AnnotationUtils.findAnnotation(method, JobWorker.class);
        if (annotation == null) return;
        if (!Modifier.isPublic(method.getModifiers())) {
            throw new IllegalStateException("@JobWorker method must be public");
        }
        registry.register(new JobWorkerMethodMetadata(bean, method, annotation));
    });
    return bean;
}
```

Điểm tinh tế:

- **`AopUtils.getTargetClass(bean)`**: Nếu bean được bọc bởi proxy (VD: `@Transactional`), bạn không được nhìn vào class proxy (chỉ có method interface). Phải lấy class gốc.
- **`AnnotationUtils.findAnnotation(...)`** thay vì `method.getAnnotation(...)`: hỗ trợ meta-annotation (annotation tự tạo dựa trên `@JobWorker`).
- **Validation signature ngay tại đây**: nếu method không public, throw luôn lúc bootstrap. Không đợi đến lúc dispatch.
- **BeanPostProcessor phải là `static @Bean`**: Spring yêu cầu vì processor này cần được khởi tạo **sớm**, trước khi bean thường được tạo.

#### `JobWorkerLifecycle.java`

Đây là **orchestrator**. Nó implements `SmartLifecycle` — interface mà Spring gọi tự động khi context khởi động/tắt.

```java
public final class JobWorkerLifecycle implements SmartLifecycle {
    private static final int PHASE = Integer.MAX_VALUE - 100;  // chạy gần cuối
    private final List<JobWorker> runningWorkers = new ArrayList<>();
    private volatile boolean running = false;

    @Override
    public void start() {
        // Quét registry, build worker cho mỗi @JobWorker, mở worker
    }

    @Override
    public void stop() {
        // Đóng tất cả worker theo thứ tự ngược
    }
}
```

**Luồng start**:

1. Lấy `registry.getAll()` — danh sách `@JobWorker` methods đã phát hiện.
2. Với mỗi method, gọi `client.newJobWorker()`, cấu hình theo annotation + properties, gọi `open()` → trả về `JobWorker` đã chạy.
3. Thêm vào `runningWorkers`.

**Luồng stop**:

1. Duyệt `runningWorkers`, gọi `worker.close()` cho từng cái.
2. `GracefulShutdown` bên trong `JobWorker` sẽ chạy 4 phase (drain → force-fail → cleanup).
3. Nuốt exception để luôn close hết workers khác dù 1 worker lỗi.

**Tại sao PHASE = `Integer.MAX_VALUE - 100`?**

`SmartLifecycle` phase quyết định thứ tự start/stop. Số lớn = start muộn, stop sớm. Worker nên start **sau cùng** (đợi tất cả dependency sẵn sàng) và stop **sớm** (giải phóng tài nguyên trước khi các bean khác bị destroy). Nguyên tắc LIFO.

**`stop(Runnable callback)` vs `stop()`**:

SmartLifecycle có 2 overload:

- `stop()` — synchronous.
- `stop(Runnable callback)` — async, gọi `callback.run()` khi xong.

Ở đây code gọi `stopInternal()` rồi `callback.run()` trong finally — để Spring không block. Đây là cách viết đơn giản vì `stopInternal()` thực tế đã block (chờ graceful shutdown hoàn thành).

---

### 3.3. `logging/` — Bridge correlation ID vào MDC

#### `MdcCorrelationInterceptor.java`

**Vấn đề nó giải quyết**: SDK core (trong `api/CorrelationContext`) dùng `ThreadLocal` — zero-dependency. Nhưng Logback pattern (trong `logback-spring.xml`) render `%X{sdk.correlationId}` — đọc từ MDC. `ThreadLocal` và MDC **không tự đồng bộ với nhau**.

Class này là cây cầu:

```java
public static void enter() {
    String cid = CorrelationContext.current();
    if (cid != null) {
        MDC.put(CorrelationContext.MDC_KEY, cid);
    } else {
        MDC.remove(CorrelationContext.MDC_KEY);
    }
}

public static void exit() {
    MDC.remove(CorrelationContext.MDC_KEY);
}
```

**Cách sử dụng** — thực ra SDK core không gọi class này. Nó chỉ được đăng ký như một bean để:

1. Có thể override.
2. Có thể dùng static method từ code application nếu cần.

Trong tương lai, `JobDispatcher` (SDK core) có thể được sửa để gọi `MdcCorrelationInterceptor.enter()` — nhưng vấn đề là SDK core không phụ thuộc Spring/slf4j. Nên giải pháp thực tế là: **dùng bean post-processor để wrap handler** (chưa implement).

**Cách dùng thực tế ngay bây giờ**: Application code tự gọi:

```java
try (var scope = CorrelationContext.set(correlationId)) {
    MdcCorrelationInterceptor.enter();
    // log statements will include correlationId
} finally {
    MdcCorrelationInterceptor.exit();
}
```

Hoặc dùng log pattern với `%X{correlationId}` (không có prefix `sdk.`) nếu dùng MDC key khác.

---

### 3.4. `validation/` — Jakarta Bean Validation cho `@Variables`

#### `JakartaValidatorAdapter.java`

**Vấn đề nó giải quyết**: SDK core trong `worker/argument/VariablesResolver` cần validate POJO sau khi deserialize, nhưng `api/` phải zero-dependency. Giải pháp: định nghĩa SPI `POJOValidator` trong `api/`, có implementation thật trong `spring/`.

```java
public final class JakartaValidatorAdapter {
    private final Validator validator;

    public void validate(Object pojo, String handlerName, Long jobKey) {
        Set<ConstraintViolation<Object>> violations = validator.validate(pojo);
        if (violations.isEmpty()) return;

        List<String> messages = violations.stream()
            .map(JakartaValidatorAdapter::formatViolation)
            .toList();

        throw new VariableValidationException(
            pojo.getClass(), messages, handlerName, jobKey, "...");
    }

    private static String formatViolation(ConstraintViolation<?> v) {
        // Format: "field.path: error message (received: 'value')"
    }
}
```

**Điểm tinh tế**: Exception `VariableValidationException` được tạo với **List<String></string>** thay vì `List<ConstraintViolation>`. Lý do: `VariableValidationException` là class trong `api/`, phải zero-dependency. Nếu nó chứa `ConstraintViolation` thì `api/` sẽ phải depend `jakarta.validation-api`.

**Cách wire vào resolver**: `VariablesResolver` nhận optional `POJOValidator` trong constructor:

```java
public VariablesResolver(VariableConverter converter, POJOValidator validator) {
    this.converter = converter;
    this.validator = validator;  // có thể null
}

// Trong resolve():
if (validator != null && result != null && isValidRequested(parameter)) {
    validator.validate(result, null, jobKey);
}
```

`isValidRequested(parameter)` kiểm tra xem parameter có annotation `@Valid` (Jakarta hoặc javax) không. Cả 2 đều được hỗ trợ để tương thích với code cũ.

---

### 3.5. `tracing/` — OpenTelemetry propagation

#### `OpenTelemetryIntegration.java`

Wrapper quanh OpenTelemetry API. Có 2 vai trò:

**Vai trò 1 — Inject** span context vào HTTP header khi gọi outbound:

```java
public void inject(Map<String, String> headers) {
    openTelemetry.getPropagators()
        .getTextMapPropagator()
        .inject(Context.current(), headers, MAP_SETTER);
}
```

`MAP_SETTER` là adapter đơn giản cho OTel's `TextMapSetter` interface:

```java
private static final TextMapSetter<Map<String, String>> MAP_SETTER = (carrier, key, value) -> {
    if (carrier != null) carrier.put(key, value);
};
```

**Vai trò 2 — Extract** span context từ header khi nhận job (chưa hoàn thiện trong SDK hiện tại — chỉ có stub):

```java
public Context extract(Map<String, String> headers) {
    return openTelemetry.getPropagators()
        .getTextMapPropagator()
        .extract(Context.current(), headers, MAP_GETTER);
}
```

**Tracer name**: `"com.workflowplatform.sdk"` — dùng để phân biệt span của SDK với span của application trong OTel backend.

**Graceful degradation**: khi chạy với `OpenTelemetry.noop()`, mọi method inject/extract đều no-op, không throw. Điều này cho phép chạy SDK trong test environment không có tracer thật.

#### `TracingHttpInterceptor.java`

Implementation của `HttpInterceptor` SPI. Được Spring tự động inject vào `WorkflowPlatformClient` vì client nhận `List<HttpInterceptor>` trong constructor.

```java
public final class TracingHttpInterceptor implements HttpInterceptor {
    private final OpenTelemetryIntegration otel;

    @Override
    public void beforeSend(HttpRequest.Builder requestBuilder) {
        Map<String, String> headers = new HashMap<>(4);
        otel.inject(headers);
        if (headers.isEmpty()) return;
        headers.forEach(requestBuilder::header);
    }
}
```

**Cách nó hoạt động end-to-end**:

1. User gọi `client.message().publish(request)`.
2. `MessageOperationsImpl` gọi `http.post(...)`.
3. `HttpClient.post()` build request, thêm header chuẩn, rồi chạy interceptor chain.
4. `TracingHttpInterceptor.beforeSend(builder)` chạy — lấy current span từ OTel context, inject `traceparent` header.
5. Request gửi đi với `traceparent: 00-abc...-def...-01`.

Ở phía Core, `ServletFilter` của consumer (Spring Boot OTel starter) sẽ extract `traceparent` và tiếp tục trace.

**Tại sao không inject vào WS connection?** Vì WS handshake đi qua một con đường khác (không qua `HttpClient` của SDK). Tương lai có thể thêm interceptor cho handshake header nếu cần.

---

### 3.6. `META-INF/spring/` — Đăng ký auto-configuration

#### `org.springframework.boot.autoconfigure.AutoConfiguration.imports`

File nhỏ nhưng cực quan trọng. Nội dung chỉ 1 dòng:

```
com.workflowplatform.sdk.spring.autoconfigure.WorkflowPlatformAutoConfiguration
```

Spring Boot 2.7+ đọc file này để biết class nào cần load tự động. Trước 2.7 thì dùng `META-INF/spring.factories` (deprecated). Cách mới sạch hơn và cho phép IDE hiển thị auto-config chain rõ ràng.

**Cơ chế load**:

1. Consumer thêm `platform-sdk-spring` vào `pom.xml`.
2. Classloader scan classpath, tìm tất cả file `AutoConfiguration.imports`.
3. Spring Boot đọc từng dòng, load class.
4. Với mỗi class, evaluate `@ConditionalOnXxx` — nếu pass hết thì tạo bean.

---

## Phần 4: Luồng end-to-end (từ khi start app)

Hãy đi theo 1 Spring Boot service từ lúc start đến khi nhận job đầu tiên.

### 4.1. Startup sequence

```
① Spring Boot start, scan classpath
   │
   ▼
② Tìm META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports
   │ → đọc tên WorkflowPlatformAutoConfiguration
   │
   ▼
③ Load WorkflowPlatformAutoConfiguration class
   │ → Evaluate @ConditionalOnProperty(prefix="workflow-platform", name="url")
   │ → Nếu url không set: skip toàn bộ module
   │ → Nếu url có: tiếp tục
   │
   ▼
④ @EnableConfigurationProperties(WorkflowPlatformProperties.class)
   │ → Bind application.yml → object properties
   │
   ▼
⑤ Tạo bean theo thứ tự (Spring sort theo dependency graph)
   │
   │ ├─ workflowPlatformConfig(props)
   │ │   → validate api-key
   │ │   → build RetryPolicy
   │ │   → map props → WorkflowPlatformConfig immutable
   │ │
   │ ├─ workflowPlatformClient(config, interceptors)
   │ │   → Spring inject List<HttpInterceptor> = [mdcCorrelationInterceptor?, tracingHttpInterceptor?]
   │ │   → tạo WorkflowPlatformClient
   │ │
   │ ├─ jobWorkerRegistry()
   │ │   → tạo registry rỗng
   │ │
   │ ├─ jobWorkerBeanPostProcessor(registry)  [static]
   │ │   → đăng ký processor (chạy trước tất cả bean thường)
   │ │
   │ ├─ jobWorkerLifecycle(registry, client, props)
   │ │   → tạo lifecycle (chưa start)
   │ │
   │ └─ mdcCorrelationInterceptor()
   │     → tạo bean bridge
   │
   ▼
⑥ Nếu jakarta.validation.Validator có trên classpath:
   │ → JakartaValidationConfiguration active
   │ → tạo JakartaValidatorAdapter
   │ → tạo POJOValidator bean (adapter::validate)
   │
   ▼
⑦ Nếu io.opentelemetry.api.OpenTelemetry có trên classpath:
   │ → OpenTelemetryTracingConfiguration active
   │ → tạo OpenTelemetryIntegration
   │ → tạo HttpInterceptor bean tên "tracingHttpInterceptor"
   │ (bean này được inject vào WorkflowPlatformClient ở bước ⑤ —
   │  nhưng Spring giải quyết ordering tự động qua dependency graph)
   │
   ▼
⑧ Tất cả bean user-defined được tạo:
   │ → @Service, @Component, @RestController ...
   │
   │ Với mỗi bean, BeanPostProcessor được gọi:
   │ → JobWorkerBeanPostProcessor.postProcessAfterInitialization()
   │   → quét @JobWorker methods
   │   → register vào JobWorkerRegistry
   │   → duplicate topic → throw → fail startup
   │
   ▼
⑨ Spring bắt đầu gọi SmartLifecycle.start() theo phase
   │ → Phase thấp trước, phase cao sau
   │ → JobWorkerLifecycle có phase = Integer.MAX_VALUE - 100
   │   → chạy gần cuối
   │
   ▼
⑩ JobWorkerLifecycle.start() chạy
   │ → với mỗi metadata trong registry:
   │   ├─ client.newJobWorker()
   │   │   → JobWorkerBuilder
   │   ├─ .topic(annotation.topic())
   │   ├─ .handlerMethod(bean, method)
   │   ├─ .workerId(...) [nếu set]
   │   ├─ .serviceName(props.worker.serviceName) [nếu set]
   │   ├─ .open()
   │   │   → build WorkerConfig
   │   │   → tạo CircuitBreaker, ReconnectStrategy, ThreadPoolManager
   │   │   → tạo WebSocketJobStream
   │   │   → tạo JobDispatcher, HeartbeatLoop, GracefulShutdown
   │   │   → worker.start() → stream.start()
   │   │       → mở WebSocket tới Core
   │   │       → gửi register
   │   │       → bắt đầu nhận job
   │   └─ runningWorkers.add(worker)
   │
   ▼
⑪ Application ready — job bắt đầu chảy
```

### 4.2. Runtime flow — 1 job về

```
① Core push job qua WebSocket
   │
   ▼
② WebSocketJobStream.Listener.onText()
   │ → parse WsMessage.Incoming.Job
   │ → onJobReceived.accept(toJob(j))
   │
   ▼
③ JobDispatcher.dispatch(job)
   │ → activeJobKeys.add(jobKey)
   │ → pool.submit(() -> processOne(job))
   │
   ▼
④ ThreadPoolManager thread chạy processOne
   │
   ▼
⑤ JobDispatcher.processOne(job)
   │ → CorrelationContext.set(correlationId)  [ThreadLocal scope]
   │ → invokeHandler(job)
   │
   ▼
⑥ HandlerMethodInvoker.handle(job)
   │ → với mỗi parameter:
   │   ├─ VariableResolver.resolve()  [@Variable]
   │   │  → job.getVariables().get("orderId")
   │   │  → converter.convertValue(raw, BigDecimal.class)
   │   ├─ VariablesResolver.resolve()  [@Variables]
   │   │  → converter.convertValue(map, CustomerInfo.class)
   │   │  → nếu có @Valid + POJOValidator:
   │   │     → JakartaValidatorAdapter.validate(pojo, ...)
   │   │     → throw VariableValidationException nếu fail
   │   └─ JobObjectResolver.resolve()  [Job]
   │      → return job trực tiếp
   │ → method.invoke(bean, args)
   │
   ▼
⑦ User handler chạy
   │ → business logic
   │ → return JobResult.complete(vars)
   │
   ▼
⑧ JobDispatcher.reportResult(job, result)
   │ → CompleteResult
   │ → jobStream.reportComplete(jobKey, vars)
   │
   ▼
⑨ WebSocketJobStream.sendAsync(Complete.of(jobKey, vars))
   │ → serializer.serialize()
   │ → ws.sendText(json)
   │
   ▼
⑩ Core nhận message
   │ → WorkerWebSocketHandler.handleComplete()
   │ → jobs.complete(jobKey, vars)  [gọi Zeebe]
   │
   ▼
⑪ finally block trong processOne:
   │ → activeJobKeys.remove(jobKey)
   │ → pool.jobFinished()
   │ → jobStream.reportCapacity(pool.availableCapacity())
   │
   ▼
⑫ Core nhận capacity → FetchCoordinator.tryFetchFor(session)
   │ → gọi Zeebe ActivateJobs
   │ → push job mới nếu có
```

### 4.3. Shutdown sequence

```
① SIGTERM nhận bởi JVM
   │
   ▼
② Spring context bắt đầu shutdown
   │ → gọi SmartLifecycle.stop() theo phase giảm dần
   │
   ▼
③ JobWorkerLifecycle.stop()
   │ → với mỗi worker trong runningWorkers:
   │   → worker.close()
   │   → GracefulShutdown.execute()
   │     ├─ Phase 1: jobStream.stop()
   │     │   → gửi deregister message
   │     │   → đóng WebSocket cleanly (code 1000)
   │     ├─ Phase 2: pool.initiateShutdown()
   │     │   → chờ drainTimeout (25s) cho job đang chạy
   │     ├─ Phase 3: nếu còn job:
   │     │   → force-fail qua jobStream.reportFail(...)
   │     │   → pool.forceShutdown()
   │     └─ Phase 4: heartbeatLoop.stop()
   │
   ▼
④ Các bean khác được destroy (theo thứ tự ngược lại)
   │ → WorkflowPlatformClient
   │ → WorkflowPlatformConfig
   │
   ▼
⑤ JVM exit
```

---

## Phần 5: Những quyết định thiết kế đáng chú ý

### 5.1. Tại sao `@ConditionalOnClass(name = "...")` dùng string?

Vấn đề: nếu bạn viết:

```java
@ConditionalOnClass(Validator.class)  // ❌
```

thì khi Spring nạp class `WorkflowPlatformAutoConfiguration`, **JVM sẽ cố load class `Validator`** để làm argument cho annotation. Nếu consumer không có `jakarta.validation-api` trong classpath → `NoClassDefFoundError` → toàn bộ auto-config fail.

Giải pháp:

```java
@ConditionalOnClass(name = "jakarta.validation.Validator")  // ✅
```

Spring đọc string, dùng `Class.forName(name, false, classLoader)` — không throw nếu không tìm thấy. Class auto-config load bình thường.

### 5.2. Tại sao nested `@Configuration` cho optional integrations?

Vì đặt `@ConditionalOnClass` ở level class auto-config chính sẽ **disable toàn bộ module** nếu optional dependency thiếu. Nested class cho phép disable **chỉ nhánh đó**.

```java
@AutoConfiguration  // luôn active
public class WorkflowPlatformAutoConfiguration {

    // beans luôn có
    @Bean WorkflowPlatformConfig workflowPlatformConfig(...) { ... }

    // optional — chỉ active khi có jakarta.validation
    @Configuration
    @ConditionalOnClass(name = "jakarta.validation.Validator")
    static class JakartaValidationConfiguration { ... }
}
```

### 5.3. Tại sao `JobWorkerBeanPostProcessor` phải là `static @Bean`?

Spring yêu cầu `BeanPostProcessor` bean phải được đăng ký **sớm**, trước khi bất kỳ bean thường nào được tạo. Nếu method không static, Spring phải instantiate chính `WorkflowPlatformAutoConfiguration` trước → tạo circular dependency tiềm tàng.

```java
@Bean
@ConditionalOnMissingBean
public static JobWorkerBeanPostProcessor jobWorkerBeanPostProcessor(...) {
    //                       ^^^^^^
    return new JobWorkerBeanPostProcessor(registry);
}
```

`static` đảm bảo Spring có thể tạo bean này **không cần** instance của config class.

### 5.4. Tại sao `JobWorkerRegistry` không phải `@Component`?

Vì module này không dùng classpath scanning. Tất cả bean đều khai báo explicit trong `@Configuration` để:

1. Kiểm soát thứ tự khởi tạo.
2. Có thể `@ConditionalOnMissingBean` để override.
3. Không cần thêm `@ComponentScan` phức tạp.

### 5.5. Tại sao `JobWorkerLifecycle` implement `SmartLifecycle` thay vì `@PostConstruct` / `@PreDestroy`?

`@PostConstruct` và `@PreDestroy` chỉ chạy trên chính bean đó. `SmartLifecycle` cho phép:

1. **Control phase** — start sau, stop trước các bean khác.
2. **Async stop** — Spring có thể chờ callback.
3. **`isRunning()`** — Spring query được trạng thái.

Với worker cần **fail-safe shutdown** (drain, force-fail), phase control là bắt buộc.

### 5.6. Tại sao `WorkflowPlatformProperties` dùng nested class thay vì flat?

Ba lý do:

1. **YAML grouping** rõ ràng:

   ```yaml
   workflow-platform:
     websocket:
       heartbeat-interval: 30s
     retry:
       max-attempts: 3
   ```

   Thay vì flat dài dòng: `websocket-heartbeat-interval`, `retry-max-attempts`.
2. **Type safety**: `props.getWebsocket().getHeartbeatInterval()` trả `Duration` — không phải string phải parse.
3. **`final` field cho nested**: `private final WebSocket websocket = new WebSocket()` — Spring bind vào object đã có, không cần setter cho field cha.

### 5.7. Tại sao `MdcCorrelationInterceptor` là class không phải interface?

Vì nó chỉ là tiện ích bridge, không có behavior polymorphism. Developer hiếm khi cần override. Nếu cần custom, có thể tạo bean `MDC.put(...)` ở filter khác.

Bean được đăng ký `@ConditionalOnMissingBean` — nghĩa là nếu developer muốn override (VD: dùng key MDC khác), họ có thể tạo bean cùng type.

---

## Phần 6: Bảng tra nhanh — "Tôi cần sửa gì cho X?"

| Muốn thay đổi                 | Sửa file nào                                                                                                                                  |
| -------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------- |
| Thêm property mới vào YAML    | `WorkflowPlatformProperties.java` (field + getter/setter) + `WorkflowPlatformAutoConfiguration.workflowPlatformConfig()` (map vào builder) |
| Thêm bean auto-configured       | `WorkflowPlatformAutoConfiguration.java` (thêm `@Bean`)                                                                                    |
| Bật/tắt optional integration   | Sửa`@ConditionalOnClass` hoặc `@ConditionalOnProperty` trong nested `@Configuration`                                                    |
| Đổi MDC key                    | `MdcCorrelationInterceptor.java` — đổi sang key khác, hoặc override bean                                                                 |
| Đổi cách validate POJO        | `JakartaValidatorAdapter.java` — format violation khác                                                                                      |
| Thêm HTTP interceptor mới      | Tạo class implement`HttpInterceptor`, đăng ký `@Bean` — Spring tự inject vào client                                                  |
| Thay đổi thứ tự start worker | `JobWorkerLifecycle.PHASE` — giảm/tăng số                                                                                                 |
| Đổi cách quét`@JobWorker`  | `JobWorkerBeanPostProcessor.postProcessAfterInitialization`                                                                                   |
| Override registry behavior       | Tạo bean`JobWorkerRegistry` custom (đã có `@ConditionalOnMissingBean`)                                                                  |

---

## Phần 7: Sơ đồ dependency giữa các class

```
                    WorkflowPlatformProperties
                            │ (input)
                            ▼
        ┌─────────── WorkflowPlatformAutoConfiguration ───────────┐
        │                            │                             │
        │   (khai báo bean theo thứ tự dependency)                  │
        │                            │                             │
        │  ┌─────────────────────────┼───────────────────────┐     │
        │  │                         │                       │     │
        │  ▼                         ▼                       ▼     │
        │  WorkflowPlatformClient    JobWorkerRegistry       Mdc…  │
        │         │                       │                       │
        │         │                       │                       │
        │         │  (được wire bởi BeanPostProcessor)            │
        │         │                       ▲                       │
        │         │                       │                       │
        │         │           JobWorkerBeanPostProcessor          │
        │         │                       │                       │
        │         │                       │                       │
        │         ▼                       ▼                       │
        │  WorkflowPlatformClient    JobWorkerLifecycle           │
        │         │                       │                       │
        │         │                       │ (gọi client.newJobWorker)
        │         │                       │                       │
        │         │                       ▼                       │
        │         │                  JobWorker (SDK core)         │
        │         │                                              │
        │         └─ injects List<HttpInterceptor>                 │
        │              ├─ TracingHttpInterceptor (optional)       │
        │              └─ MdcCorrelationInterceptor (không phải HTTP)│
        │                                                          │
        │   JakartaValidationConfiguration (nested, optional)      │
        │              │                                           │
        │              ▼                                           │
        │        JakartaValidatorAdapter ──► POJOValidator         │
        │                                                          │
        │   OpenTelemetryTracingConfiguration (nested, optional)   │
        │              │                                           │
        │              ▼                                           │
        │        OpenTelemetryIntegration ──► TracingHttpInterceptor│
        └──────────────────────────────────────────────────────────┘
```

---

## Phần 8: So sánh với `platform-sdk` — 2 module khác nhau ở đâu

| Khía cạnh                   | `platform-sdk` (core)           | `platform-sdk-spring` (adapter)                 |
| ----------------------------- | --------------------------------- | ------------------------------------------------- |
| Ngôn ngữ                    | Java thuần                       | Java + Spring Boot                                |
| Dependency                    | Chỉ Jackson + SLF4J              | Spring Boot autoconfigure                         |
| Trách nhiệm                 | Chạy worker, gọi API            | Wiring + auto-config                              |
| Entry point                   | `WorkflowPlatformClient`        | `@AutoConfiguration` class                      |
| User tương tác qua         | Code Java                         | `application.yml` + annotation                  |
| Có chạy độc lập được? | Có — dùng trong CLI, batch job | Không — cần Spring Boot context                |
| Test strategy                 | Unit test thuần                  | Integration test với`ApplicationContextRunner` |
| Số file                      | ~80                               | ~10                                               |
| Độ phức tạp               | Cao (lifecycle, transport)        | Trung bình (chỉ wiring)                         |

**Quan hệ**: `platform-sdk-spring` **phụ thuộc** `platform-sdk`, ngược lại thì không. Nếu bạn không dùng Spring, chỉ cần `platform-sdk` là đủ.

---

## Phần 9: Tóm tắt một trang

**`platform-sdk-spring` = adapter cho Spring Boot**. 5 nhánh:

1. **`autoconfigure/`** — Entry point. Đọc YAML, khai báo bean, wire optional integrations.

   - `WorkflowPlatformAutoConfiguration` — load khi có `workflow-platform.url`.
   - `WorkflowPlatformProperties` — bind YAML với prefix `workflow-platform`.
2. **`worker/`** — Lifecycle `@JobWorker`.

   - `JobWorkerRegistry` — lưu methods đã phát hiện.
   - `JobWorkerBeanPostProcessor` — quét bean, tìm `@JobWorker`.
   - `JobWorkerLifecycle` — `SmartLifecycle` start/stop workers.
   - `JobWorkerMethodMetadata` — value object bọc method.
3. **`logging/`** — Bridge.

   - `MdcCorrelationInterceptor` — đồng bộ `CorrelationContext` (ThreadLocal) → SLF4J MDC.
4. **`validation/`** — Optional integration.

   - `JakartaValidatorAdapter` — chạy `@Valid` trên `@Variables` POJO, chuyển violation → `VariableValidationException`.
5. **`tracing/`** — Optional integration.

   - `OpenTelemetryIntegration` — inject/extract W3C `traceparent`.
   - `TracingHttpInterceptor` — tự động inject header vào mọi HTTP request.

**Cơ chế auto-load**: file `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` chỉ đúng 1 dòng — tên class auto-config. Spring Boot đọc file này, load class, tạo bean.

**Pattern quan trọng**:

- `@ConditionalOnMissingBean` — cho phép override.
- `@ConditionalOnClass(name = "...")` — dùng string để tránh `NoClassDefFoundError`.
- Nested `@Configuration` — cô lập optional dependency.
- `static @Bean` cho `BeanPostProcessor` — tránh circular init.
- `SmartLifecycle` — control phase start/stop.

**Luồng startup**:

```
Classpath scan → AutoConfiguration load → Properties bind →
Beans create → BeanPostProcessor quét @JobWorker →
SmartLifecycle.start() → Worker mở WS → Job chảy
```

**Luồng shutdown**:

```
SIGTERM → SmartLifecycle.stop() → GracefulShutdown 4 phase →
Bean destroy → JVM exit
```
