# Report Platform — ARCHITECTURE.md

Nguồn đặc tả: `03-report-platform-database-spec.md` (16 bảng, multi-tenant shared-schema),
`04-report-platform-api-spec-admin.md` (API-A01..A15), `04-report-platform-api-spec-integration.md`
(API-C01..C04 cho Consumer, API-P01..P02 cho Provider).

---

## 1. Stack và phiên bản

| Thành phần | Lựa chọn | Lý do |
|---|---|---|
| Ngôn ngữ | Java 21 | LTS, dùng được record cho SDK model bất biến |
| Framework | Spring Boot 3.4.3 | `platform-core` only; `platform-sdk` không phụ thuộc Spring |
| Build | Maven multi-module | Theo yêu cầu đề bài |
| Database | PostgreSQL (UUID, JSONB, partial index) | Đúng giả định của database spec §1 |
| Migration | Flyway | Đánh số version theo thứ tự bảng (V1..V16) |
| Cache / Rate-limit | Redis | Token-bucket cho quota (spec §5: không lưu counter runtime trong Postgres) |
| Messaging | Apache Kafka (`spring-kafka`) | Channel `ASYNC` (resolved=`KAFKA`) xử lý job nền |
| Report engine | JasperReports 6.21.3 | `.jrxml` → compile → fill → export theo API-A05/A06 |
| Object Storage | S3-compatible (`software.amazon.awssdk:s3`) | Lưu template, kết quả report, presigned URL download |
| Auth (Admin) | JWT (`io.jsonwebtoken:jjwt-api:0.12.6`) | `Authorization: Bearer {adminJwt}` |
| Auth (Provider/Consumer) | API Key (hash + prefix) | `Authorization: ApiKey {key}` |
| API docs | springdoc-openapi 2.7.0 | Tự sinh OpenAPI từ controller |
| Test | JUnit 5, Testcontainers 1.20.4 | Integration test thật, không mock DB |

---

## 2. Trách nhiệm từng module

### platform-core

Spring Boot application đầy đủ, là service backend duy nhất triển khai toàn bộ business logic mô tả trong database spec và 2 file API spec: quản lý Tenant/Provider/Consumer, Template & Report Definition (kèm versioning), vòng đời `report_job` (resolve data → render → deliver, với retry/backoff và Dead Letter Queue), audit log, và cấu hình hệ thống (`platform_config`). Đây là nơi duy nhất chạm DB, Kafka, Redis, Object Storage và JasperReports; expose 3 nhóm REST API tương ứng 3 loại caller (Admin qua JWT, Consumer/Provider qua API Key, và Provider's callback bị Platform gọi ngược lại).

**Cấu trúc package đầy đủ:**
com.yourplatform.core/
├── PlatformCoreApplication.java
├── tenant/ # API-A01, A02
│ ├── TenantController.java
│ ├── TenantService.java
│ ├── TenantRepository.java
│ ├── TenantEntity.java
│ └── dto/
├── provider/ # API-A03, A04, P01
│ ├── ProviderAdminController.java
│ ├── ProviderDataController.java
│ ├── ProviderService.java
│ ├── ProviderRepository.java
│ ├── ProviderRegistrationEntity.java
│ └── dto/
├── consumer/ # API-A03, A04
│ ├── ConsumerAdminController.java
│ ├── ConsumerService.java
│ ├── ConsumerRepository.java
│ ├── ConsumerRegistrationEntity.java
│ └── dto/
├── template/ # API-A05, A06
│ ├── TemplateController.java
│ ├── TemplateService.java
│ ├── TemplateRepository.java
│ ├── ReportTemplateEntity.java
│ └── dto/
├── reportdefinition/ # API-A07, A08
│ ├── ReportDefinitionController.java
│ ├── ReportDefinitionService.java
│ ├── VersioningRuleService.java
│ ├── ReportDefinitionRepository.java
│ ├── ReportDefinitionVersionRepository.java
│ ├── ReportDefinitionEntity.java
│ ├── ReportDefinitionVersionEntity.java
│ └── dto/
├── sharepermission/ # API-A14
│ ├── SharePermissionController.java
│ ├── SharePermissionService.java
│ ├── SharePermissionRepository.java
│ ├── ReportSharePermissionEntity.java
│ └── dto/
├── incomingdata/ # API-P01 (storage side)
│ ├── IncomingDataService.java
│ ├── IncomingDataRepository.java
│ ├── IncomingDataCleanupScheduler.java
│ └── IncomingDataEntity.java
├── job/ # API-C01..C04, A09..A13 (feature lớn nhất)
│ ├── JobController.java # Consumer-facing: C01 generate, C02 status, C03 cancel, C04 download-url
│ ├── JobAdminController.java # Admin: A09 list, A10 force-cancel
│ ├── DeadLetterController.java # Admin: A11 list, A12 retry, A13 discard
│ ├── JobService.java # createJob, transitionStatus, cancelJob
│ ├── JobQueryService.java # filter/paginate cho dashboard A09
│ ├── ChannelDecisionService.java # AUTO -> HTTP|KAFKA, 5 tín hiệu ưu tiên
│ ├── DataResolutionService.java # resolve() : push-claim hoặc trigger pull
│ ├── RenderService.java # orchestrate Jasper compile/fill/export
│ ├── RetryService.java # scheduleRetry, backoff calc (UC-CORE-05)
│ ├── JobRetryScheduler.java # @Scheduled poll AWAITING_RETRY theo next_retry_at
│ ├── DeadLetterService.java # move-to-DLQ, retry-from-DLQ, discard
│ ├── WebhookDeliveryService.java # gọi deliveryPreference.webhookUrl khi job xong (async)
│ ├── AsyncJobDispatcher.java # submit()/resume() -> publish Kafka event
│ ├── JobAsyncConsumer.java # @KafkaListener xử lý job nền (channel=KAFKA)
│ ├── ResultCleanupScheduler.java # UC-D08: expire report_result theo ttl_expires_at
│ ├── client/
│ │ ├── PullCallbackClient.java # gọi POST {callbackUrl} (API-P02 contract)
│ │ └── dto/
│ ├── ReportJobEntity.java
│ ├── JobStatusHistoryEntity.java
│ ├── RetryAttemptEntity.java
│ ├── DeadLetterRecordEntity.java
│ ├── ReportResultEntity.java
│ ├── JobStatusHistoryRepository.java
│ ├── RetryAttemptRepository.java
│ ├── DeadLetterRepository.java
│ ├── ReportResultRepository.java
│ └── dto/
├── auditlog/ # API-A15
│ ├── AuditLogController.java
│ ├── AuditLogService.java
│ ├── AuditLogRepository.java
│ ├── AuditLogEntity.java
│ └── dto/
├── admin/ # Login (nền tảng cho Bearer adminJwt)
│ ├── AdminAuthController.java
│ ├── AdminUserService.java
│ ├── AdminUserRepository.java
│ ├── AdminUserEntity.java
│ └── dto/
├── platformconfig/ # Cấu hình global + per-tenant override
│ ├── PlatformConfigService.java
│ ├── PlatformConfigRepository.java
│ └── PlatformConfigEntity.java
├── infrastructure/
│ ├── kafka/
│ │ ├── KafkaConfig.java
│ │ ├── KafkaProducerService.java
│ │ └── events/
│ │ ├── ReportJobCreatedEvent.java
│ │ └── ReportJobCompletedEvent.java
│ ├── redis/
│ │ ├── RedisConfig.java
│ │ ├── CacheService.java
│ │ └── QuotaService.java
│ ├── storage/
│ │ ├── StorageConfig.java
│ │ └── StorageService.java
│ ├── jasper/
│ │ ├── JasperCompileService.java
│ │ ├── JasperFillService.java
│ │ ├── JasperExportService.java
│ │ └── JasperCacheService.java
│ ├── security/
│ │ ├── SecurityConfig.java
│ │ ├── JwtTokenProvider.java
│ │ ├── AdminJwtAuthFilter.java
│ │ ├── ApiKeyAuthFilter.java
│ │ ├── HashService.java
│ │ ├── ApiKeyGenerator.java
│ │ ├── AuthenticatedTenant.java
│ │ ├── AuthenticatedAdmin.java
│ │ ├── RequireRole.java
│ │ └── RoleCheckAspect.java
│ └── http/
│ └── HttpClientConfig.java
└── common/
├── exception/
│ ├── BusinessException.java
│ └── GlobalExceptionHandler.java
├── response/
│ ├── ApiResponse.java
│ ├── ErrorResponse.java
│ └── PageResponse.java
└── base/
└── BaseEntity.java

text

### platform-sdk

Thư viện Java thuần (không phụ thuộc Spring) bọc lại **Consumer & Provider Integration API** (API-C01..C04, API-P01) thành lời gọi method an toàn kiểu (type-safe), dùng `java.net.http.HttpClient` nội bộ nên không kéo theo dependency HTTP client nặng. Đây là artifact các đội khác (Java service bất kỳ) sẽ `import` để tích hợp với Report Platform mà không cần tự ký request, tự parse lỗi, hay tự cài retry. **Admin API (A01..A15) không nằm trong SDK** vì đó là API quản trị nội bộ dùng JWT đăng nhập người dùng thật, không phải workload tích hợp máy-tới-máy — nếu cần, nên có SDK/console riêng.

**Cấu trúc package:**
com.yourplatform.sdk/
├── PlatformClient.java # entry point: client.report(), client.provider()
├── config/
│ ├── PlatformConfig.java # url, apiKey, timeout, retryPolicy (builder)
│ └── RetryPolicy.java
├── domain/
│ ├── ReportOperations.java # generate/getStatus/cancel/refreshDownloadUrl
│ └── ProviderOperations.java # pushData
├── model/
│ ├── request/
│ │ ├── GenerateReportRequest.java
│ │ ├── DeliveryPreference.java
│ │ └── PushDataRequest.java
│ └── response/
│ ├── GenerateReportResponse.java
│ ├── JobStatusResponse.java
│ ├── CancelJobResponse.java
│ ├── DownloadUrlResponse.java
│ ├── PushDataResponse.java
│ └── ReportResult.java
├── exception/
│ ├── PlatformException.java # wraps {errorCode, message, details}
│ └── PlatformAuthException.java
└── internal/
├── HttpClient.java # wraps java.net.http.HttpClient
├── RequestBuilder.java
└── JsonMapper.java # jackson-databind wrapper

text

### platform-sdk-spring

Lớp auto-configuration mỏng giúp bất kỳ Spring Boot application nào dùng `platform-sdk` chỉ bằng cách khai báo `platform.*` trong `application.yml`, không cần tự viết `@Bean PlatformClient`. Chỉ 3 file đúng theo yêu cầu: `PlatformProperties` (đọc config), `PlatformAutoConfiguration` (tạo bean, tôn trọng bean người dùng tự định nghĩa qua `@ConditionalOnMissingBean`), và file khai báo `AutoConfiguration.imports` theo cơ chế Spring Boot 3.x (thay cho `spring.factories` cũ).
com.yourplatform.sdk.spring/
├── PlatformAutoConfiguration.java
└── PlatformProperties.java

src/main/resources/META-INF/spring/
└── org.springframework.boot.autoconfigure.AutoConfiguration.imports
→ com.yourplatform.sdk.spring.PlatformAutoConfiguration

text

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

## 5. Infrastructure usage summary — feature gọi kafka/redis/storage/jasper thế nào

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
Mỗi infra package expose interface hẹp theo nhu cầu nghiệp vụ (CacheService.incr/expire, QuotaService.checkAndConsume, StorageService.upload/presign, JasperCompileService.compile) thay vì lộ client SDK gốc (RedisTemplate, S3Client, JasperCompileManager) ra ngoài package infrastructure.* — nhờ vậy đổi Redis sang Memcached hay S3 sang MinIO chỉ sửa trong 1 package, feature không đổi dòng nào.

6. SDK public API surface (platform-sdk)
PlatformClient là entry point duy nhất, nhóm theo domain:

java
PlatformClient client = new PlatformClient(
    PlatformConfig.builder()
        .baseUrl("https://api.report-platform.example.com")
        .apiKey("rk_live_...")
        .connectTimeout(5000)
        .readTimeout(30000)
        .retryPolicy(RetryPolicy.defaultPolicy())
        .build());

// Consumer operations
client.report().generate(request);
client.report().getStatus(jobId);
client.report().cancel(jobId);
client.report().refreshDownloadUrl(jobId);

// Provider operations
client.provider().pushData(request);
client.report() → ReportOperations (ánh xạ API-C01..C04)
Method	Endpoint	Mô tả
GenerateReportResponse generate(GenerateReportRequest request)	POST /api/v1/reports/generate	Trả về đồng bộ (result non-null) hoặc bất đồng bộ (statusCheckUrl non-null) tuỳ channelResolved
JobStatusResponse getStatus(String reportRequestId)	GET /api/v1/reports/jobs/{id}	Poll trạng thái job
CancelJobResponse cancel(String reportRequestId)	POST /api/v1/reports/jobs/{id}/cancel	Chỉ huỷ được khi job chưa vào PROCESSING/RENDERING
DownloadUrlResponse refreshDownloadUrl(String reportRequestId)	GET /api/v1/reports/jobs/{id}/download-url	Cấp lại presigned URL còn hạn
client.provider() → ProviderOperations (ánh xạ API-P01)
Method	Endpoint	Mô tả
PushDataResponse pushData(PushDataRequest request)	POST /api/v1/provider/data	Push data trước, Platform tự match theo correlationId khi job tới
Pull Callback (API-P02) không phải method của SDK — đó là contract phía Provider tự implement (Platform là caller). Nếu Provider dùng Spring Boot, họ expose callbackUrl như 1 @RestController bình thường theo đúng request/response shape ở API-P02; SDK không cần (và không nên) che giấu việc này.

7. Key shared classes
Class	Vai trò
common.base.BaseEntity	id (UUID), createdAt, updatedAt — mọi @Entity kế thừa, set qua @CreationTimestamp/@UpdateTimestamp
common.exception.BusinessException	errorCode, message, httpStatus — service layer chỉ throw new BusinessException(...), không tự ResponseEntity.status(...)
common.exception.GlobalExceptionHandler	@RestControllerAdvice map BusinessException → common.response.ErrorResponse { errorCode, message, details }, đúng format thống nhất của integration API spec
common.response.ErrorResponse	Khớp 1-1 với block lỗi { errorCode, message, details } lặp lại ở mọi API trong 2 file spec
common.response.PageResponse<T>	{ items, page, pageSize, totalItems } — dùng cho A09 (jobs), A11 (dead-letters), A15 (audit-logs)
common.response.ApiResponse<T>	Wrapper { success, data } — chỉ dùng cho health-check/nội bộ, không bọc response của API đã có schema riêng trong spec (controller trả thẳng XxxResponse để khớp đúng JSON mẫu)
infrastructure.security.RequireRole + RoleCheckAspect	Thay cho dòng lặp RoleCheck(adminUser, minRole=...) xuất hiện ở hầu hết pseudo-code Admin API; @RequireRole(Role.SUPER_ADMIN) trên method controller/service
infrastructure.redis.QuotaService	Token-bucket trên Redis, dùng chung cho pull_rate_limit_per_min (Provider), request_rate_limit_per_min/max_concurrent_jobs/max_jobs_per_day (Consumer) — cấu hình lấy từ entity, counter runtime nằm ở Redis đúng khuyến nghị spec §5
infrastructure.jasper.JasperCacheService	Tra compiled_cache_key theo jrxml_checksum, tránh compile lại .jrxml không đổi mỗi lần render
job.ChannelDecisionService	Áp 5 tín hiệu ưu tiên quyết định AUTO → HTTP hoặc AUTO → KAFKA theo UC-CORE-02
job.client.PullCallbackClient	Hiện thực hoá phía gọi của contract API-P02: build envelope, gọi callbackUrl, phân loại lỗi 4xx (fail ngay, không retry) vs timeout/5xx (đẩy RetryService)
8. Lưu ý đa-tenant & bảo mật xuyên suốt
Multi-tenancy
Mọi Repository method ở các feature có cột tenant_id đều nhận tenantId làm tham số bắt buộc (lọc tại tầng repository, không lọc ở service) — đúng chiến lược shared-schema của database spec §1.

report_share_permission cho phép cross-tenant access: khi Consumer tenant khác gọi generate, service kiểm tra bảng này trước khi cho truy cập report_definition của tenant khác.

Authentication
Admin API (/api/v1/admin/**): AdminJwtAuthFilter resolve AuthenticatedAdmin từ JWT token. Role check qua @RequireRole aspect.

Consumer API (/api/v1/reports/**): ApiKeyAuthFilter resolve AuthenticatedTenant với type=CONSUMER, lấy từ consumer_registration.api_key_hash.

Provider API (/api/v1/provider/**): ApiKeyAuthFilter resolve AuthenticatedTenant với type=PROVIDER, lấy từ provider_registration.api_key_hash.

Authorization
ApiKeyAuthFilter resolve AuthenticatedTenant (gồm tenantId, loại Provider/Consumer, các giới hạn quota) ngay ở filter chain, controller/service không tự decode key.

report_job.params, incoming_data.payload là JSONB — entity dùng @JdbcTypeCode(SqlTypes.JSON) (Hibernate 6), tránh tự serialize tay.

Security best practices
API Key được hash bằng SHA-256 hoặc bcrypt, chỉ lưu hash trong DB.

API Key prefix (8 ký tự đầu) lưu riêng để hiển thị cho Admin nhận diện.

JWT token có thời gian hết hạn (expiration).

Rate limiting áp dụng cho cả Consumer và Provider qua Redis token-bucket.

9. Database migration strategy (Flyway)
Flyway scripts được đánh số theo thứ tự bảng trong database spec:

text
src/main/resources/db/migration/
├── V1__create_tenant.sql
├── V2__create_provider_registration.sql
├── V3__create_consumer_registration.sql
├── V4__create_report_template.sql
├── V5__create_report_definition.sql
├── V6__create_report_definition_version.sql
├── V7__create_report_share_permission.sql
├── V8__create_incoming_data.sql
├── V9__create_report_job.sql
├── V10__create_job_status_history.sql
├── V11__create_retry_attempt.sql
├── V12__create_dead_letter_record.sql
├── V13__create_report_result.sql
├── V14__create_audit_log.sql
├── V15__create_admin_user.sql
└── V16__create_platform_config.sql
Mỗi script tạo bảng tương ứng với đặc tả trong 03-report-platform-database-spec.md, bao gồm:

Các cột với kiểu dữ liệu chính xác

Primary key (UUID)

Foreign key constraints

Check constraints cho enum

Indexes theo recommendation

10. Job state machine & retry flow
State transitions
text
PENDING → RESOLVING_DATA → PROCESSING → RENDERING → SUCCESS
    ↓           ↓              ↓           ↓
    ├───────────┴──────────────┴───────────→ FAILED
    ↓                                       ↓
AWAITING_RETRY ←────────────────────────────┘
    ↓ (retry exhausted)
DEAD_LETTER → (admin retry) → AWAITING_RETRY
    ↓ (admin discard)
FAILED

CANCELLED ← từ PENDING, RESOLVING_DATA, AWAITING_RETRY (Consumer)
CANCELLED ← từ bất kỳ non-terminal (Admin force-cancel)
Retry & Dead Letter
Step	Mô tả
Max attempts	Cấu hình qua provider_registration.max_attempts (mặc định 3)
Backoff	initial_backoff_ms (default 2000) × backoff_multiplier^(attempt-1) (default 2.0)
Dead Letter	Sau khi max attempts thất bại, job chuyển sang DEAD_LETTER và ghi dead_letter_record
Admin retry	Admin có thể retry từ DLQ, reset counter và thực thi lại bước failed
Admin discard	Admin có thể discard từ DLQ, job chuyển sang FAILED
Retryable vs Non-retryable errors
Loại lỗi	Xử lý
Timeout, 5xx, Connection refused	Retry (lỗi tạm thời)
4xx (Business error)	Không retry, chuyển thẳng FAILED
Schema validation fail	Không retry, chuyển thẳng FAILED
11. Async processing (Kafka)
Khi channelResolved = KAFKA:

JobController nhận request → tạo job PENDING

AsyncJobDispatcher publish ReportJobCreatedEvent lên Kafka topic report-request

JobAsyncConsumer (Kafka listener) nhận event → xử lý job:

DataResolutionService.resolve() (pull data)

RenderService.render() (generate report)

Lưu kết quả, update status

WebhookDeliveryService (async) gọi callback khi job hoàn thành

12. Pull callback contract (API-P02)
Platform → Provider
json
POST {callbackUrl}
{
  "envelope": {
    "messageId": "m-001",
    "correlationId": "a1b2c3d4-...",
    "tenantId": "tenant-sales",
    "messageType": "DATA_PULL_REQUEST",
    "timestamp": "2026-06-20T09:00:01Z"
  },
  "payload": {
    "reportCode": "MONTHLY_SALES",
    "params": { "month": "2026-06" }
  }
}
Provider → Platform
Success (200 OK):

json
{ "status": "OK", "data": [ { "productName": "Áo thun", "quantity": 120 } ] }
Business error (4xx - no retry):

json
{ "status": "ERROR", "errorCode": "DATA_NOT_FOUND", "message": "No data for period" }
Transient error (5xx - retry):

json
{ "status": "ERROR", "errorCode": "INTERNAL_ERROR", "message": "Database unavailable" }
13. Error codes convention
Prefix	Module	Ví dụ
TENANT_	Tenant	TENANT_001 (code exists), TENANT_002 (not found)
PROV_	Provider	PROV_004 (invalid key), PROV_008 (schema validation)
CONS_	Consumer	CONS_001 (tenant not found)
TEMPL_	Template	TEMPL_002 (invalid XML), TEMPL_005 (compile failed)
DEF_	Report Definition	DEF_001 (tenant not found), DEF_005 (version not draft)
SHARE_	Share Permission	SHARE_001 (owner not found), SHARE_003 (already exists)
JOB_	Job	JOB_004 (definition not found), JOB_007 (render failed)
DLQ_	Dead Letter	DLQ_001 (not found), DLQ_002 (already resolved)
AUTH_	Authentication	AUTH_001 (invalid credentials)
VERS_	Versioning	VERS_001 (version bump mismatch)
RENDER_	Render	RENDER_001 (compile failed), RENDER_004 (storage upload)
VALIDATION_	Validation	VALIDATION_FAILED (generic validation error)
14. Testing strategy
Unit tests
Service logic với mock repositories

ChannelDecisionService với các tín hiệu AUTO

VersioningRuleService với semantic versioning

Integration tests (Testcontainers)
JobControllerIntegrationTest - full flow generate → render → download

ProviderDataControllerIntegrationTest - push data → claim by job

Testcontainers với PostgreSQL và Kafka containers

Test coverage targets
Service layer: >80%

Controller layer: >70%

Infrastructure layer: >60%

15. Deployment considerations
Environment variables
yaml
# application.yml
spring:
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/report_platform}
    username: ${DB_USER:postgres}
    password: ${DB_PASSWORD:postgres}
  redis:
    host: ${REDIS_HOST:localhost}
    port: ${REDIS_PORT:6379}
  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP:localhost:9092}
storage:
  endpoint: ${S3_ENDPOINT:http://localhost:9000}
  access-key: ${S3_ACCESS_KEY:minioadmin}
  secret-key: ${S3_SECRET_KEY:minioadmin}
  bucket: ${S3_BUCKET:report-platform}
jwt:
  secret: ${JWT_SECRET:your-secret-key}
  expiration: ${JWT_EXPIRATION:86400000}
Health checks
/actuator/health - liveness probe

/actuator/ready - readiness probe

Monitoring
Micrometer metrics tích hợp sẵn

Custom metrics: job count by status, render time, retry count

Log structured với MDC context (tenantId, jobId, correlationId)

16. Future considerations
Partitioning: report_job, audit_log, job_status_history có thể partition theo tháng khi volume lớn.

Caching: Redis cache cho `report