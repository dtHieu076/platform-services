# Giải thích Platform Core — Từ tổng quan đến chi tiết

## Phần 1: Core là gì và giải quyết bài toán gì?

### 1.1. Vai trò

**Platform Core** là **backend service trung tâm** của toàn hệ thống Workflow Platform. Nó là:

- **Nhạc trưởng (orchestrator)**: điều phối giữa **workflow engine (Zeebe)** và các **dịch vụ vệ tinh (satellite services)**.
- **Nguồn sự thật (source of truth)**: quản lý metadata về quy trình, team, user, service, topic, incident — những thứ Zeebe không biết.
- **Admin backend**: cung cấp REST API cho AdminUI (deploy process, quản lý user, xem audit, xử lý incident...).
- **Shadow DB manager**: đồng bộ dữ liệu runtime từ Zeebe về PostgreSQL để truy vấn nhanh, không cần gọi Zeebe mỗi lần.
- **Job Gateway**: cung cấp kênh WebSocket cho worker SDK nhận job.
- **Realtime hub**: đẩy sự kiện realtime cho AdminUI qua WebSocket (trạng thái instance, worker, element, incident, variable).

### 1.2. Sơ đồ vị trí trong hệ thống

```
┌─────────────────────────────────────────────────────────────┐
│                       AdminUI (frontend)                     │
└───────┬───────────────────────────────────────┬─────────────┘
        │ REST                                  │ WebSocket (UI realtime)
        ▼                                       ▼
┌─────────────────────────────────────────────────────────────┐
│                    PLATFORM CORE                             │
│                                                              │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐      │
│  │  REST API    │  │  WebSocket   │  │  Scheduler   │      │
│  │  (Admin)     │  │  (Job + UI)  │  │  (Background)│      │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘      │
│         │                 │                 │               │
│         └────────────┬────┴─────────────────┘               │
│                      ▼                                       │
│              ┌───────────────┐                               │
│              │  Business     │                               │
│              │  Modules × ~20 │                               │
│              └───────┬───────┘                               │
│                      │                                       │
│         ┌────────────┴────────────┐                          │
│         ▼                         ▼                          │
│  ┌─────────────┐          ┌──────────────┐                  │
│  │ PostgreSQL  │          │    Redis     │                  │
│  │ (JPA)       │          │  (cache/lock)│                  │
│  └─────────────┘          └──────────────┘                  │
└──────────┬───────────────────────────────┬──────────────────┘
           │ gRPC                          ▲ HTTP webhook
           ▼                               │
    ┌─────────────┐              ┌────────────────────┐
    │   Zeebe     │──exporter───►│  zeebe-webhook-    │
    │  (engine)   │              │  exporter          │
    └─────────────┘              └────────────────────┘
```

### 1.3. Bài toán Core giải quyết

| Vấn đề                                                 | Core giải quyết bằng cách                                             |
| --------------------------------------------------------- | ------------------------------------------------------------------------- |
| Zeebe chỉ biết BPMN, không biết "ai sở hữu process" | Thêm metadata:`process_definitions` với owner team, tags, description |
| Zeebe không có khái niệm "user", "team", "role"       | Module`identityaccess`                                                  |
| Zeebe không audit được admin actions                  | Audit log append-only                                                     |
| Admin cần xem incident history, retry job                | Shadow DB sync + REST API                                                 |
| Worker SDK cần kênh nhận job realtime                  | WebSocket job gateway                                                     |
| AdminUI cần thấy trạng thái chạy realtime            | WebSocket UI realtime hub                                                 |
| Có nhiều environment (dev/staging/prod)                 | Environment isolation ở mọi tầng                                       |
| Cross-cutting concerns (auth, cache, lock, rate limit)    | Platform module dùng chung                                               |

### 1.4. Nguyên tắc cốt lõi

1. **Chia theo bounded context**: mỗi module nghiệp vụ có ranh giới rõ ràng, giao tiếp qua port + adapter.
2. **Environment isolation**: mọi truy vấn DB đều filter theo `environment_id`.
3. **Append-only audit**: `audit_logs` không bao giờ UPDATE/DELETE.
4. **Immutable value object**: value object là record Java, bất biến.
5. **Fail-fast validation**: policy validate ngay tại ranh giới module, không để lỗi lan ra ngoài.
6. **Ports & Adapters cho cross-module**: không import chéo module nghiệp vụ; giao tiếp qua interface ở tầng `integration/`.

---

## Phần 2: Kiến trúc tổng quan — 3 tầng lớn

Core được chia thành **3 khối lớn**:

```
┌─────────────────────────────────────────────────────────────┐
│  Tầng 1: BUSINESS MODULES (~20 bounded contexts)            │
│    auditlog, backgroundjob, bpmnevent, dashboard,           │
│    identityaccess, inboundwebhook, incident, integration,   │
│    job, jobgateway, notification, processdefinition,        │
│    processinstance, realtime, systemconfig, topic,          │
│    usertask, worker                                         │
└─────────────────────────────────────────────────────────────┘
                             │ (dùng chung)
                             ▼
┌─────────────────────────────────────────────────────────────┐
│  Tầng 2: PLATFORM INFRASTRUCTURE                            │
│    cache, eventing, http, lock, observability, openapi,     │
│    persistence, ratelimit, reporting, security, time,       │
│    transaction, workflowengine                              │
└─────────────────────────────────────────────────────────────┘
                             │ (dùng chung)
                             ▼
┌─────────────────────────────────────────────────────────────┐
│  Tầng 3: SHARED KERNEL                                      │
│    context/  error/  event/  port/  result/  security/      │
│    valueobject/  web/  workflowengine/                      │
└─────────────────────────────────────────────────────────────┘
```

**Quy tắc phụ thuộc**:

- **Business modules** được import `platform/`, `shared/`. **Không** import business module khác trực tiếp — phải qua **Port + Adapter** đặt tại `integration/`.
- **Platform infrastructure** được import `shared/`. **Không** import business module.
- **Shared kernel** không import gì cả — đây là "hạt nhân" ổn định.

**Lý do tách 3 tầng**: Business module có thể được tái cấu trúc, tách ra microservice, hoặc thay thế. Platform infrastructure là các capability kỹ thuật có thể swap provider (Redis ↔ in-memory cache). Shared kernel là contract chung không đổi.

---

## Phần 3: Pattern chuẩn của mỗi Business Module

Mọi business module **đều tuân thủ cùng một bố cục package** giống nhau. Đây là điểm mạnh nhất của Core — developer chỉ cần học 1 lần, áp dụng cho ~20 modules.

```
feature-module/
│
├── dto/
│   ├── request/         Input DTOs (record bất biến)
│   └── response/        Output DTOs (View Models)
│
├── entity/              JPA entity + business method (invariant nằm trong entity)
│   └── enums/           Enum dùng chung cho entity
│
├── policy/              Business rules (validation cross-aggregate, high-risk)
│
├── repository/
│   ├── XxxRepository.java              Spring Data repository
│   └── specification/                  JPA Criteria specs cho filter động
│
├── mapper/              Entity ↔ DTO mapping (static method, không dùng MapStruct)
│
├── integration/         Cross-module adapter
│   ├── XxxPort.java                    Interface (outbound port)
│   └── adapter/                        Implementation gọi module khác
│
├── service/             Use case / application service
│   ├── XxxCommandService.java          Interface
│   ├── XxxQueryService.java            Interface
│   └── impl/                           Implementation
│
├── worker/              Background worker (nếu có @Scheduled)
│
└── XxxController.java   REST controller (đặt ở package root của module)
```

### 3.1. Tại sao entity chứa business method?

Invariant của aggregate được validate **ngay trong entity**. Ví dụ `ProcessInstanceEntity.terminate(reason, now)` tự throw `BusinessException` nếu state đã ended hoặc reason quá ngắn. Service **không** validate lại — chỉ gọi và để entity tự bảo vệ.

Lợi ích:

1. **Không thể vi phạm invariant** dù service nào gọi.
2. **Test entity độc lập** — không cần Spring context.
3. **Đọc code là hiểu luật** — không phải lùng validation ở 5 nơi.

### 3.2. Tại sao có `service/impl/`?

Tách interface (`XxxCommandService`, `XxxQueryService`) khỏi implementation (`XxxCommandServiceImpl`). Interface là **contract** cho controller và cho cross-module adapter; impl là chi tiết. Pattern này cho phép:

1. **Mock dễ** khi test controller hoặc cross-module adapter.
2. **Swap implementation** khi cần (ví dụ: caching decorator, shadow mode).
3. **Ranh giới rõ**: service chỉ phụ thuộc interface, không phụ thuộc class cụ thể.

### 3.3. Tại sao có `integration/`?

Cross-module call không được import chéo. Module A muốn hỏi module B thì:

1. Định nghĩa `XxxPort` (interface) trong `A/integration/`.
2. Viết `XxxAdapter` (class) trong `A/integration/adapter/`, adapter này inject service của B.
3. Service A chỉ thấy `XxxPort`, không thấy B.

Khi B đổi API, chỉ adapter của A cần sửa — service A không biết gì.

### 3.4. Tại sao có `mapper/`?

Entity (JPA, có mutable field) và DTO (record, immutable) là hai thế giới khác nhau. Mapper là **static final class** với method `toResponse`, `toListItem`, `toDetail`... Không dùng MapStruct vì:

- Mapping thường có logic nhẹ (null fallback, đổi tên field, gộp field).
- Static method dễ debug, dễ đọc, không cần annotation processor.
- Compile nhanh hơn.

---

## Phần 4: Chi tiết tầng Shared Kernel

Đây là nơi chứa những thứ **mọi module đều dùng**.

### 4.1. `shared/error/`

- `ErrorCode` — enum mã lỗi toàn hệ thống (`PROCESS_NOT_FOUND`, `INCIDENT_ALREADY_RESOLVED`, ...).
- `BusinessException` — exception nghiệp vụ, mang theo `ErrorCode` + details.
- `ApplicationError`, `ValidationError` — DTO nội bộ cho lỗi.

**Điểm quan trọng**: `BusinessException` là **ngôn ngữ chung** giữa các tầng. Mọi module throw cùng loại exception; `GlobalExceptionHandler` map sang HTTP status qua `ErrorHttpStatusMapper`.

### 4.2. `shared/port/`

Các outbound port **không thuộc platform capability nào cụ thể**:

| Port                            | Vai trò                                     |
| ------------------------------- | -------------------------------------------- |
| `ClockPort`                   | Abstraction cho`Instant.now()` — testable |
| `CachePort`                   | Cache key-value có TTL                      |
| `LockPort`                    | Distributed lock                             |
| `RateLimitPort`               | Fixed-window rate limit                      |
| `EventPublisher`              | Publish domain event                         |
| `OutboxPort`                  | Append event vào outbox (transactional)     |
| `IdGeneratorPort`             | Sinh ID (UUID mặc định)                   |
| `UnitOfWorkPort`              | Transaction boundary                         |
| `WorkflowEngineReconnectPort` | Force reconnect stream tới engine           |

### 4.3. `shared/security/`

- `ActorPrincipal` — record mô tả người thực hiện hành động (USER / SERVICE / SYSTEM), có `environmentId`, `roles`, `teamScopeIds`.
- `ActorContextPort` — đọc actor hiện tại từ context (Spring Security hoặc context khác).
- `ScopedPrincipal` — interface cho principal có scope team; cung cấp `isPlatformAdmin()`.

`ActorPrincipal` là **record bất biến**. Có 3 static factory: `user(...)`, `service(...)`, `system()`. Chính nhờ record này mà **mọi module** đều có thể hỏi "Ai đang thực hiện?" mà không cần biết chi tiết Spring Security.

### 4.4. `shared/event/`

- `DomainEvent` (marker interface), `DomainEventMetadata`, `DomainEventId`.

### 4.5. `shared/context/`

- `CorrelationContextPort` — đọc correlation ID của request hiện tại.
- `EnvironmentContextPort` — đọc environment của execution hiện tại.

### 4.6. `shared/web/`

- `ApiResponse<T>` — envelope response chuẩn.
- `PageResponse<T>` + `Pagination` — envelope cho phân trang.
- `ErrorDetail`, `ResponseMeta` — các phần con.
- `GlobalExceptionHandler`, `ErrorHttpStatusMapper`, `RestErrorResponseFactory` — xử lý exception → response.

**Envelope chuẩn**:

```json
{
  "success": true,
  "data": { ... },
  "error": null,
  "meta": { "requestId": "...", "timestamp": "..." }
}
```

Mọi REST controller trong Core đều trả `ApiResponse` hoặc `PageResponse`.

### 4.7. `shared/workflowengine/`

Contract trung lập với workflow engine cụ thể:

- **Commands**: `StartWorkflowCommand`, `DeployWorkflowCommand`, `PublishWorkflowMessageCommand`, `BroadcastWorkflowSignalCommand`, `ModifyWorkflowInstanceCommand`, `SetWorkflowVariablesCommand`.
- **Ports**: `WorkflowEnginePort`, `WorkflowDeploymentPort`, `WorkflowInstanceCommandPort`, `WorkflowMessagePort`, `WorkflowVariablePort`, `WorkflowTopologyPort`.
- **Model**: `WorkflowEngineDescriptor`, `WorkflowEngineCapabilities`, các reference (`WorkflowInstanceReference`, `WorkflowJobReference`, ...).
- **Exceptions**: `WorkflowEngineException` và các subclass (`WorkflowEngineUnavailableException`, `WorkflowResourceNotFoundException`, ...).

Nhờ tầng này, business module không bao giờ import trực tiếp SDK của Zeebe — chỉ thấy `WorkflowInstanceCommandPort` và các command record.

---

## Phần 5: Chi tiết tầng Platform Infrastructure

Đây là các **capability kỹ thuật** không liên quan nghiệp vụ. Mỗi capability có **2-3 implementations** có thể swap qua config.

### 5.1. `platform/cache/`

Cung cấp `CachePort` cho business modules.

| Impl                     | Khi nào dùng                      |
| ------------------------ | ----------------------------------- |
| `InMemoryCacheAdapter` | Single-instance deploy, development |
| `RedisCacheAdapter`    | Multi-instance deploy (production)  |

Swap qua `platform.cache.provider=memory|redis` trong YAML.

### 5.2. `platform/lock/`

Cung cấp `LockPort` cho distributed lock.

| Impl                    | Đặc điểm                                   |
| ----------------------- | ---------------------------------------------- |
| `InMemoryLockAdapter` | `ReentrantLock` per JVM                      |
| `RedisLockAdapter`    | SETNX + Lua script release, an toàn cross-pod |

### 5.3. `platform/ratelimit/`

Cung cấp `RateLimitPort` cho fixed-window rate limiting.

| Impl                         | Đặc điểm                       |
| ---------------------------- | ---------------------------------- |
| `InMemoryRateLimitAdapter` | `ConcurrentHashMap` + AtomicLong |
| `RedisRateLimitAdapter`    | Lua script INCR + PEXPIRE          |

### 5.4. `platform/time/`

Cung cấp `ClockPort` — abstraction cho `Instant.now()`. Mọi module dùng port này để testable.

### 5.5. `platform/transaction/`

Cung cấp `UnitOfWorkPort` — abstraction cho transaction boundary. `SpringUnitOfWorkAdapter` wraps `TransactionTemplate`.

### 5.6. `platform/security/`

- `authentication/jwt/` — `JwtService` issue/parse JWT.
- `authorization/` — `ScopeGuard` kiểm tra quyền truy cập resource.
- `config/` — `PasswordConfig` (BCrypt), `SecurityConfig` (wire các crypto/token bean), `SecurityContextConfig` (ActorContextPort, EnvironmentContextPort).
- `context/` — `SecurityContextActorWriter` ghi actor vào `SecurityContextHolder`; `SpringSecurityActorContextAdapter` đọc actor; `SpringSecurityEnvironmentContextAdapter` đọc environment của service actor.
- `crypto/` — `EncryptionService` (Base64 cho legacy), `AesGcmCipher` (AES-256-GCM cho secret thật), `HmacSigner` (HMAC-SHA256).
- `token/` — `SecureTokenGenerator` sinh token URL-safe.

**Điểm tinh tế**: Adapter `SpringSecurityActorContextAdapter` implements `ActorContextPort` (thuộc shared kernel). Nhờ đó, business module có thể inject `ActorContextPort` mà **không cần biết Spring Security**.

### 5.7. `platform/persistence/`

- `BaseEntity` — base class cho JPA entity (id, createdAt, updatedAt + auditing listener).
- `JpaAuditingConfig` — `@EnableJpaAuditing`.
- `UuidIdGeneratorAdapter` — implements `IdGeneratorPort`.

### 5.8. `platform/observability/`

- `CorrelationIdFilter` — Servlet filter đọc `X-Correlation-Id` từ header (hoặc sinh UUID).
- `CorrelationIdContext` — `ThreadLocal<String>` + MDC.
- `RequestLoggingFilter` — log mọi request với correlation ID.
- `MdcCorrelationContextAdapter` — implements `CorrelationContextPort`.

### 5.9. `platform/eventing/`

Outbox pattern cho domain events.

- `OutboxEventJpaEntity` — bảng `domain_event_outbox` với status `PENDING | PUBLISHED | DEAD_LETTER`.
- `JpaOutboxAdapter` — implements `OutboxPort`.
- `OutboxRelay` + `OutboxRelayWorker` — worker đọc PENDING, publish, update status.
- `SpringEventPublisherAdapter` — publish event qua `ApplicationEventPublisher`.

**Tại sao cần Outbox?** Domain event phải được publish **cùng transaction** với state change. Nếu publish trực tiếp mà transaction rollback, event đã đi mất. Outbox lưu event vào DB trong cùng transaction, worker riêng đọc và publish sau.

### 5.10. `platform/http/`

`HttpProbeService` — probe HTTP với timeout. `RestTemplateHttpProbeService` là impl mặc định. Dùng cho health check service vệ tinh, test SSO connection...

### 5.11. `platform/reporting/`

`ReportFileGenerator` — sinh file CSV/Excel. `CsvReportFileGenerator` là impl mặc định, có chống formula injection.

### 5.12. `platform/openapi/`

`OpenApiConfig` — cấu hình Swagger UI.

### 5.13. `platform/workflowengine/`

Adapter cho Zeebe.

- `config/WorkflowEngineAdapterConfig` — wire các adapter bean.
- `zeebe/capability/` — `ZeebeWorkflowEngineAdapter` mô tả descriptor + capabilities.
- `zeebe/deployment/` — `ZeebeWorkflowDeploymentAdapter` deploy BPMN.
- `zeebe/instance/` — `ZeebeWorkflowInstanceAdapter` (start/cancel/modify), `ZeebeWorkflowVariableAdapter` (set variables).
- `zeebe/message/` — `ZeebeWorkflowMessageAdapter` (publish message, broadcast signal).
- `zeebe/error/` — `ZeebeExceptionTranslator` map exception gRPC sang exception domain.
- `zeebe/health/` — `ZeebeTopologyHealthIndicator` cho Actuator.
- `zeebe/config/` — `ZeebeClientConfiguration` tạo `ZeebeClientHolder` (có `recreate()` để reset channel) + dynamic proxy `ZeebeClient`.
- `zeebe/export/` — sub-package cho Zeebe Exporter ingest.

**Zeebe Exporter sub-package** là phần phức tạp nhất:

```
platform/workflowengine/zeebe/export/
├── config/        Cấu hình dispatcher, queue, worker, security
├── dto/           Request/response cho ingest API
├── entity/        ZeebeExportedRecord (domain model record)
├── integration/   Port + adapter cho queue, dedup, dispatcher, signature, dead-letter, handler registry
├── mapper/        JsonNode → ZeebeExportedRecord
├── service/       IngestZeebeRecordBatchService, ProcessZeebeExportedRecordService
├── worker/        ZeebeExportRecordWorker (background thread)
└── ZeebeExportIngestController   POST /api/v1/ingest
```

**Luồng hoạt động**:

```
zeebe-webhook-exporter ──HTTP──► /api/v1/ingest (Core)
                                    │
                                    ▼
                          IngestZeebeRecordBatchService
                                    │ verify HMAC signature
                                    │ parse JSON array
                                    │ filter valueType (chỉ giữ PROCESS_INSTANCE, VARIABLE,
                                    │   JOB, INCIDENT, USER_TASK)
                                    │ enqueue
                                    ▼
                          ZeebeExportQueue (in-memory)
                                    │
                                    ▼
                          ZeebeExportRecordWorker (background thread)
                                    │ dequeue
                                    │ ProcessZeebeExportedRecordService
                                    │ dedup check
                                    │ dispatch theo valueType
                                    ▼
                          ZeebeExportRecordHandler (mỗi module implement)
                                    │ VD: ProcessInstanceZeebeExportAdapter
                                    │     JobZeebeExportAdapter
                                    │     IncidentZeebeExportAdapter
                                    │     UserTaskZeebeExportAdapter
                                    ▼
                          Update shadow DB + append timeline events + publish UI realtime
```

---

## Phần 6: Chi tiết các Business Module

Core có ~20 business module. Đi theo thứ tự "từ gần Zeebe đến xa" để dễ hiểu.

### 6.1. `processdefinition/` — Metadata quy trình

**Vai trò**: Quản lý metadata về BPMN process definition. Zeebe chỉ biết BPMN XML; module này thêm owner team, tags, description, version history, status (active/suspended/archived), owner.

**Nghiệp vụ chính**:

- Deploy BPMN (validate → parse → deploy Zeebe → lưu metadata → sync topic → grant permission).
- Validate BPMN (dry-run).
- Lifecycle: suspend / activate / archive / unarchive.
- Version diff, migration preflight.
- **Lazy recovery**: khi Zeebe mất state (NOT_FOUND), tự động deploy lại version mới nhất.

Deploy là luồng phức tạp nhất, gồm ~11 bước: validate BPMN → parse → check topic assignments → check cross-team conflict → deploy lên Zeebe → save definition → save version → sync topics → grant permissions → audit → trả detail.

### 6.2. `processinstance/` — Runtime instance (shadow DB)

**Vai trò**: Đồng bộ trạng thái process instance từ Zeebe về PostgreSQL. Admin cần xem instance nào đang chạy, variable gì, element nào active — Zeebe không hỗ trợ query nhanh cho việc này.

**Nghiệp vụ chính**:

- Start instance (gọi Zeebe + lưu shadow) — có lazy recovery khi Zeebe NOT_FOUND.
- Sync từ Zeebe exporter: instance lifecycle, element, variable.
- Thao tác admin: suspend / resume / terminate, update variable, move token.
- Bulk terminate (async qua background job nếu > 100).
- **Timeline append-only**: mọi bước đi của instance được ghi vào `process_instance_timeline_events`, phục vụ UI hiển thị "Story" của instance.
- History projection: element history, variable history, incident history.

### 6.3. `job/` — Shadow của Zeebe jobs

**Vai trò**: Đồng bộ job state từ Zeebe. Admin cần query "job nào đang locked bởi service nào".

**Nghiệp vụ chính**:

- List/get job với filter động (status, topic, process, service, time range).
- Sync từ Zeebe export — có cơ chế retry khi process instance chưa kịp persist.
- Fallback resolve service từ worker ID khi worker không còn trong registry.

### 6.4. `incident/` — Xử lý sự cố

**Vai trò**: Admin xử lý incident (job failed quá số retry, hoặc error từ service).

**Nghiệp vụ chính**:

- List/get incident với filter.
- Retry incident (gọi Zeebe + update state).
- Resolve incident (validate note ≥ 10 ký tự, gọi Zeebe).
- Bulk retry: nếu > 100 incident thì enqueue background job.
- Comment trên incident.
- **Sync incident từ Zeebe export**: cập nhật status instance (`incident` ↔ `running`), publish UI realtime, append timeline event.

### 6.5. `jobgateway/` — WebSocket gateway cho worker SDK

**Vai trò**: Module phức tạp nhất về concurrency. Cung cấp kênh WebSocket để SDK nhận job từ Zeebe stream và gửi kết quả về.

**Kiến trúc**:

```
Worker SDK ──WS──► ApiKeyHandshakeInterceptor (verify API key)
                        │
                        ▼
                   WorkerWebSocketHandler
                        │
                        ▼
                   WorkerSessionService (register, capacity, heartbeat)
                        │
                        ▼
                   WorkerStreamCoordinator (facade điều phối)
                        │
        ┌───────────────┼───────────────┐
        ▼               ▼               ▼
 StreamLifecycleManager  PendingJobQueue  WorkerSessionRegistry
        │
        ▼
    JobStreamPort (Zeebe server-side stream)
        │
        ▼
    JobCommandPort (complete/fail/bpmn-error)
```

**Cơ chế chính**:

- **Server-side streaming**: Core mở long-lived stream tới Zeebe cho mỗi topic. Zeebe push job xuống, Core dispatch cho worker session đang có slot.
- **Pending queue**: khi tất cả worker đều full, job được đẩy vào per-topic bounded queue; `LockExtender` renew lock định kỳ để Zeebe không redeliver.
- **Backpressure**: nếu queue cũng đầy, Core **fail explicit** job về Zeebe với error `CORE_QUEUE_FULL` để Zeebe redeliver sau backoff.
- **Watchdog**: nếu stream không nhận job nào trong 5 phút → force reconnect.
- **Auto-recreate Zeebe client**: sau 3 lần reconnect fail liên tiếp → reset channel.
- **Graceful shutdown**: gửi message `shutdown` cho worker, chờ grace period, đóng session.

**Domain model riêng**: `domain/model/`, `domain/valueobject/`, `domain/policy/` — dùng cho các value object như `JobKey`, `TopicName`, `WorkerId`, `ServicePrincipal`, `WorkerRegistration`...

### 6.6. `topic/` — Job type registry

**Vai trò**: "Topic" trong hệ thống = Zeebe job type. Module này quản lý config retry policy cho từng topic.

**Nghiệp vụ chính**:

- List/get topic với filter.
- Update retry policy (maxRetryCount, backoff, timeout) — có ràng buộc backoff ≤ timeout, maxRetry=0 → backoff=0.
- Lookup cho cross-module.

### 6.7. `integration/` — Quản lý satellite service

**Vai trò**: Đăng ký service vệ tinh, cấp API key, quản lý permission.

**Nghiệp vụ chính**:

- Register service (validate service ID pattern, owner team exists).
- Lifecycle: activate / deactivate / delete.
- Credential: generate API key (show-once), rotate, revoke. Secret được bảo vệ qua `SecretStorePort`.
- Permission: gán process permission, topic permission. Có bulk grant + grouped view (process → topic → serviceTask).
- Health check + metrics aggregation (daily + hourly).
- Live stats: in-flight job, pending queue, worker online, throughput per topic.
- Credential usage tracking (buffered + flush worker).

### 6.8. `worker/` — Worker registry

**Vai trò**: Registry các worker đang active (cho AdminUI xem "worker nào online").

**Nghiệp vụ chính**:

- Register worker, heartbeat, unregister.
- TTL-based lease (mặc định 5 phút); hết TTL coi như offline.
- Provider swap: `InMemoryWorkerRepository` (single-pod) hoặc `RedisWorkerRepository` (multi-pod).
- **Mark disconnected** (soft): worker mất kết nối vẫn còn trong registry một thời gian, chỉ đánh dấu `disconnectedAt` để Zeebe export lookup được.

### 6.9. `usertask/` — User task (BPMN Human Task)

**Vai trò**: Đồng bộ user task từ Zeebe, cho phép admin/operator claim/complete.

**Nghiệp vụ chính**:

- List/get user task.
- Assign / claim / unclaim / complete — có validate state transition.
- Sync từ Zeebe export: cập nhật state, append timeline event.

### 6.10. `identityaccess/` — Identity & Access (đa sub-module)

Đây là module lớn nhất, được chia thành 5 sub-module.

#### `identityaccess/authentication/`

**Vai trò**: Xác thực user (local login + SSO).

**Nghiệp vụ chính**:

- Local login với email/password.
- Refresh token rotation (mỗi lần refresh, token cũ bị revoke, token mới issue). Phát hiện reuse → revoke cả family.
- SSO OIDC flow (authorize + callback) — có placeholder adapter, chưa có impl thật cho discovery/token exchange/ID token verify.
- Brute-force protection: khóa sau 5 lần fail trong 15 phút.
- **Anti-enumeration**: khi email không tồn tại, vẫn gọi `performDummyMatch()` để thời gian phản hồi giống email tồn tại nhưng sai mật khẩu → chống timing attack.
- Refresh token cookie: HttpOnly + Secure + SameSite.
- Cleanup scheduler cho revoked token, login state, refresh token session.

#### `identityaccess/user/`

**Vai trò**: Quản lý user account.

**Nghiệp vụ chính**:

- CRUD user, profile.
- Change my password / admin reset password (show-once temp password).
- Password policy: 8+ ký tự, 1 hoa, 1 số, 1 đặc biệt, không reuse 3 lần gần nhất.
- Disable user — không cho disable self, không cho disable last admin, không cho disable user đang sở hữu process active.
- Replace roles / team scopes.

#### `identityaccess/team/`

**Vai trò**: Quản lý team (đơn vị sở hữu process/service/topic).

**Nghiệp vụ chính**:

- CRUD team.
- **Orphan Guard**: không xóa team nếu còn process/service/topic active.
- High-risk confirmation: reason ≥ 10 ký tự, confirm checkbox, slug confirmation.
- Slugify từ display name (bỏ dấu tiếng Việt).

#### `identityaccess/bootstrap/`

**Vai trò**: Tạo admin đầu tiên khi khởi động app. Idempotent.

#### `identityaccess/lookup/`

**Vai trò**: Cross-module read projection cho user + team. Các module khác dùng để hiển thị tên, không cần biết entity.

### 6.11. `auditlog/` — Audit trail

**Vai trò**: Ghi log mọi action nhạy cảm (config, user change, process deploy...).

**Nghiệp vụ chính**:

- Ghi audit log **append-only**, không bao giờ UPDATE/DELETE.
- **Sanitization**: tự động replace `password`, `secret`, `token` → `[REDACTED]` trước khi lưu JSONB.
- **`@Transactional(REQUIRES_NEW)`**: audit ghi trong transaction riêng, không bị ảnh hưởng nếu business transaction rollback.
- Query, detail, export CSV.

### 6.12. `backgroundjob/` — Async job (bulk operations)

**Vai trò**: Chạy các tác vụ dài (bulk retry 1000 incidents, migrate 500 instances) ở background.

**Nghiệp vụ chính**:

- Tạo job với payload JSONB.
- Claim next job: state machine `QUEUED → RUNNING → COMPLETED/FAILED/CANCELLED`.
- Worker theo `BackgroundJobType` (BULK_RETRY, BULK_TERMINATE, INSTANCE_MIGRATE, REPORT_EXPORT, CONFIG_RESTORE).
- Progress tracking: `processedCount`, `matchedCount`, `affectedCount`.
- Item-level log: từng item trong bulk operation được ghi vào `background_job_items` để export CSV.

### 6.13. `dashboard/` — Metrics & reports

**Vai trò**: Cung cấp metrics cho AdminUI (running instances, open incidents, job throughput, top failing processes).

**Nghiệp vụ chính**:

- Overview: tổng hợp từ nhiều port.
- Report: process performance, service performance.
- Export report: delegate qua background job.

### 6.14. `notification/` — Alert & webhook

**Vai trò**: Alert khi metric vượt ngưỡng, webhook khi có event.

**Nghiệp vụ chính**:

- CRUD alert rule, notification channel.
- CRUD webhook subscription.
- Dispatch webhook: sign payload với HMAC, gọi HTTP, log delivery.

### 6.15. `inboundwebhook/` — Nhận webhook từ bên thứ 3

**Vai trò**: Public endpoint cho bên thứ 3 (PayOS, Stripe, generic) gọi vào để trigger workflow.

**Pipeline 9 bước**:

1. Resolve endpoint theo (endpointId, pathSecret).
2. Check enabled.
3. Check IP allowlist.
4. Check rate limit.
5. Check body size.
6. Verify signature (PayOS / Stripe / generic HMAC-SHA256).
7. Dedup theo SHA-256 body.
8. Map payload theo JSONPath.
9. Trigger action: start process / correlate message / broadcast signal.

**Zero silent failure**: request bị reject ở bất kỳ bước nào vẫn được log vào `webhook_events` với status tương ứng.

### 6.16. `bpmnevent/` — Publish message / broadcast signal

**Vai trò**: API để satellite service publish BPMN message (async callback) hoặc broadcast signal.

### 6.17. `systemconfig/` — System configuration

**Vai trò**: Quản lý config động (Zeebe address, SMTP, v.v.) + quản lý environment.

**Nghiệp vụ chính**:

- Update config với whitelist key.
- Test connection cho config group `infrastructure` (Zeebe topology) trước khi save.
- Config versioning: mỗi lần update, version tăng, previous value được giữ.
- Export / restore config (restore qua background job).
- **EnvironmentResolver**: resolve `X-Environment` header → UUID. Rất quan trọng — mọi controller dùng service này.

### 6.18. `realtime/` — UI realtime hub

**Vai trò**: WebSocket server đẩy sự kiện realtime cho AdminUI.

**Cơ chế**:

- JWT handshake — verify token + resolve environment.
- Topic-based subscription: UI subscribe topic, nhận event thuộc topic đó.
- Topics chính: `worker.status`, `instance.status`, `instance.timeline`, `instance.element.activated`, `instance.element.completed`, `instance.job.completed`, `instance.incident.opened`, `instance.variable.updated`, `background.job`.
- Snapshot khi subscribe: gửi trạng thái hiện tại (ví dụ: danh sách worker đang online).

---

## Phần 7: Luồng end-to-end — Deploy process definition

Đây là luồng phức tạp nhất trong Core.

```
① AdminUI: POST /api/v1/process-definitions/deploy (multipart: file BPMN + JSON request)
   │
   ▼
② ProcessDefinitionController
   │ → environmentResolver.resolve("dev") → environmentId
   │ → actorContext.findCurrentActor() → actorId
   │ → đọc file → bpmnContent
   │ → mapper.toCommand(...) → DeployProcessDefinitionRequest
   │
   ▼
③ ProcessDefinitionDeploymentService.deploy()
   │
   ├─ Bước 1: bpmnValidator.validate(bpmnContent)
   │   → parse XML → check process element, service task có type, sequence flow hợp lệ
   │
   ├─ Bước 2: processDeploymentPolicy.validateParseResult(...)
   │   → throw nếu invalid
   │
   ├─ Bước 3: bpmnParser.parse(bpmnContent)
   │   → ParsedBpmn(bpmnProcessId, processName, serviceTasks)
   │
   ├─ Bước 4: processDeploymentPolicy.validateTopicAssignments(...)
   │   → check topic trong BPMN khớp với topicAssignments trong request
   │
   ├─ Bước 5: processDefinitionRepository.findByEnvironmentAndBpmnProcessId(...)
   │   → nếu có: existingDefinition
   │   → processDeploymentPolicy.validateCrossTeamConflict(...)
   │
   ├─ Bước 6: processDefinitionDeploymentPort.deploy(bpmnContent, fileName)
   │   → gọi WorkflowDeploymentPort.deploy()
   │   → gọi ZeebeClient.newDeployResourceCommand()
   │
   ├─ Bước 7: processDefinitionRepository.save(processDefinition)
   │
   ├─ Bước 8: bpmnHash.sha256(bpmnContent) → hash
   │   ProcessDefinitionVersion.createNew(...) → versionRepository.save(...)
   │
   ├─ Bước 9: processTopicPort.synchronize(...)
   │   → mỗi serviceTask: find or create Topic → lưu ProcessTopicReference
   │
   ├─ Bước 10: serviceTopicGrantPort.grantAll(...)
   │   → mỗi topic: grant cho service được chỉ định trong request
   │
   ├─ Bước 11: audit.deployed(...)
   │
   └─ Return ProcessDefinitionDetailResponse
```

**Tại sao có nhiều bước?** Vì deploy là thao tác:

- Phải validate kỹ (BPMN có thể sai cú pháp, thiếu topic, cross-team conflict).
- Phải sync metadata nhiều bảng (process_definition, version, tags, topic references).
- Phải grant permission cho service.

---

## Phần 8: Luồng end-to-end — Job lifecycle

Đây là luồng "nhịp tim" của hệ thống. Chạy liên tục.

```
① Satellite service khởi động
   │ → dùng platform-sdk-spring
   │ → auto-config: WorkflowPlatformClient
   │ → @JobWorker(topic="payment-process") được phát hiện
   │ → WebSocketJobStream.start() mở WS tới Core
   │
   ▼
② Core: ApiKeyHandshakeInterceptor.beforeHandshake()
   │ → đọc X-Api-Key + X-Environment
   │ → gọi ServiceApiKeyAuthenticationPort.authenticate(apiKey)
   │ → nếu OK: attributes.put("principal", AuthenticatedService)
   │ → upgrade thành WebSocket
   │
   ▼
③ SDK gửi: { type: "register", workerId, topics: ["payment-process"], maxJobsActive: 10, ... }
   │
   ▼
④ Core: WorkerSessionService.register()
   │ → authorization.evaluateTopicGrants(principal, topics)
   │ → tính effective maxJobs = MIN(sdkReported, policyMaxConcurrent)
   │ → tạo WorkerSession, register vào registry
   │ → gửi { type: "registered", sessionId, grantedTopics, rejectedTopics }
   │
   ▼
⑤ SDK gửi: { type: "capacity", availableSlots: 10 }
   │
   ▼
⑥ Core: WorkerStreamCoordinator.onCapacity()
   │ → cập nhật session capacity
   │ → đảm bảo stream cho topic đã mở
   │ → drain pending queue
   │
   ▼
⑦ Core: StreamLifecycleManager (nếu stream chưa mở)
   │ → mở server-side stream tới Zeebe qua JobStreamPort
   │ → Zeebe push job xuống liên tục
   │
   ▼
⑧ Zeebe push job → StreamLifecycleManager.onJob()
   │ → registry.selectForDispatch(topic) → chọn session ít in-flight nhất
   │ → session.tryAcceptJob() (atomic CAS)
   │ → session.send(job message)
   │
   ▼
⑨ SDK: WebSocketJobStream.handleMessage(job)
   │ → JobDispatcher.dispatch(job)
   │ → pool.submit(() -> processOne(job))
   │
   ▼
⑩ SDK: ThreadPoolManager thread chạy handler
   │ → CorrelationContext.set(correlationId)
   │ → invokeHandler(job)
   │ → user handler trả JobResult.complete(Map.of("paidAt", now))
   │ → jobStream.reportComplete(jobKey, vars)
   │
   ▼
⑪ Core: WorkerWebSocketHandler.handleComplete()
   │ → JobGatewayCommandService.complete()
   │ → JobCommandPort.complete(jobKey, vars) → Zeebe
   │ → coordinator.onJobFinished(sessionId, jobKey)
   │ → session.onJobFinished(jobKey) → inFlight--
   │ → trigger drain pending queue
   │
   ▼
⑫ Zeebe: token đi tiếp trong BPMN

Song song — mỗi 30s:
SDK: HeartbeatLoop.tick()
  → gửi { type: "heartbeat", activeJobKeys: [123, 456] }
  → Core: WorkerStreamCoordinator.onHeartbeat()
    → session.onHeartbeat() [update lastHeartbeatAt]
    → workerLifecycle.heartbeat() [persist best-effort]
    → zeebeActiveJobRegistryAdapter.extendDeadlines(workerId, keys)
      → với mỗi key: ZeebeJobTimeoutAdapter.updateJobTimeout(key, 5 phút)
```

---

## Phần 9: Quyết định thiết kế đáng chú ý

### 9.1. Tại sao entity chứa business method?

Invariant của aggregate được validate **ngay trong entity**. Ví dụ `ProcessInstanceEntity.terminate(reason, now)` tự throw nếu state đã ended hoặc reason quá ngắn. Service **không** validate lại. Lợi ích:

1. **Không thể vi phạm invariant** dù service nào gọi.
2. **Test entity độc lập** — không cần Spring context.
3. **Đọc code là hiểu luật** — không phải lùng validation ở 5 nơi.

### 9.2. Tại sao có cả service interface và impl?

Controller và cross-module adapter chỉ biết interface (`XxxCommandService`, `XxxQueryService`). Impl là chi tiết. Cho phép:

1. **Mock dễ** khi test.
2. **Swap implementation** khi cần (caching decorator, shadow mode).
3. **Ranh giới rõ** giữa contract và implementation.

### 9.3. Tại sao không import chéo module?

Hai module business không được import nhau. Giao tiếp qua:

1. Định nghĩa `XxxPort` (interface) trong `integration/` của module gọi.
2. Viết `XxxAdapter` (class) inject service của module bị gọi.
3. Service của module gọi chỉ thấy port, không thấy module kia.

Khi module bị gọi đổi API, chỉ adapter cần sửa — service không biết gì.

### 9.4. Tại sao `AuditLogWriter` dùng `@Transactional(REQUIRES_NEW)`?

Vì audit là **append-only**, không phụ thuộc business transaction. Nếu business transaction rollback (VD: deploy process fail), audit vẫn phải ghi lại "có attempt deploy" để trace.

Nếu để audit trong cùng transaction: khi business rollback, audit cũng rollback → mất dấu vết. `REQUIRES_NEW` tách audit thành transaction riêng.

### 9.5. Tại sao `StreamLifecycleManager` dùng bounded executor riêng?

Code cũ dùng `CompletableFuture.supplyAsync` → mặc định chạy trên `ForkJoinPool.commonPool` (3-16 threads). Khi 500 worker đồng loạt fetch, commonPool bị exhaust → block các tác vụ khác.

`StreamLifecycleManager` dùng `Executors.newSingleThreadScheduledExecutor` với named thread `zeebe-stream-scheduler-N`:

- **Isolated**: không ảnh hưởng tác vụ khác.
- **Named threads**: log dễ debug.
- **Daemon**: shutdown app không bị block.

### 9.6. Tại sao dùng `Instant` thay vì `LocalDateTime`?

Toàn bộ domain dùng `Instant` (UTC). Lý do: multi-region deployment. Business code không cần biết timezone nào, chỉ cần "thời điểm X". Zone info chỉ quan trọng ở tầng presentation.

### 9.7. Tại sao `EnvironmentId` filter ở mọi query?

Đây là nguyên tắc **environment isolation**. Mọi bảng business đều có `environment_id`. Mọi JPA specification đều filter theo. Khi deploy 3 environments (dev/staging/prod) trên cùng DB, dữ liệu không lẫn nhau.

Nếu không filter: bug security cực nặng — dev environment có thể thấy prod data.

### 9.8. Tại sao `JobGateway` chỉ dùng WebSocket, không dùng REST long-poll?

WS dành cho **job lifecycle** — tương tác 2 chiều liên tục (register → capacity → job → complete → capacity → job...). Long-poll qua HTTP phức tạp, tốn connection, không hiệu quả bằng server-side streaming + WebSocket.

Các API không phải streaming (publish message, broadcast signal) vẫn dùng REST.

### 9.9. Tại sao `PendingJobQueue` cần `LockExtender`?

Khi job vào pending queue mà chưa có worker nào rảnh, Zeebe lock vẫn đang đếm ngược. Nếu hết lock mà Core chưa dispatch, Zeebe sẽ redeliver → duplicate processing.

`LockExtender` chạy mỗi 60s, tìm job trong queue sắp hết lock (còn ≤ 2 phút), gọi Zeebe update timeout thêm 5 phút. Nhờ vậy job có thể chờ trong queue lâu mà không bị redeliver.

### 9.10. Tại sao `ActorPrincipal` là record bất biến?

Vì nó được truyền qua nhiều tầng (filter → controller → service → adapter). Nếu mutable, rất dễ bị sửa nhầm. Record bất biến đảm bảo mọi tầng thấy cùng một actor.

### 9.11. Tại sao `HttpAuditRequestMetadataAdapter` dùng `RequestContextHolder`?

Audit log cần IP, user-agent, request-id. Các thông tin này có trong `HttpServletRequest` — nhưng service layer không nên biết servlet API. Giải pháp: adapter đọc từ `RequestContextHolder` (ThreadLocal của Spring), service chỉ thấy `AuditRequestMetadataPort`.

Nhờ vậy, service có thể gọi audit ở background thread (không có request) mà không bị lỗi — adapter trả về metadata rỗng.

### 9.12. Tại sao `JobGateway` tách `JobStreamPort` và `JobCommandPort`?

Hai loại tương tác với Zeebe khác nhau về bản chất:

- **Stream**: long-lived, push từ Zeebe xuống, cần lifecycle management (reconnect, watchdog, buffer).
- **Command**: unary request/response, one-shot.

Tách ra giúp:

- Stream manager chỉ cần biết `JobStreamPort`.
- Command service chỉ cần biết `JobCommandPort`.
- Mỗi port có thể mock riêng khi test.

---

## Phần 10: Bảng tra nhanh — "Tôi cần sửa gì cho X?"

| Muốn thay đổi               | Sửa ở đâu                                                                                             |
| ------------------------------ | --------------------------------------------------------------------------------------------------------- |
| Thêm REST endpoint mới       | `feature/interfaces/rest/XxxController.java` + `mapper/` + `dto/request/` + `dto/response/`       |
| Thêm use case mới            | `service/XxxService.java` + `service/impl/XxxServiceImpl.java` + `dto/request/` + `dto/response/` |
| Thêm business rule            | `policy/XxxPolicy.java` hoặc business method trong `entity/XxxEntity.java`                           |
| Thêm field vào aggregate     | `entity/XxxEntity.java` + `dto/` + `mapper/` + migration SQL                                        |
| Đổi database schema          | Thêm file`Vxx__xxx.sql` trong `resources/db/migration/`                                              |
| Thêm cross-module call        | Tạo`integration/XxxPort.java` + `integration/adapter/XxxAdapter.java`                                |
| Đổi auth (VD: OAuth2)        | `platform/security/`                                                                                    |
| Đổi cache provider           | `platform/cache/config/CacheAdapterConfig.java`                                                         |
| Đổi workflow engine          | `platform/workflowengine/` — thêm implementation mới của `WorkflowEnginePort`                     |
| Đổi background job polling   | `platform/.../worker/` + `@Scheduled`                                                                 |
| Thêm metric vào dashboard    | `dashboard/integration/` + `dashboard/service/impl/`                                                  |
| Thêm UI realtime topic        | `realtime/UiRealtimePublisher.java` + `realtime/session/UiSessionRegistry.java`                       |
| Thêm inbound webhook provider | `inboundwebhook/integration/adapter/XxxSignatureAdapter.java`                                           |

---

## Phần 11: Sơ đồ dependency giữa các module

```
                    PlatformCoreApplication
                            │
                            ▼
              wiring/ApplicationSecurityConfig
                            │
                            ▼
              (JWT filter + API key filter + Anonymous)
                            │
                            ▼
    ┌────────────────────────────────────────────────────────┐
    │                   BUSINESS MODULES                      │
    │                                                         │
    │  processdefinition  processinstance  job  incident      │
    │  jobgateway  integration  worker  topic  usertask       │
    │  identityaccess  auditlog  backgroundjob  dashboard     │
    │  notification  inboundwebhook  bpmnevent  systemconfig  │
    │  realtime                                               │
    │                                                         │
    │  Cross-module: Port + Adapter ở integration/            │
    └────────────────────────────────────────────────────────┘
                        │
    ┌───────────────────┼─────────────────────────────────────┐
    │       PLATFORM INFRASTRUCTURE (shared capabilities)      │
    │                                                         │
    │  cache  lock  ratelimit  time  transaction              │
    │  security  eventing  observability  http                │
    │  reporting  workflowengine  persistence  openapi        │
    └───────────────────┬─────────────────────────────────────┘
                        │
    ┌───────────────────┼─────────────────────────────────────┐
    │          SHARED KERNEL (stable contracts)                │
    │                                                         │
    │  context/  error/  event/  port/  result/  security/    │
    │  valueobject/  web/  workflowengine/                    │
    └─────────────────────────────────────────────────────────┘
```

---

## Phần 12: So sánh Core với SDK/SDK-Spring

| Khía cạnh    | SDK (core)              | SDK-Spring              | Core                               |
| -------------- | ----------------------- | ----------------------- | ---------------------------------- |
| Kích thước  | ~80 files               | ~10 files               | ~2000 files                        |
| Vai trò       | Client library          | Spring adapter          | Backend service                    |
| Chạy ở đâu | Trong satellite service | Trong satellite service | Server riêng                      |
| Domain model   | Có (Job, JobResult)    | Không                  | ~20 bounded contexts               |
| Persistence    | Không                  | Không                  | JPA + PostgreSQL                   |
| REST API       | Không (chỉ gọi)      | Không                  | Có (30+ endpoints)                |
| WebSocket      | Có (client)            | Không trực tiếp      | Có (server cho cả worker và UI) |
| Dependency     | Jackson, SLF4J          | Spring Boot             | Spring Boot + JPA + Flyway + Zeebe |
| Testing        | Unit test thuần        | Integration test        | Unit + Integration + E2E           |
| Deploy         | JAR dependency          | JAR dependency          | Docker container                   |

**Quan hệ**: `platform-sdk` (client) ↔ WebSocket/REST ↔ `platform-core` (server). `platform-sdk-spring` là extension của `platform-sdk` cho Spring Boot.

---

## Phần 13: Tóm tắt một trang

**Core = backend service trung tâm**, chia 3 khối:

1. **Business Modules (~20 bounded contexts)**: mỗi module có cùng bố cục package:

   - `dto/` — Request/response DTO (record bất biến).
   - `entity/` — JPA entity + business method (invariant nằm trong entity).
   - `policy/` — Business rules cross-aggregate.
   - `repository/` + `repository/specification/` — Spring Data + Criteria spec.
   - `mapper/` — Entity ↔ DTO mapping.
   - `integration/` + `integration/adapter/` — Cross-module port + adapter.
   - `service/` + `service/impl/` — Use case interface + implementation.
   - `worker/` — Background worker (nếu có).
   - `XxxController.java` — REST controller ở package root.
2. **Platform Infrastructure**: capability kỹ thuật dùng chung:

   - `cache`, `lock`, `ratelimit`, `time`, `transaction` — có memory/redis impl swap qua config.
   - `security` — JWT, BCrypt, AES-GCM, HMAC, ActorContext adapter.
   - `eventing` — Outbox pattern.
   - `workflowengine` — Zeebe adapter + export ingest sub-package.
   - `persistence` — BaseEntity, JPA auditing.
   - `observability` — Correlation ID, request logging.
   - `http`, `reporting`, `openapi` — tiện ích.
3. **Shared Kernel**: contract ổn định:

   - `error/` — `BusinessException`, `ErrorCode`, `ValidationError`.
   - `port/` — `ClockPort`, `CachePort`, `LockPort`, `EventPublisher`, `OutboxPort`, `UnitOfWorkPort`.
   - `security/` — `ActorPrincipal`, `ActorContextPort`.
   - `event/` — `DomainEvent`, `DomainEventMetadata`.
   - `web/` — `ApiResponse`, `PageResponse`, `GlobalExceptionHandler`.
   - `workflowengine/` — command + port + model + exception cho workflow engine.

**Pattern quan trọng**:

- **Invariant trong entity**: entity tự validate + throw, service không validate lại.
- **Port + Adapter**: cross-module giao tiếp qua interface ở `integration/`.
- **Environment isolation**: mọi query filter theo `environment_id`.
- **Append-only audit**: `@Transactional(REQUIRES_NEW)`, sanitize sensitive fields.
- **Server-side streaming**: Core mở stream tới Zeebe, Zeebe push job xuống, Core dispatch.
- **Backpressure**: pending queue + fail explicit khi queue đầy.

**Luồng chính**:

- **Job lifecycle**: SDK WS ↔ Core `WorkerStreamCoordinator` ↔ Zeebe gRPC stream.
- **Process deploy**: validate BPMN → deploy Zeebe → sync metadata → grant permission.
- **Instance sync**: Zeebe export → `ProcessInstanceZeebeExportAdapter` → shadow DB + timeline + UI realtime.
- **Bulk operation**: `backgroundjob` module với worker poll theo `BackgroundJobType`.
- **Inbound webhook**: public endpoint → verify signature → map payload → trigger workflow.
- **UI realtime**: AdminUI WS ↔ `UiRealtimePublisher` ↔ topic-based broadcast.
