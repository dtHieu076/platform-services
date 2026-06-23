# Kiến trúc Hệ thống — Report Platform Core

> Tài liệu mô tả kiến trúc kỹ thuật của dự án **Report Platform Core** (`com.reportplatform.core`) — một nền tảng sinh báo cáo (report generation) đa khách thuê (multi-tenant). Trong đó **Provider** đẩy dữ liệu nguồn vào hệ thống, **Consumer** gọi API để yêu cầu sinh báo cáo dựa trên template JasperReports, được điều phối qua hai kênh: đồng bộ (HTTP) hoặc bất đồng bộ (Kafka).

> ⚠️ **Lưu ý phạm vi phân tích:** Gói mã nguồn được cung cấp **không chứa `pom.xml`/`build.gradle`** lẫn file cấu hình (`application.yml`/`.properties`). Vì vậy các phiên bản công nghệ ở Mục 1 được **suy luận từ bằng chứng trong mã nguồn** (import, annotation, namespace) — cần đối chiếu lại với file build thực tế khi có. Ngoài ra, tại thời điểm đóng gói, phần lớn phương thức ở tầng `Service` đang ở dạng *contract-first*: chữ ký hàm và Javadoc đặc tả (PRE-CONDITIONS/STEP/POST-CONDITIONS/EXCEPTIONS) đã hoàn chỉnh, nhưng thân hàm chỉ `throw new UnsupportedOperationException("pending")`. Toàn bộ gói `infrastructure/` (Kafka, Redis, Security, Storage, Jasper, HTTP Client) hiện là **file rỗng** — class đã được đặt đúng package/tên theo thiết kế nhưng chưa triển khai. Tài liệu dưới đây mô tả **kiến trúc và pattern đã được hoạch định**, dựa trên cách tầng feature khai báo phụ thuộc tới các thành phần hạ tầng này (kể cả khi đang bị comment-out chờ kích hoạt).

---

## 1. Tổng quan Công nghệ (Tech Stack & Versions)

### 1.1 Đã xác nhận qua mã nguồn

| Thành phần | Công nghệ | Bằng chứng trong mã nguồn |
|---|---|---|
| Ngôn ngữ | **Java 17+ (LTS)** | Namespace `jakarta.*` (không phải `javax.*`) — đặc trưng của Spring Boot 3.x trở lên |
| Framework nền | **Spring Boot 3.x** | `@SpringBootApplication`, `@EnableScheduling` tại `PlatformCoreApplication` |
| Web layer | **Spring Web MVC** (`spring-boot-starter-web`) | `@RestController`, `@RequestMapping`, `ResponseEntity<T>`, `MultipartFile` (upload template) |
| Truy cập dữ liệu | **Spring Data JPA + Hibernate ORM 6.x** | `JpaRepository`, `@Query`/`@Param`, `@JdbcTypeCode(SqlTypes.JSON)` (API đặc trưng Hibernate 6) |
| Cơ sở dữ liệu | **PostgreSQL** | Cột `columnDefinition = "JSONB"` xuất hiện trên nhiều entity (`params`, `schema_json`, `payload`, `config_value`…) — JSONB là kiểu riêng của PostgreSQL |
| Validation | **Jakarta Bean Validation + Hibernate Validator** | `@NotBlank`, `@NotNull`, `@Positive`, `@PositiveOrZero`, `@Size`, `@URL` trên các DTO request |
| Messaging bất đồng bộ | **Apache Kafka** (Spring for Apache Kafka) | `@KafkaListener(topics = "report-request", groupId = "report-platform")` tại `JobAsyncConsumer` |
| JSON binding | **Jackson** | `@JsonInclude(NON_NULL)`, `JsonNode` (dùng trong `GenerateReportRequest`) |
| Giảm boilerplate | **Lombok** | `@Data`, `@Builder`, `@Getter/@Setter`, `@RequiredArgsConstructor`, `@Slf4j`, `@EqualsAndHashCode(callSuper = true)` |
| Lập lịch nền | **Spring Scheduling** | `@EnableScheduling`, `@Scheduled(cron = ...)`, `@Scheduled(fixedDelay = ...)` cho các job dọn dẹp/retry |
| Quản lý giao dịch | **Spring Transaction Management** | `@Transactional` ở cấp Service cho mọi thao tác ghi dữ liệu |

### 1.2 Đã hoạch định trong kiến trúc (suy luận từ gói `infrastructure/`, cần xác minh dependency thực tế)

| Thành phần | Công nghệ dự kiến | Vai trò |
|---|---|---|
| Caching / Rate limiting | **Redis** (`spring-boot-starter-data-redis`) | `CacheService`, `QuotaService` — cache & kiểm soát hạn mức request/push theo phút |
| Bảo mật | **Spring Security** (JWT + API Key) | `JwtTokenProvider`, `AdminJwtAuthFilter` (Admin Portal); `ApiKeyGenerator`, `ApiKeyAuthFilter`, `HashService` (Provider/Consumer) |
| AOP | **Spring AOP** | `RoleCheckAspect` thực thi annotation tuỳ biến `@RequireRole` |
| Sinh báo cáo | **JasperReports** | `JasperCompileService`, `JasperFillService`, `JasperExportService`, `JasperCacheService` |
| Object Storage | **Lưu trữ tương thích S3** (có presigned URL) | `StorageService`, `StorageConfig` — lưu file template `.jrxml` và kết quả báo cáo |
| HTTP Client nội bộ | **RestClient/WebClient dùng chung** | `HttpClientConfig` — gọi callback Provider (`PullCallbackClient`) và gửi webhook (`WebhookDeliveryService`) |

> **Khuyến nghị:** bổ sung `pom.xml`/`build.gradle` đầy đủ ở lần đóng gói tiếp theo để chốt chính xác phiên bản Spring Boot, JasperReports, driver PostgreSQL, thư viện JWT (jjwt/nimbus...) đang dùng.

---

## 2. Cấu trúc Gói (Package Structure)

Dự án tổ chức theo mô hình **Package-by-Feature** (còn gọi là *Package-by-Component* / Modular Monolith) — **không** theo Package-by-Layer truyền thống (gom `controller/`, `service/`, `repository/`, `model/` tách rời ở cấp gốc). Mỗi nghiệp vụ là một package độc lập dưới `com.reportplatform.core`, tự chứa đủ Controller → Service → Repository → Entity → DTO riêng.

```
com.reportplatform.core
├── PlatformCoreApplication.java   # Entry point
├── common/                        # Thành phần dùng chung, không chứa nghiệp vụ
├── infrastructure/                # Tích hợp hạ tầng kỹ thuật (Kafka, Redis, Storage, Security, Jasper, HTTP)
├── admin/                         # Quản trị viên hệ thống & đăng nhập Admin
├── tenant/                        # Khách thuê — biên multi-tenant gốc
├── provider/                      # Đơn vị cung cấp dữ liệu nguồn cho báo cáo
├── consumer/                      # Đơn vị tiêu thụ — gọi API sinh báo cáo
├── incomingdata/                  # Vùng đệm dữ liệu Provider đẩy lên, chờ Job nhận
├── reportdefinition/              # Định nghĩa báo cáo & quản lý phiên bản (versioning)
├── template/                      # Template JasperReports (.jrxml)
├── job/                           # "Trái tim" hệ thống — vòng đời sinh báo cáo (state machine)
├── sharepermission/                # Phân quyền chia sẻ báo cáo chéo tenant
├── platformconfig/                # Cấu hình hệ thống dạng key-value (global/tenant override)
└── auditlog/                      # Nhật ký hành vi (audit trail)
```

### 2.1 Vai trò từng package

| Package | Vai trò |
|---|---|
| `common/` | Thành phần tầng ứng dụng dùng chung toàn cục: base entity, exception, response wrapper — không phụ thuộc vào bất kỳ feature nào. |
| `infrastructure/` | "Adapter" kết nối tới hệ thống/kỹ thuật bên ngoài (Kafka, Redis, Storage, JWT/API Key, JasperReports, HTTP Client). |
| `admin/` | Tài khoản & xác thực quản trị viên (`SUPER_ADMIN`/`OPERATOR`) — cổng vào nhóm API `/api/v1/admin/*`. |
| `tenant/` | Khách thuê — biên multi-tenant mà mọi entity nghiệp vụ khác tham chiếu tới (`tenant_id`). |
| `provider/` | Đăng ký & xác thực (API Key) hệ thống nguồn dữ liệu; nhận data qua cơ chế Push hoặc bị Pull qua callback. |
| `consumer/` | Đăng ký & xác thực (API Key) hệ thống tiêu thụ; là chủ thể gọi API sinh báo cáo. |
| `incomingdata/` | Vùng đệm tạm lưu dữ liệu Provider đẩy lên kèm `correlationId` và TTL, chờ `Job` tương ứng claim. |
| `reportdefinition/` | Khai báo "loại báo cáo" (`reportCode`) gắn với template + provider + schema dữ liệu; hỗ trợ versioning kiểu semver (MAJOR/MINOR) qua `VersioningRuleService`. |
| `template/` | Quản lý file template JasperReports — upload, tính checksum, test-render preview. |
| `job/` | Package lớn nhất, **lõi nghiệp vụ**: vòng đời một yêu cầu sinh báo cáo (`ReportJobEntity` state machine), điều phối kênh xử lý, resolve dữ liệu, render, retry, dead-letter, webhook. |
| `sharepermission/` | Cấp quyền cho một tenant sử dụng `reportCode` thuộc sở hữu tenant khác (cross-tenant access). |
| `platformconfig/` | Kho cấu hình key-value, hỗ trợ fallback cấu hình theo tenant → cấu hình toàn cục. |
| `auditlog/` | Ghi nhận hành động quan trọng (ai, làm gì, trên đối tượng nào, kết quả) phục vụ truy vết & tuân thủ. |

### 2.2 Quy ước cấu trúc bên trong mỗi feature package

Mỗi package nghiệp vụ tuân theo cùng một khuôn mẫu, giúp dev mới định vị code nhanh chỉ cần biết tên feature:

```
<feature>/
├── <Feature>Controller.java   # REST endpoint, map request -> Service, bọc kết quả qua ApiResponse<T>
├── <Feature>Entity.java       # JPA Entity, kế thừa common/base/BaseEntity
├── <Feature>Repository.java   # Spring Data JPA Repository interface
├── <Feature>Service.java      # Business logic, @Transactional cho thao tác ghi
└── dto/
    ├── <Action>Request.java   # Request DTO, gắn Jakarta Validation annotation
    └── <Action>Response.java  # Response DTO
```

Một số feature lớn (như `job/`) có thêm các **Service phụ trợ chuyên biệt**, tách theo nguyên tắc Single Responsibility thay vì dồn hết logic vào một Service "khổng lồ" — ví dụ `ChannelDecisionService` (quyết định kênh xử lý), `DataResolutionService` (resolve dữ liệu từ Provider), `RenderService` (điều phối render Jasper + upload storage), `RetryService`, `WebhookDeliveryService`, `DeadLetterService`.

---

## 3. Kiến trúc Hạ tầng (Infrastructure Usage)

### 3.1 Nguyên tắc thiết kế: Facade hạ tầng + Dependency Injection

Các package nghiệp vụ (`job/`, `provider/`, `template/`, `admin/`…) **không** thao tác trực tiếp với client công nghệ cấp thấp (ví dụ `KafkaTemplate`, `RedisTemplate`, SDK S3, thư viện JWT). Thay vào đó, mỗi mối quan tâm hạ tầng được bọc trong **một Service "Facade" duy nhất** đặt tại `infrastructure/<concern>/`, expose một API nghiệp vụ hẹp và rõ ràng. Tầng Service nghiệp vụ inject các facade này qua constructor injection (Lombok `@RequiredArgsConstructor`) — đúng tinh thần **Dependency Injection / Inversion of Control** của Spring, kết hợp **Facade/Gateway Pattern**.

Bằng chứng rõ nhất nằm ở cách các Service nghiệp vụ khai báo phụ thuộc (hiện đang comment-out, chờ infra hoàn thiện để kích hoạt):

```java
// job/RenderService.java
private final JobRepository jobRepository;
private final ReportResultRepository reportResultRepository;
// private final JasperCompileService jasperCompileService;
// private final JasperFillService jasperFillService;
// private final JasperExportService jasperExportService;
// private final StorageService storageService;
```

`RenderService` (thuộc package nghiệp vụ `job`) chỉ biết đến **hợp đồng nghiệp vụ** mà `JasperFillService`/`StorageService` cung cấp (compile/fill/export template, upload file) — hoàn toàn không biết JasperReports được cấu hình ra sao hay storage backend là S3, MinIO hay GCS. Lợi ích:

- Thay đổi nhà cung cấp lưu trữ/cache/message broker chỉ ảnh hưởng nội bộ `infrastructure/`, không lan ra logic nghiệp vụ.
- Dễ mock hạ tầng khi viết unit test cho tầng Service nghiệp vụ.

> **Ghi chú đánh giá kiến trúc:** Các facade này hiện là **class cụ thể (concrete class)**, chưa tách `interface` + `Impl` riêng. Đây là một biến thể "nhẹ" của Ports-and-Adapters (Hexagonal Architecture): đã đạt **tách biệt theo package/trách nhiệm**, nhưng chưa đạt **tách biệt theo hợp đồng bằng Java interface**. Nếu khả năng hoán đổi triển khai là yêu cầu quan trọng (ví dụ test với storage in-memory, hoặc đổi Kafka sang SQS), nên cân nhắc chính thức hoá Boundary pattern (`StorageService` interface ↔ `S3StorageServiceImpl`).

### 3.2 Chi tiết từng nhóm hạ tầng

| Sub-package | Thành phần chính | Tiêu thụ bởi (feature) | Mô tả luồng |
|---|---|---|---|
| `infrastructure/kafka/` | `KafkaConfig`, `KafkaProducerService`, `events.ReportJobCreatedEvent`, `events.ReportJobCompletedEvent` | `job.AsyncJobDispatcher` (publish), `job.JobAsyncConsumer` (`@KafkaListener` consume) | Khi `ChannelDecisionService` quyết định kênh `KAFKA`, `AsyncJobDispatcher` publish `ReportJobCreatedEvent` lên topic `report-request`; `JobAsyncConsumer` lắng nghe và điều phối tiếp `DataResolutionService` → `RenderService` → `RetryService`. Đây là cơ chế xử lý **bất đồng bộ, decoupling** giữa thời điểm nhận request và thời điểm xử lý thật. |
| `infrastructure/redis/` | `RedisConfig`, `CacheService`, `QuotaService` | `job.JobService` (kiểm tra quota request/phút), `provider.ProviderService` (kiểm tra quota push/phút) | `QuotaService` đóng vai trò bộ đếm rate-limit phân tán bằng Redis (phù hợp khi scale nhiều instance); `CacheService` dùng cho dữ liệu truy cập nhanh, TTL ngắn (ví dụ cache thông tin template đã compile). |
| `infrastructure/storage/` | `StorageConfig`, `StorageService` | `template.TemplateService` (upload `.jrxml`, preview render), `job.RenderService` (upload kết quả báo cáo), `job.ResultCleanupScheduler` (xoá file hết hạn) | Cung cấp thao tác upload/download/generate presigned URL — tách biệt tầng nghiệp vụ khỏi chi tiết SDK lưu trữ object cụ thể. |
| `infrastructure/jasper/` | `JasperCompileService`, `JasperFillService`, `JasperExportService`, `JasperCacheService` | `job.RenderService` (render báo cáo thật), `template.TemplateService` (test-render preview) | Đóng gói vòng đời JasperReports: compile `.jrxml` → fill dữ liệu → export định dạng output (PDF…), có cache theo checksum để tránh compile lại không cần thiết. |
| `infrastructure/security/` | `JwtTokenProvider`, `AdminJwtAuthFilter`, `ApiKeyGenerator`, `ApiKeyAuthFilter`, `HashService`, `AuthenticatedAdmin`, `AuthenticatedTenant`, `RequireRole`, `RoleCheckAspect`, `SecurityConfig` | `admin.AdminUserService` (JWT login), `provider`/`consumer` Service (sinh & hash API Key) | Hai cơ chế xác thực song song: **JWT Bearer Token** cho Admin Portal nội bộ, **API Key (hash trước khi lưu)** cho tích hợp ngoài (Provider/Consumer). Phân quyền theo vai trò thực thi khai báo qua annotation `@RequireRole` kết hợp AOP (`RoleCheckAspect`) thay vì rải `if/else` kiểm tra role trong từng Controller. |
| `infrastructure/http/` | `HttpClientConfig`, `job.client.PullCallbackClient` | `job.DataResolutionService` (gọi Pull callback tới Provider), `job.WebhookDeliveryService` (gửi webhook kết quả về Consumer) | HTTP client dùng chung, cấu hình timeout/retry tập trung một nơi thay vì mỗi chỗ gọi HTTP tự khởi tạo client riêng. |

### 3.3 Luồng end-to-end minh hoạ sự phối hợp Feature ↔ Infrastructure

1. `consumer` gọi `POST /api/v1/reports/generate` → `job.JobController` → `job.JobService`.
2. `JobService` dùng `infrastructure/redis.QuotaService` kiểm tra rate-limit, `infrastructure/security` xác thực API Key.
3. `job.ChannelDecisionService` quyết định kênh xử lý (HTTP đồng bộ hay KAFKA bất đồng bộ).
4. Nếu KAFKA: `job.AsyncJobDispatcher` → `infrastructure/kafka.KafkaProducerService` → topic `report-request` → `job.JobAsyncConsumer`.
5. `job.DataResolutionService` tra cứu `incomingdata` (dữ liệu Provider đã push) hoặc gọi `infrastructure/http.PullCallbackClient` để pull từ Provider.
6. `job.RenderService` gọi `infrastructure/jasper.*` để compile/fill/export, sau đó `infrastructure/storage.StorageService` để upload kết quả.
7. Thất bại tạm thời → `job.RetryService` lên lịch retry; vượt số lần thử tối đa → chuyển trạng thái `DEAD_LETTER`, quản lý bởi `job.DeadLetterService`.
8. Thành công → `job.WebhookDeliveryService` gọi webhook về Consumer (nếu cấu hình), đồng thời `auditlog.AuditLogService` ghi nhận hành động.

---

## 4. Các Lớp Dùng Chung Cốt Lõi (`common/`)

| Lớp | Vai trò |
|---|---|
| `common.base.BaseEntity` | `@MappedSuperclass` mà mọi Entity kế thừa: cấp `id` (UUID, tự sinh), `createdAt`/`updatedAt` tự động gán qua `@CreationTimestamp`/`@UpdateTimestamp` của Hibernate — tránh lặp code audit field ở từng entity. |
| `common.exception.BusinessException` | `RuntimeException` nghiệp vụ dùng xuyên suốt mọi Service, mang theo `errorCode` (mã lỗi nghiệp vụ, ví dụ `JOB_002`), `httpStatus` tương ứng, và `details` (object) tuỳ chọn — chuẩn hoá cách Service báo lỗi thay vì ném exception "trần". |
| `common.exception.GlobalExceptionHandler` | `@RestControllerAdvice` bắt tập trung `BusinessException` và `MethodArgumentNotValidException` (lỗi từ `@Valid`), chuyển thành `ErrorResponse` nhất quán cho toàn bộ API. *Lưu ý: hiện chưa có handler bắt `Exception.class` chung — lỗi runtime không lường trước sẽ rơi về xử lý mặc định của Spring (500); nên cân nhắc bổ sung khi hoàn thiện.* |
| `common.response.ApiResponse<T>` | "Envelope" chuẩn bọc mọi response: thành công (`ApiResponse.success(data)`) hoặc thất bại (`ApiResponse.error(code, message)`) — đảm bảo **mọi** Controller trả về cùng một hình dạng JSON (`{success, data, error}`), giúp FE/Consumer tích hợp nhất quán. |
| `common.response.ErrorResponse` | Cấu trúc lỗi chuẩn (`errorCode`, `message`, `details`) — dùng trong cả `ApiResponse.error()` và `GlobalExceptionHandler`. |
| `common.response.PageResponse<T>` | Wrapper phân trang tự định nghĩa (`items`, `page`, `pageSize`, `totalItems`) thay vì trả thẳng `org.springframework.data.domain.Page` ra ngoài API — tách biệt model nội bộ JPA khỏi hợp đồng API public. |

---

## 5. Ghi chú dành cho Developer mới gia nhập

- **Quy ước đặc tả nghiệp vụ:** Hầu hết phương thức Service trong dự án có Javadoc theo khuôn mẫu cố định — `PRE-CONDITIONS` (điều kiện đầu vào) → `STEP n` (các bước xử lý tuần tự) → `POST-CONDITIONS` (trạng thái sau khi thực thi) → `EXCEPTIONS` (mã lỗi nghiệp vụ kèm HTTP status). Đây là dạng đặc tả theo **Design-by-Contract** — hãy đọc kỹ comment này trước khi cài đặt logic, vì nó chính là spec cần tuân thủ.
- **Trạng thái hiện tại:** Nhiều phương thức Service đang `throw new UnsupportedOperationException("pending")` — đây **không phải lỗi**, mà là điểm cần triển khai tiếp theo dựa trên đặc tả Javadoc nói trên.
- **Quy ước phụ thuộc hạ tầng:** Khi cần dùng một thành phần `infrastructure/*` trong Service nghiệp vụ, hãy inject như một field `private final` qua constructor (Lombok lo phần khởi tạo) — không gọi trực tiếp client công nghệ cấp thấp từ package nghiệp vụ.
- **Multi-tenancy:** Hầu hết entity nghiệp vụ đều có khoá ngoại `tenant_id` trỏ về `TenantEntity` — luôn lọc/kiểm tra theo tenant khi viết Repository/Service mới để tránh rò rỉ dữ liệu chéo tenant ngoài ý muốn (trừ trường hợp được `sharepermission` cho phép tường minh).
