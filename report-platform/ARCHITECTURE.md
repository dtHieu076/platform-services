# Report Platform — ARCHITECTURE.md

Nguồn đặc tả: `03-report-platform-database-spec.md` (16 bảng, multi-tenant shared-schema),
`04-report-platform-api-spec-admin.md` (API-A01..A15), `04-report-platform-api-spec-integration.md`
(API-C01..C04 cho Consumer, API-P01..P02 cho Provider).

---

## 1. Stack và phiên bản

| Thành phần          | Lựa chọn                                   | Lý do |
|----------------------|---------------------------------------------|-------|
| Ngôn ngữ             | Java 21                                     | LTS, dùng được record cho SDK model bất biến |
| Framework            | Spring Boot 3.4.1                           | `platform-core` only; `platform-sdk` không phụ thuộc Spring |
| Build                | Maven multi-module                          | Theo yêu cầu đề bài |
| Database             | PostgreSQL (UUID, JSONB, partial index)     | Đúng giả định của database spec §1 |
| Migration            | Flyway                                      | Đánh số version theo thứ tự bảng (V1..V16) |
| Cache / Rate-limit   | Redis                                       | Token-bucket cho quota (spec §5: không lưu counter runtime trong Postgres) |
| Messaging            | Apache Kafka (`spring-kafka`)               | Channel `ASYNC` (resolved=`KAFKA`) xử lý job nền |
| Report engine        | JasperReports                               | `.jrxml` → compile → fill → export theo API-A05/A06 |
| Object Storage       | S3-compatible (`software.amazon.awssdk:s3`) | Lưu template, kết quả report, presigned URL download |
| Auth (Admin)         | JWT (`io.jsonwebtoken`)                     | `Authorization: Bearer {adminJwt}` |
| Auth (Provider/Consumer) | API Key (hash + prefix)                 | `Authorization: ApiKey {key}` |
| API docs             | springdoc-openapi                           | Tự sinh OpenAPI từ controller |
| Test                 | JUnit 5, Testcontainers (Postgres, Kafka)   | Integration test thật, không mock DB |

---

## 2. Trách nhiệm từng module

### platform-core
Spring Boot application đầy đủ, là service backend duy nhất triển khai toàn bộ business logic mô tả trong database spec và 2 file API spec: quản lý Tenant/Provider/Consumer, Template & Report Definition (kèm versioning), vòng đời `report_job` (resolve data → render → deliver, với retry/backoff và Dead Letter Queue), audit log, và cấu hình hệ thống (`platform_config`). Đây là nơi duy nhất chạm DB, Kafka, Redis, Object Storage và JasperReports; expose 3 nhóm REST API tương ứng 3 loại caller (Admin qua JWT, Consumer/Provider qua API Key, và Provider's callback bị Platform gọi ngược lại).

### platform-sdk
Thư viện Java thuần (không phụ thuộc Spring) bọc lại **Consumer & Provider Integration API** (API-C01..C04, API-P01) thành lời gọi method an toàn kiểu (type-safe), dùng `java.net.http.HttpClient` nội bộ nên không kéo theo dependency HTTP client nặng. Đây là artifact các đội khác (Java service bất kỳ) sẽ `import` để tích hợp với Report Platform mà không cần tự ký request, tự parse lỗi, hay tự cài retry. **Admin API (A01..A15) không nằm trong SDK** vì đó là API quản trị nội bộ dùng JWT đăng nhập người dùng thật, không phải workload tích hợp máy-tới-máy — nếu cần, nên có SDK/console riêng.

### platform-sdk-spring
Lớp auto-configuration mỏng giúp bất kỳ Spring Boot application nào dùng `platform-sdk` chỉ bằng cách khai báo `platform.*` trong `application.yml`, không cần tự viết `@Bean PlatformClient`. Chỉ 3 file đúng theo yêu cầu: `PlatformProperties` (đọc config), `PlatformAutoConfiguration` (tạo bean, tôn trọng bean người dùng tự định nghĩa qua `@ConditionalOnMissingBean`), và file khai báo `AutoConfiguration.imports` theo cơ chế Spring Boot 3.x (thay cho `spring.factories` cũ).

---

## 3. Package structure (platform-core) — mô tả 1 dòng

| Package | Mô tả |
|---|---|
| `tenant` | CRUD Tenant + đổi trạng thái (API-A01/A02), chặn `DEACTIVATED` nếu còn resource đang hoạt động |
| `provider` | Đăng ký/regenerate key Provider (Admin) + endpoint nhận data push từ Provider (API-P01) |
| `consumer` | Đăng ký/regenerate key Consumer (Admin), theo đúng pattern Provider nhưng field quota khác |
| `template` | Upload `.jrxml` + test-render xem trước, không ghi `report_job`/`report_result` thật |
| `reportdefinition` | Report Definition + versioning (schema, channel default), publish version kèm validate version-bump |
| `sharepermission` | Cấp quyền chia sẻ report definition cross-tenant, được `job` feature gọi để check quyền |
| `incomingdata` | Cache tạm data Provider push, TTL ngắn, claim bởi job khi resolve data |
| `job` | **Domain trung tâm** — `report_job` + AUTO channel decision + render + retry/backoff + DLQ + webhook/Kafka delivery |
| `auditlog` | Ghi & truy vấn audit trail, được mọi feature khác gọi vào để ghi log hành động |
| `admin` | `admin_user` + login phát hành JWT cho toàn bộ Admin API |
| `platformconfig` | Cấu hình runtime global + override theo tenant (retry policy, TTL mặc định, bucket...) |
| `infrastructure.kafka` | Cấu hình producer/topic + event publish cho job bất đồng bộ |
| `infrastructure.redis` | Cache key-value generic + token-bucket quota |
| `infrastructure.storage` | Trừu tượng hoá Object Storage (upload, presign, cleanup temp) |
| `infrastructure.jasper` | Compile/fill/export JasperReports + cache compiled `.jasper` theo checksum |
| `infrastructure.security` | 2 cơ chế auth song song (AdminJwt / ApiKey), hash & sinh API key, role-check |
| `infrastructure.http` | HTTP client dùng để Platform **gọi ra ngoài** (pull callback Provider, webhook Consumer) |
| `common.exception` | `BusinessException` + handler toàn cục map sang format lỗi thống nhất |
| `common.response` | DTO khung chung: lỗi, phân trang |
| `common.base` | `BaseEntity` (id/createdAt/updatedAt) mọi entity kế thừa |

---

## 4. Vì sao thêm 4 package infra ngoài `kafka`/`redis`

Khung dự án mẫu chỉ liệt kê `infrastructure/{kafka,redis}` làm ví dụ tối thiểu. Khi áp vào đặc tả thật, có 4 mối quan tâm hạ tầng khác cũng cross-cutting (nhiều feature cùng cần, không thuộc về riêng 1 entity) nên được tách thay vì lặp lại trong từng feature:

- **`storage`**: cả `template` (upload `.jrxml`), `job`/`RenderService` (lưu kết quả + presigned URL), và `template`/`TemplateController` (preview tạm 15 phút) đều cần Object Storage — tách 1 lần, dùng chung interface `StorageService.upload/uploadTemp/presign/cleanupTempFiles`.
- **`jasper`**: cả `template` (test-render, API-A06) và `job` (render thật, API-C01 bước 7) đều compile/fill/export cùng 1 file `.jrxml` — gom lại tránh trùng logic compile-cache theo `jrxml_checksum`.
- **`security`**: Admin dùng JWT, Provider/Consumer dùng API Key hash+prefix — đây là 2 `SecurityFilterChain` áp dụng theo path prefix (`/api/v1/admin/**` vs `/api/v1/reports/**`, `/api/v1/provider/**`), cộng thêm `RoleCheck(minRole=...)` xuất hiện lặp lại ở hầu hết Admin API → tách thành `@RequireRole` + aspect dùng chung.
- **`http`**: Platform đóng vai **client** gọi ra ngoài 2 nơi (pull callback tới `provider_registration.callback_url`, webhook tới `deliveryPreference.webhookUrl`) — cấu hình timeout/connection-pool 1 chỗ, `job.client.PullCallbackClient` chỉ tiêu thụ bean này chứ không tự dựng `HttpClient`.

---

## 5. Infrastructure usage summary — feature gọi kafka/redis/storage/jasper thế nào (không đọc file infra)

Nguyên tắc: **feature chỉ inject interface/service đã cấu hình sẵn**, không tự tạo `KafkaTemplate`, `RedisTemplate`, S3 client, hay `JasperCompileManager` trực tiếp.

```java
// job/AsyncJobDispatcher.java — không biết Kafka topic name hay serializer config
@Service
@RequiredArgsConstructor
class AsyncJobDispatcher {
    private final KafkaProducerService kafkaProducerService;     // infra.kafka

    void submit(ReportJobEntity job) {
        kafkaProducerService.publish(new ReportJobCreatedEvent(job.getId(), job.getTenantId()));
    }
}

// provider/ProviderDataController.java — không biết thuật toán token-bucket hay Redis key format
@RestController
@RequiredArgsConstructor
class ProviderDataController {
    private final QuotaService quotaService;                     // infra.redis

    @PostMapping("/api/v1/provider/data")
    ResponseEntity<PushDataResponse> push(...) {
        quotaService.checkAndConsume(providerReg.getId(), "PUSH_PER_MIN", providerReg.getPullRateLimitPerMin());
        ...
    }
}

// template/TemplateService.java — không biết bucket name hay SDK của S3
@Service
@RequiredArgsConstructor
class TemplateService {
    private final StorageService storageService;                 // infra.storage
    private final JasperCompileService jasperCompileService;      // infra.jasper

    TemplateResponse upload(MultipartFile file, ...) {
        String key = storageService.upload(file, "templates/%s/%s.jrxml".formatted(tenantId, UUID.randomUUID()));
        ...
    }
}
```

Mỗi infra package expose **interface hẹp theo nhu cầu nghiệp vụ** (`CacheService.incr/expire`, `QuotaService.checkAndConsume`, `StorageService.upload/presign`, `JasperCompileService.compile`) thay vì lộ client SDK gốc (RedisTemplate, S3Client, JasperCompileManager) ra ngoài package `infrastructure.*` — nhờ vậy đổi Redis sang Memcached hay S3 sang MinIO chỉ sửa trong 1 package, feature không đổi dòng nào.

---

## 6. SDK public API surface (`platform-sdk`)

`PlatformClient` là entry point duy nhất, nhóm theo domain:

```java
PlatformClient client = new PlatformClient(
    PlatformConfig.builder()
        .url("https://api.report-platform.example.com")
        .apiKey("rk_live_...")
        .timeout(5000)
        .retryPolicy(RetryPolicy.defaultPolicy())
        .build());

client.report()...
client.provider()...
```

### `client.report()` → `ReportOperations` (ánh xạ API-C01..C04)

| Method | Endpoint | Mô tả |
|---|---|---|
| `GenerateReportResponse generate(GenerateReportRequest request)` | `POST /api/v1/reports/generate` | Trả về đồng bộ (`result` non-null) hoặc bất đồng bộ (`statusCheckUrl` non-null) tuỳ `channelResolved` |
| `JobStatusResponse getStatus(String reportRequestId)` | `GET /api/v1/reports/jobs/{id}` | Poll trạng thái job |
| `CancelJobResponse cancel(String reportRequestId)` | `POST /api/v1/reports/jobs/{id}/cancel` | Chỉ huỷ được khi job chưa vào `PROCESSING`/`RENDERING` |
| `DownloadUrlResponse refreshDownloadUrl(String reportRequestId)` | `GET /api/v1/reports/jobs/{id}/download-url` | Cấp lại presigned URL còn hạn |

### `client.provider()` → `ProviderOperations` (ánh xạ API-P01)

| Method | Endpoint | Mô tả |
|---|---|---|
| `PushDataResponse pushData(PushDataRequest request)` | `POST /api/v1/provider/data` | Push data trước, Platform tự match theo `correlationId` khi job tới |

> Pull Callback (API-P02) **không phải method của SDK** — đó là contract phía Provider tự implement (Platform là caller). Nếu Provider dùng Spring Boot, họ expose `callbackUrl` như 1 `@RestController` bình thường theo đúng request/response shape ở API-P02; SDK không cần (và không nên) che giấu việc này.

---

## 7. Key shared classes

| Class | Vai trò |
|---|---|
| `common.base.BaseEntity` | `id (UUID)`, `createdAt`, `updatedAt` — mọi `@Entity` kế thừa, set qua `@PrePersist/@PreUpdate` |
| `common.exception.BusinessException` | `errorCode`, `message`, `httpStatus` — service layer chỉ `throw new BusinessException(...)`, không tự `ResponseEntity.status(...)` |
| `common.exception.GlobalExceptionHandler` | `@RestControllerAdvice` map `BusinessException` → `common.response.ErrorResponse { errorCode, message, details }`, đúng format thống nhất của integration API spec |
| `common.response.ErrorResponse` | Khớp 1-1 với block lỗi `{ errorCode, message, details }` lặp lại ở mọi API trong 2 file spec |
| `common.response.PageResponse<T>` | `{ items, page, pageSize, totalItems }` — dùng cho A09 (jobs), A11 (dead-letters), A15 (audit-logs) |
| `common.response.ApiResponse<T>` | Wrapper `{ success, data, message }` theo khung mẫu gốc — **chỉ dùng cho health-check/nội bộ**, không bọc response của API đã có schema riêng trong spec (controller trả thẳng `XxxResponse` để khớp đúng JSON mẫu trong tài liệu) |
| `infrastructure.security.RequireRole` + `RoleCheckAspect` | Thay cho dòng lặp `RoleCheck(adminUser, minRole=...)` xuất hiện ở hầu hết pseudo-code Admin API; `@RequireRole(Role.SUPER_ADMIN)` trên method controller/service |
| `infrastructure.redis.QuotaService` | Token-bucket trên Redis, dùng chung cho `pull_rate_limit_per_min` (Provider), `request_rate_limit_per_min`/`max_concurrent_jobs`/`max_jobs_per_day` (Consumer) — cấu hình lấy từ entity, counter runtime nằm ở Redis đúng khuyến nghị spec §5 |
| `infrastructure.jasper.JasperCacheService` | Tra `compiled_cache_key` theo `jrxml_checksum`, tránh compile lại `.jrxml` không đổi mỗi lần render |
| `job.ChannelDecisionService` | Áp 5 tín hiệu ưu tiên quyết định `AUTO → HTTP|KAFKA`, ghi `auto_decision_reason` để audit |
| `job.client.PullCallbackClient` | Hiện thực hoá phía gọi của contract API-P02: build envelope, gọi `callbackUrl`, phân loại lỗi 4xx (fail ngay, không retry) vs timeout/5xx (đẩy `RetryService`) |

---

## 8. Lưu ý đa-tenant & bảo mật xuyên suốt

- Mọi Repository method ở các feature có cột `tenant_id` đều nhận `tenantId` làm tham số bắt buộc (lọc tại tầng repository, không lọc ở service) — đúng chiến lược shared-schema của database spec §1.
- `ApiKeyAuthFilter` resolve `AuthenticatedTenant` (gồm `tenantId`, loại Provider/Consumer, các giới hạn quota) ngay ở filter chain, controller/service không tự decode key.
- `report_job.params`, `incoming_data.payload` là `JSONB` — entity dùng `@JdbcTypeCode(SqlTypes.JSON)` (Hibernate 6), tránh tự serialize tay.
