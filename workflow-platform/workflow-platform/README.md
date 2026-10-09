
# Giải thích Platform Core — Từ tổng quan đến chi tiết

## Phần 1: Core là gì và giải quyết bài toán gì?

### 1.1. Vai trò

**Platform Core** là **backend service trung tâm** của toàn hệ thống Workflow Platform. Nó là:

- **Nhạc trưởng (orchestrator)**: điều phối giữa **workflow engine (Zeebe)** và các **dịch vụ vệ tinh (satellite services)**.
- **Nguồn sự thật (source of truth)**: quản lý metadata về quy trình, team, user, service, topic, incident — những thứ Zeebe không biết.
- **Admin backend**: cung cấp REST API cho AdminUI (deploy process, quản lý user, xem audit, xử lý incident...).
- **Shadow DB manager**: đồng bộ dữ liệu runtime từ Zeebe về PostgreSQL để truy vấn nhanh, không cần gọi Zeebe mỗi lần.
- **Job Gateway**: cung cấp kênh WebSocket cho worker SDK nhận job.

### 1.2. Sơ đồ vị trí trong hệ thống

```
┌─────────────────────────────────────────────────────────────┐
│                       AdminUI (frontend)                     │
└────────────────────────┬────────────────────────────────────┘
                         │ REST
                         ▼
┌─────────────────────────────────────────────────────────────┐
│                                                              │
│                    PLATFORM CORE                             │
│                                                              │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐      │
│  │  REST API    │  │  WebSocket   │  │  Scheduler   │      │
│  │  (Admin)     │  │  (Job)       │  │  (Background)│      │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘      │
│         │                 │                 │               │
│         └────────────┬────┴─────────────────┘               │
│                      ▼                                       │
│              ┌───────────────┐                               │
│              │  Bounded      │                               │
│              │  Contexts     │ × 20                          │
│              │  (features)   │                               │
│              └───────┬───────┘                               │
│                      │                                       │
│         ┌────────────┴────────────┐                          │
│         │                         │                          │
│         ▼                         ▼                          │
│  ┌─────────────┐          ┌──────────────┐                  │
│  │ PostgreSQL  │          │    Redis     │                  │
│  │ (JPA)       │          │  (cache/lock)│                  │
│  └─────────────┘          └──────────────┘                  │
│                                                              │
└──────────┬───────────────────────────────┬──────────────────┘
           │ gRPC                          │ HTTP webhook
           ▼                               ▲
    ┌─────────────┐              ┌────────────────────┐
    │   Zeebe     │──exporter───►│  zeebe-webhook-    │
    │  (engine)   │              │  exporter          │
    └─────────────┘              └────────────────────┘
```

### 1.3. Bài toán Core giải quyết

| Vấn đề                                                 | Core giải quyết bằng cách                                             |
| --------------------------------------------------------- | ------------------------------------------------------------------------- |
| Zeebe chỉ biết BPMN, không biết "ai sở hữu process" | Thêm metadata:`process_definitions` với owner team, tags, description |
| Zeebe không có khái niệm "user", "team", "role"       | Identity & Access module                                                  |
| Zeebe không audit được admin actions                  | Audit log append-only                                                     |
| Admin cần xem incident history, retry job                | Shadow DB sync + REST API                                                 |
| Worker SDK cần kênh nhận job realtime                  | WebSocket job gateway                                                     |
| Có nhiều environment (dev/staging/prod)                 | Environment isolation ở mọi tầng                                       |
| Cross-cutting concerns (auth, cache, lock, rate limit)    | Platform module dùng chung                                               |

### 1.4. Nguyên tắc cốt lõi

1. **Domain-Driven Design**: chia thành 20 bounded contexts, mỗi context có domain model riêng.
2. **Hexagonal Architecture (Ports & Adapters)**: domain không biết infrastructure.
3. **Immutable domain model**: Aggregate là immutable, update = copy-on-write.
4. **Environment isolation**: mọi truy vấn DB đều filter theo `environment_id`.
5. **Append-only audit**: audit_logs không bao giờ UPDATE/DELETE.
6. **Fail-fast validation**: domain policy validate ngay, không để lỗi lan ra ngoài.

---

## Phần 2: Kiến trúc tổng quan — 3 tầng lớn

Core được chia thành **3 khối lớn**:

```
┌─────────────────────────────────────────────────────────────┐
│  Tầng 1: BUSINESS MODULES (~18 bounded contexts)            │
│    auditlog, backgroundjob, bpmnevent, dashboard,           │
│    identityaccess, incident, integration, job, jobgateway,  │
│    notification, processdefinition, processinstance,        │
│    systemconfig, topic, usertask, worker                    │
└─────────────────────────────────────────────────────────────┘
                             │ (dùng chung)
                             ▼
┌─────────────────────────────────────────────────────────────┐
│  Tầng 2: PLATFORM INFRASTRUCTURE                            │
│    cache, eventing, http, lock, observability, persistence, │
│    ratelimit, reporting, security, time, transaction,       │
│    workflowengine                                           │
└─────────────────────────────────────────────────────────────┘
                             │ (dùng chung)
                             ▼
┌─────────────────────────────────────────────────────────────┐
│  Tầng 3: SHARED KERNEL                                      │
│    application/ (context, error, port, result, security)    │
│    domain/ (event, model, valueobject)                      │
│    interfaces/ (rest exception, response)                   │
└─────────────────────────────────────────────────────────────┘
```

**Quy tắc phụ thuộc**:

- **Business modules** được import `platform/`, `shared/`. **Không** import business module khác trực tiếp — phải qua **Port + Adapter** ở infrastructure.
- **Platform infrastructure** được import `shared/`. **Không** import business module.
- **Shared kernel** không import gì cả — đây là "hạt nhân" ổn định.

**Lý do tách 3 tầng**: Business module có thể được tái cấu trúc, tách ra microservice, hoặc thay thế. Platform infrastructure là các capability kỹ thuật có thể swap provider (Redis ↔ in-memory cache). Shared kernel là contract chung không đổi.

---

## Phần 3: Pattern chuẩn của mỗi Business Module

Mọi business module **đều tuân thủ cấu trúc 5 layer** giống nhau. Đây là điểm mạnh nhất của Core — developer chỉ cần học 1 lần, áp dụng cho 20 modules.

```
feature-module/
│
├── application/              ← USE CASES (Orchestration)
│   ├── command/              Input DTOs (record bất biến)
│   ├── query/                Query DTOs (cho read side)
│   ├── result/               Output View Models
│   ├── mapper/               Domain → View
│   ├── usecase/              Handler implementations
│   └── port/
│       ├── in/               Inbound ports (UseCase interfaces)
│       └── out/              Outbound ports (Repository interfaces)
│
├── domain/                   ← BUSINESS LOGIC (Pure Java)
│   ├── model/                Aggregate Root, Entity
│   ├── valueobject/          VO bất biến (record)
│   ├── event/                Domain events
│   └── policy/               Business rules (validation)
│
├── infrastructure/           ← IMPLEMENTATION
│   ├── persistence/
│   │   ├── entity/           JPA entities
│   │   ├── repository/       Spring Data repositories
│   │   ├── mapper/           Domain ↔ JPA
│   │   ├── adapter/          Port implementations
│   │   └── specification/    JPA Criteria specs
│   ├── integration/          Cross-module adapters
│   ├── transaction/          @Transactional decorators
│   └── ...                   Cache/Audit/Zeebe adapters
│
├── interfaces/               ← REST API
│   └── rest/
│       ├── request/          HTTP request DTOs
│       ├── response/         HTTP response DTOs
│       ├── mapper/           View ↔ Response
│       └── XxxController.java
│
└── wiring/                   ← SPRING CONFIG
    ├── XxxUseCaseConfig.java    @Bean cho handlers
    ├── XxxPersistenceConfig.java @Bean cho adapters
    ├── XxxRestConfig.java        @Bean cho mappers
    └── XxxTransactionConfig.java @Bean cho @Transactional wrappers
```

### 3.1. Tại sao có cả `usecase/` (Handler) lẫn `wiring/` (Config)?

**Handler** = logic thuần, không có annotation `@Service`:

```java
// application/usecase/CreateUserHandler.java
public final class CreateUserHandler implements CreateUserUseCase {
    private final UserAccountRepositoryPort accounts;
    private final UserRoleRepositoryPort roles;
    // constructor, no @Autowired

    @Override
    public UserDetailView execute(CreateUserCommand cmd) { ... }
}
```

**Config** = khởi tạo Handler như một Spring bean:

```java
// wiring/UserTransactionConfig.java
@Configuration
public class UserTransactionConfig {
    @Bean
    public CreateUserUseCase createUserUseCase(...) {
        return new TransactionalCreateUserUseCase(
            new CreateUserHandler(...)  // bọc bởi decorator
        );
    }
}
```

**Lợi ích**:

1. Handler không phụ thuộc Spring — có thể test bằng `new`.
2. Dễ chèn decorator: bọc `TransactionalCreateUserUseCase` quanh `CreateUserHandler`.
3. Có thể swap implementation dựa trên profile (không cần `@Profile` phức tạp).

### 3.2. Tại sao cần `Transactional` decorator?

`Handler` không nên có `@Transactional` — vì đó là **concern của infrastructure**, không phải business. Decorator tách biệt:

```java
// infrastructure/transaction/TransactionalCreateUserUseCase.java
public class TransactionalCreateUserUseCase implements CreateUserUseCase {
    private final CreateUserUseCase delegate;

    @Override
    @Transactional
    public UserDetailView execute(CreateUserCommand command) {
        return delegate.execute(command);
    }
}
```

Kết quả: business logic sạch, transaction boundary rõ ràng ở tầng ngoài.

---

## Phần 4: Chi tiết tầng Shared Kernel

Đây là nơi chứa những thứ **mọi module đều dùng**.

### 4.1. `shared/application/`

| Thư mục           | Chứa                                                                                                                                      |
| ------------------- | ------------------------------------------------------------------------------------------------------------------------------------------ |
| `error/`          | `ErrorCode` (enum), `BusinessException`, `ApplicationError`, `ValidationError`                                                     |
| `port/out/`       | `ClockPort`, `CachePort`, `LockPort`, `RateLimitPort`, `EventPublisher`, `OutboxPort`, `IdGeneratorPort`, `UnitOfWorkPort` |
| `result/`         | `RateLimitDecision`                                                                                                                      |
| `security/`       | `ActorContextPort`, `ActorPrincipal`, `ActorType`, `ScopedPrincipal`                                                               |
| `context/`        | `CorrelationContextPort`, `EnvironmentContextPort`                                                                                     |
| `workflowengine/` | `WorkflowEnginePort`, `WorkflowDeploymentPort`, commands (`DeployWorkflowCommand`, `StartWorkflowCommand`, ...)                    |

**Điểm quan trọng**: `ActorPrincipal` là **record** mô tả người thực hiện hành động:

```java
public record ActorPrincipal(
    ActorType actorType,      // USER / SERVICE / SYSTEM
    UUID actorId,
    String email,
    UUID environmentId,       // bắt buộc cho SERVICE
    Set<String> roles,
    Set<UUID> teamScopeIds
) implements ScopedPrincipal { ... }
```

Có 3 static factory: `ActorPrincipal.user(...)`, `ActorPrincipal.service(...)`, `ActorPrincipal.system()`. Chính nhờ record này mà **mọi module** đều có thể hỏi "Ai đang thực hiện?" mà không cần biết chi tiết Spring Security.

### 4.2. `shared/domain/`

| Thư mục        | Chứa                                                                                            |
| ---------------- | ------------------------------------------------------------------------------------------------ |
| `event/`       | `DomainEvent` (marker interface), `DomainEventMetadata`, `DomainEventId`                   |
| `model/`       | `DomainResult<A>` (aggregate + events), `EntityId`                                           |
| `valueobject/` | `EnvironmentId`, `PageNumber`, `PageSize`, `Reason`, `SortDirection`, `Confirmation` |

**`DomainResult<A>`** là pattern quan trọng:

```java
public record DomainResult<A>(A state, List<DomainEvent> events) {
    public <B> DomainResult<B> andThen(Function<? super A, DomainResult<B>> f) { ... }
}
```

Tại sao cần? Vì Aggregate là **immutable**. Khi bạn gọi `job.start(now)`, không có mutation — nó trả về **state mới** + **event**. Application layer có thể chọn publish event qua Outbox:

```java
DomainResult<BackgroundJob> result = job.start(now);
repository.save(result.state());
result.events().forEach(outbox::append);
```

### 4.3. `shared/interfaces/rest/`

| File                                                       | Vai trò                                                         |
| ---------------------------------------------------------- | ---------------------------------------------------------------- |
| `exception/GlobalExceptionHandler.java`                  | `@RestControllerAdvice` bắt mọi exception → response chuẩn |
| `exception/ErrorHttpStatusMapper.java`                   | Map`ErrorCode` → HTTP status                                  |
| `exception/RestErrorResponseFactory.java`                | Tạo response body chuẩn                                        |
| `response/ApiResponse<T>`                                | Envelope response chuẩn                                         |
| `response/PageResponse<T>`                               | Envelope cho pagination                                          |
| `response/ErrorDetail`, `ResponseMeta`, `Pagination` | Các phần con                                                   |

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

Cung cấp `ClockPort` — abstraction cho `Instant.now()`. Mọi module dùng port này để testable:

```java
public interface ClockPort {
    Instant now();
}
```

`SystemClockAdapter` là impl production. Test có thể inject `ClockPort` giả.

### 5.5. `platform/transaction/`

Cung cấp `UnitOfWorkPort` — abstraction cho transaction boundary.

```java
public interface UnitOfWorkPort {
    <T> T execute(Supplier<T> work);
    void execute(Runnable work);
}
```

`SpringUnitOfWorkAdapter` wraps `TransactionTemplate`. Business module không cần biết Spring transaction.

### 5.6. `platform/security/`

Cung cấp:

- `JwtService` — issue/parse JWT.
- `SecurityConfig` — Spring Security config (filter chain, password encoder).
- `SecurityContextActorWriter` — ghi `ActorPrincipal` vào `SecurityContextHolder`.
- `SpringSecurityActorContextAdapter` — đọc `ActorPrincipal` từ context.
- `ScopeGuard` — kiểm tra quyền truy cập resource.
- `EncryptionService`, `HmacSigner`, `SecureTokenGenerator` — crypto utilities.

**Điểm tinh tế**: Adapter `SpringSecurityActorContextAdapter` implements `ActorContextPort` (thuộc shared kernel). Nhờ đó, business module có thể inject `ActorContextPort` mà **không cần biết Spring Security**:

```java
// Trong AuditLog module
public final class CurrentAuditActorAdapter implements CurrentAuditActorPort {
    private final ActorContextPort actorContext;  // shared port

    @Override
    public AuditActor currentActor() {
        return actorContext.findCurrentActor()
            .map(this::toAuditActor)
            .orElseGet(AuditActor::system);
    }
}
```

### 5.7. `platform/persistence/`

- `BaseEntity` — base class cho JPA entities (`id`, `createdAt`, `updatedAt` với `@CreatedDate`, `@LastModifiedDate`).
- `JpaAuditingConfig` — `@EnableJpaAuditing`.
- `UuidIdGeneratorAdapter` — implements `IdGeneratorPort`.

### 5.8. `platform/observability/`

- `CorrelationIdFilter` — Servlet filter đọc `X-Correlation-Id` từ header (hoặc sinh UUID).
- `CorrelationIdContext` — `ThreadLocal<String>` cho correlation ID.
- `RequestLoggingFilter` — log mọi request với `correlationId`.
- `ObservabilityLoggingConfig` — register các filter.

### 5.9. `platform/eventing/`

Outbox pattern cho domain events.

- `OutboxEventJpaEntity` — bảng `domain_event_outbox` với `status: PENDING|PUBLISHED|DEAD_LETTER`.
- `JpaOutboxAdapter` — implements `OutboxPort`.
- `OutboxRelay` — worker đọc PENDING, publish, update status.
- `SpringEventPublisherAdapter` — publish event qua `ApplicationEventPublisher`.

**Tại sao cần Outbox?** Domain event phải được publish **cùng transaction** với state change. Nếu publish trực tiếp mà transaction rollback, event đã đi mất. Outbox lưu event vào DB trong cùng transaction, worker riêng đọc và publish sau.

### 5.10. `platform/workflowengine/`

Adapter cho Zeebe.

- `WorkflowEnginePort` — abstraction cho workflow engine (descriptor + capabilities).
- `WorkflowDeploymentPort`, `WorkflowInstanceCommandPort`, `WorkflowVariablePort`, `WorkflowMessagePort` — các port chia nhỏ.
- `ZeebeWorkflowEngineAdapter`, `ZeebeWorkflowDeploymentAdapter`, `ZeebeWorkflowInstanceAdapter`, ... — implementations.
- `ZeebeExceptionTranslator` — chuyển Zeebe exceptions thành `WorkflowCommandRejectedException`, `WorkflowEngineUnavailableException`, ...
- `ZeebeClientConfiguration` — `ZeebeClient` bean.
- `export/` — sub-package cho Zeebe Exporter ingest.

**Zeebe Exporter sub-package** là phần phức tạp nhất:

```
platform/workflowengine/zeebe/export/
├── application/
│   ├── command/         IngestZeebeRecordBatchCommand, ProcessZeebeExportedRecordCommand
│   ├── port/in/         IngestZeebeRecordBatchUseCase, ProcessZeebeExportedRecordUseCase
│   ├── port/out/        ZeebeExportQueuePort, ZeebeExportDispatcherPort, ZeebeExportDedupPort, ...
│   ├── usecase/         IngestZeebeRecordBatchHandler, ProcessZeebeExportedRecordHandler
│   └── view/            ZeebeIngestReceiptView
├── domain/
│   ├── model/           ZeebeExportedRecord, ZeebeExportedRecordBatch, ZeebeDispatchResult
│   ├── valueobject/     ZeebeIntent, ZeebeRecordType, ZeebeValueType, ZeebeRecordKey, ...
│   └── policy/          ZeebeExportDedupPolicy, ZeebeExportRecordTypePolicy
├── infrastructure/
│   ├── deadletter/      LogZeebeExportDeadLetterAdapter
│   ├── dispatcher/      ZeebeValueTypeDispatcher, ZeebeExportRecordHandlerRegistry, ...
│   ├── queue/           InMemoryZeebeExportQueueAdapter
│   ├── security/        HmacZeebeExportSignatureAdapter
│   └── worker/          ZeebeExportRecordWorker
├── interfaces/rest/     ZeebeExportIngestController (POST /api/v1/ingest)
└── wiring/              ZeebeExportXxxConfig
```

**Luồng hoạt động**:

```
zeebe-webhook-exporter ──HTTP──► /api/v1/ingest (Core)
                                    │
                                    ▼
                          IngestZeebeRecordBatchHandler
                                    │ verify HMAC signature
                                    │ parse JSON array
                                    │ filter valueType (chỉ giữ PROCESS_INSTANCE, VARIABLE, JOB, INCIDENT, USER_TASK)
                                    │ enqueue
                                    ▼
                          ZeebeExportQueue (in-memory)
                                    │
                                    ▼
                          ZeebeExportRecordWorker (background thread)
                                    │ dequeue
                                    │ ProcessZeebeExportedRecordHandler
                                    │ dedup check
                                    │ dispatch theo valueType
                                    ▼
                          ZeebeExportRecordHandler (mỗi module implement)
                                    │ VD: ProcessInstanceZeebeExportAdapter
                                    │     JobZeebeExportAdapter
                                    │     IncidentZeebeExportAdapter
                                    │     UserTaskZeebeExportAdapter
                                    ▼
                          Update shadow DB + append timeline events
```

---

## Phần 6: Chi tiết các Business Module

Có 18 business module. Đi theo thứ tự "từ gần Zeebe đến xa" để dễ hiểu.

### 6.1. `processdefinition/` — Metadata quy trình

**Vai trò**: Quản lý metadata về BPMN process definition. Zeebe chỉ biết BPMN XML; module này thêm:

- Owner team (ai chịu trách nhiệm?)
- Tags (phân loại)
- Description
- Version history
- Status (active/suspended/archived)
- Owner

**Files chính**:

- `domain/model/ProcessDefinition.java` — Aggregate Root.
- `domain/model/ProcessDefinitionVersion.java` — lịch sử các phiên bản.
- `domain/policy/ProcessDeploymentPolicy.java` — validate khi deploy.
- `domain/policy/ProcessArchivePolicy.java` — validate khi archive.
- `application/usecase/DeployProcessDefinitionHandler.java` — luồng deploy (phức tạp nhất).
- `application/usecase/ListProcessDefinitionsHandler.java` — list có pagination + filter.

**Luồng deploy** (rất phức tạp, 11 bước):

```
① Validate BPMN XML (schema, service task phải có topic, sequence flow hợp lệ, FEEL syntax)
② Parse BPMN → extract bpmnProcessId, serviceTasks
③ Validate topic assignments khớp chính xác với serviceTasks trong BPMN
④ Kiểm tra cross-team conflict (nếu process đã tồn tại và owner khác)
⑤ Deploy lên Zeebe → nhận deploymentKey, processDefinitionKey
⑥ Lưu ProcessDefinition (nếu mới) hoặc bump version
⑦ Lưu ProcessDefinitionVersion (bpmnContent, hash, deploySource)
⑧ Sync topics: đảm bảo mỗi topic trong BPMN có row trong bảng topics
⑨ Grant permissions: service nào được xử lý topic nào
⑩ Audit log
⑪ Trả về detail view
```

### 6.2. `processinstance/` — Runtime instance (shadow DB)

**Vai trò**: Đồng bộ trạng thái process instance từ Zeebe về PostgreSQL. Admin cần xem instance nào đang chạy, variable gì, element nào active — Zeebe không hỗ trợ query nhanh cho việc này.

**Files chính**:

- `domain/model/ProcessInstance.java` — Aggregate Root.
- `domain/model/ProcessInstanceElement.java` — element instance (mỗi lần vào element).
- `domain/model/ProcessInstanceVariable.java` — biến hiện tại.
- `domain/policy/ProcessInstanceStateTransitionPolicy.java` — validate transition (running → suspended → resumed → terminated).
- `application/usecase/StartProcessInstanceHandler.java` — start instance (gọi Zeebe + lưu shadow).
- `application/usecase/SyncProcessInstanceRecordHandler.java` — nhận từ Zeebe export, sync shadow.
- `application/usecase/SyncProcessInstanceElementRecordHandler.java` — sync element.
- `application/usecase/SyncProcessInstanceVariableRecordHandler.java` — sync variable.
- `application/usecase/MoveProcessInstanceTokenHandler.java` — di chuyển token (thao tác nguy hiểm).
- `application/usecase/UpdateProcessInstanceVariableHandler.java` — override variable.

**Điểm quan trọng**: `SyncXxxHandler` được gọi bởi **Zeebe Exporter** khi record đến, **không phải** từ REST.

### 6.3. `job/` — Shadow của Zeebe jobs

**Vai trò**: Đồng bộ job state từ Zeebe. Admin cần query "job nào đang locked bởi service nào".

**Files chính**:

- `domain/model/Job.java` — record với 20+ field.
- `application/usecase/ListJobsHandler.java` — list với filter (status, topic, process, service).
- `infrastructure/zeebeexport/JobZeebeExportAdapter.java` — sync từ Zeebe export.
- `infrastructure/persistence/specification/JobJpaSpecification.java` — Criteria API cho filter động.

### 6.4. `incident/` — Xử lý sự cố

**Vai trò**: Admin xử lý incident (job failed quá số retry, hoặc error từ service).

**Files chính**:

- `domain/model/Incident.java` — Aggregate với `status: OPEN|RETRYING|RESOLVED`.
- `domain/policy/IncidentResolvePolicy.java` — validate note khi resolve.
- `domain/policy/IncidentRetryPolicy.java` — validate khi retry.
- `application/usecase/RetryIncidentHandler.java` — gọi `ZeebeIncidentCommandPort` + update state.
- `application/usecase/ResolveIncidentHandler.java`.
- `application/usecase/BulkRetryIncidentHandler.java` — retry nhiều incident (async qua background job nếu > 100).

### 6.5. `jobgateway/` — WebSocket gateway cho worker SDK

**Vai trò**: Đây là module **đã được refactor** để bỏ HTTP long-poll, chỉ giữ WebSocket.

**Files chính**:

- `application/port/out/JobCommandPort.java` — interface gọi Zeebe (`fetch`, `complete`, `fail`, `throwBpmnError`).
- `application/port/out/WorkerLifecyclePort.java` — register/heartbeat worker.
- `application/port/out/ServiceWorkerAuthorizationPort.java` — check topic permission.
- `application/port/out/ActiveJobRegistryPort.java` — extend deadline.
- `application/port/out/JobTimeoutPort.java` — update timeout.
- `application/ws/FetchCoordinator.java` — orchestrate fetch khi worker báo capacity.
- `application/ws/WorkerSession.java` — state của 1 worker (session, capacity, active jobs).
- `application/ws/WorkerSessionRegistry.java` — concurrent registry các session.
- `application/ws/message/WsMessages.java` — POJO cho tất cả WS message.
- `infrastructure/platform/ZeebeJobCommandAdapter.java` — gọi Zeebe gRPC.
- `infrastructure/platform/ZeebeJobTimeoutAdapter.java` — `newUpdateTimeoutCommand`.
- `infrastructure/platform/ZeebeActiveJobRegistryAdapter.java` — extend deadline thật.
- `infrastructure/integration/IntegrationServiceCredentialAuthenticationAdapter.java` — xác thực API key.
- `infrastructure/integration/IntegrationServiceWorkerAuthorizationAdapter.java` — evaluate topic grants.
- `infrastructure/worker/WorkerLifecycleAdapter.java` — gọi `worker` module.
- `interfaces/ws/WorkerWebSocketHandler.java` — Spring WS handler.
- `interfaces/ws/WorkerWebSocketConfig.java` — register endpoint `/api/v1/sdk/workers/ws`.
- `infrastructure/ws/ApiKeyHandshakeInterceptor.java` — xác thực API key lúc handshake.

**Luồng happy path** (đã giải thích chi tiết ở phần SDK):

```
Worker mở WS → gửi register → Core trả registered
  → Worker gửi capacity → FetchCoordinator gọi Zeebe → push job
  → Worker gửi complete/fail → Core gọi Zeebe
  → Worker gửi heartbeat → Core extend deadline
```

**Điểm tinh tế**:

- **`FetchCoordinator` dùng bounded ExecutorService** (không dùng `ForkJoinPool.commonPool`) — tránh exhaust.
- **Không long-poll ở Zeebe** — `LongPollTimeout.of(0)`. Core push job ngay khi có.
- **Backpressure**: `WorkerSession.requestableSlots() = reportedCapacity - inFlight`. Core chỉ fetch khi > 0.

### 6.6. `topic/` — Job type registry

**Vai trò**: "Topic" trong hệ thống = Zeebe job type. Module này quản lý config retry policy cho từng topic.

**Files chính**:

- `domain/model/Topic.java`, `domain/model/TopicConfig.java`.
- `domain/valueobject/MaxRetryCount.java` — retry count (0-100).
- `domain/valueobject/RetryBackoffMillis.java` — backoff (0-86400000ms).
- `application/usecase/UpdateTopicConfigHandler.java`.

### 6.7. `integration/` — Quản lý satellite service

**Vai trò**: Đăng ký service vệ tinh, cấp API key, quản lý permission.

**Files chính**:

- `domain/model/Service.java` — Aggregate cho service.
- `domain/model/ServiceCredential.java` — API key (store reference, không store secret).
- `domain/model/ServiceTopicPermission.java` — service nào được xử lý topic nào.
- `domain/model/ServiceProcessPermission.java` — service nào được start process nào.
- `application/usecase/RegisterServiceHandler.java`.
- `application/usecase/GenerateServiceCredentialHandler.java` — sinh API key (show-once).
- `infrastructure/security/apikey/ApiKeyHashAdapter.java` — hash SHA-256.
- `infrastructure/secretstore/LocalSecretStoreAdapter.java` — lưu secret encrypted.
- `infrastructure/security/apikey/ApiKeyRequestAuthenticationResolver.java` — verify API key từ `X-Api-Key` header.

### 6.8. `worker/` — Worker registry

**Vai trò**: Registry các worker đang active (cho AdminUI xem "worker nào online").

**Files chính**:

- `domain/model/Worker.java` — record với workerId, serviceId, grantedTopics, lastHeartbeat.
- `domain/valueobject/WorkerLeaseTtl.java` — TTL (mặc định 60s).
- `application/usecase/RegisterWorkerHandler.java`.
- `application/usecase/RefreshWorkerHeartbeatHandler.java`.
- `infrastructure/registry/RedisWorkerRegistryAdapter.java` — dùng Redis cho multi-pod.
- `infrastructure/registry/InMemoryWorkerRegistryAdapter.java` — single-pod.

**Điểm tinh tế**: Worker có TTL. Nếu không heartbeat trong 60s, coi như offline.

### 6.9. `usertask/` — User task (BPMN Human Task)

**Vai trò**: Đồng bộ user task từ Zeebe, cho phép admin/operator claim/complete.

**Files chính**:

- `domain/model/UserTask.java` — record với state, assignee, candidateGroups, variables.
- `application/usecase/AssignUserTaskHandler.java`.
- `application/usecase/ClaimUserTaskHandler.java`.
- `application/usecase/CompleteUserTaskHandler.java`.
- `infrastructure/zeebe/ZeebeUserTaskCommandAdapter.java` — gọi Zeebe.

### 6.10. `identityaccess/` — Identity & Access (đa sub-module)

Đây là module lớn nhất, được chia thành 5 sub-module.

#### `identityaccess/authentication/`

**Vai trò**: Xác thực user (local login + SSO).

**Files chính**:

- `application/usecase/LocalLoginHandler.java` — login với email/password.
- `application/usecase/RefreshAuthenticationSessionHandler.java` — refresh token.
- `application/usecase/CompleteSsoCallbackHandler.java` — SSO OIDC flow.
- `domain/policy/BruteForceProtectionPolicy.java` — khóa sau 5 lần fail trong 15 phút.
- `domain/policy/LocalLoginPolicy.java` — anti-enumeration (cùng error message).
- `infrastructure/security/jwt/JwtAuthenticationTokenIssuerAdapter.java` — sinh JWT.
- `infrastructure/security/password/BCryptAuthenticationCredentialAdapter.java` — BCrypt match.
- `infrastructure/security/token/SecureRefreshTokenGeneratorAdapter.java` — sinh refresh token random 48 bytes.
- `infrastructure/web/cookie/RefreshTokenCookieFactory.java` — set cookie HttpOnly+Secure+SameSite.
- `infrastructure/web/security/JwtAuthenticationFilter.java` — filter đọc JWT từ header.

**Điểm tinh tế**:

- **Anti-enumeration**: khi email không tồn tại, vẫn gọi `performDummyMatch()` để thời gian phản hồi giống email tồn tại nhưng sai mật khẩu → chống timing attack.
- **Refresh token rotation**: mỗi lần refresh, token cũ bị revoke, token mới được issue. Nếu phát hiện dùng lại token đã rotate → revoke cả family (reuse detection).
- **`TransactionalLocalLoginUseCase`** dùng `@Transactional(noRollbackFor = BusinessException.class)` — không rollback khi login fail, để counter + audit vẫn được lưu.

#### `identityaccess/user/`

**Vai trò**: Quản lý user account.

**Files chính**:

- `application/usecase/CreateUserHandler.java`.
- `application/usecase/ChangeMyPasswordHandler.java` — self-service change password.
- `application/usecase/AdminResetUserPasswordHandler.java` — admin force reset (show-once temp password).
- `domain/policy/UserPasswordPolicy.java` — password phải có 8+ ký tự, 1 hoa, 1 số, 1 đặc biệt, không reuse 3 lần gần nhất.
- `domain/policy/UserDisablePolicy.java` — không disable self, không disable last admin.

#### `identityaccess/team/`

**Vai trò**: Quản lý team (đơn vị sở hữu process/service/topic).

**Files chính**:

- `application/usecase/CreateTeamHandler.java`.
- `application/usecase/DeleteTeamHandler.java` — có Orphan Guard (không xóa nếu còn process/service).
- `domain/policy/TeamDeletePolicy.java` — high-risk confirmation (reason >= 10 ký tự, confirm checkbox, slug confirmation).
- `domain/policy/TeamSlugPolicy.java` — generate slug từ display name (bỏ dấu tiếng Việt).

#### `identityaccess/bootstrap/`

**Vai trò**: Tạo admin đầu tiên khi khởi động app.

**Files chính**:

- `infrastructure/AdminInitializer.java` — `CommandLineRunner` chạy khi app start.
- `application/usecase/BootstrapAdministratorUseCaseImpl.java` — idempotent (không tạo trùng).

#### `identityaccess/lookup/`

**Vai trò**: Cross-module lookup (module khác cần resolve team name, user name).

**Files chính**:

- `application/usecase/IdentityLookupUseCaseImpl.java`.
- `application/usecase/TeamLookupUseCaseImpl.java`.

### 6.11. `auditlog/` — Audit trail

**Vai trò**: Ghi log mọi action nhạy cảm (config, user change, process deploy...).

**Files chính**:

- `domain/model/AuditLog.java` — immutable aggregate.
- `domain/valueobject/AuditSnapshot.java` — sanitize sensitive fields (password, secret, token) trước khi lưu JSONB.
- `domain/policy/AuditLogAppendOnlyPolicy.java` — validate append-only.
- `infrastructure/writer/AuditLogWriterImpl.java` — service trung tâm, `@Transactional(REQUIRES_NEW)` để audit không bị rollback theo business transaction.
- `application/usecase/ExportAuditLogsHandler.java` — export CSV.
- `infrastructure/request/HttpAuditRequestMetadataAdapter.java` — đọc IP, userAgent từ HTTP request.

**Điểm tinh tế**:

- **Sanitization**: `AuditSnapshot.sanitizeMap()` tự động replace `password`, `secret`, `token` → `[REDACTED]`.
- **REQUIRES_NEW**: audit ghi trong transaction riêng, không bị ảnh hưởng nếu business transaction rollback.

### 6.12. `backgroundjob/` — Async job (bulk operations)

**Vai trò**: Chạy các tác vụ dài (bulk retry 1000 incidents, migrate 500 instances) ở background.

**Files chính**:

- `domain/model/BackgroundJob.java` — Aggregate với state machine.
- `domain/valueobject/BackgroundJobType.java` — enum `BULK_RETRY`, `BULK_TERMINATE`, `INSTANCE_MIGRATE`, `REPORT_EXPORT`, `CONFIG_RESTORE`.
- `domain/valueobject/BackgroundJobStatus.java` — `QUEUED`, `RUNNING`, `COMPLETED`, `FAILED`, `CANCELLED`.
- `infrastructure/worker/BulkRetryWorker.java` — poll job type BULK_RETRY, gọi `IncidentBulkRetryExecutorPort`.
- `infrastructure/worker/BulkTerminateWorker.java`, `InstanceMigrateWorker`, `ReportExportWorker`, `ConfigRestoreWorker`.
- `infrastructure/persistence/adapter/JpaBackgroundJobRepositoryAdapter.java` — `claimNextQueued` cho worker.

**Điểm tinh tế**:

- **`claimNextQueued`**: không chỉ SELECT mà còn UPDATE status = RUNNING trong cùng transaction → không có race giữa nhiều pod.
- **Progress tracking**: `processedCount`, `matchedCount`, `affectedCount` — dùng cho progress bar.
- **Worker Dispatcher**: `BackgroundJobWorkerDispatcher.pollAll()` gọi tất cả worker mỗi 5s.

### 6.13. `dashboard/` — Metrics & reports

**Vai trò**: Cung cấp metrics cho AdminUI (running instances, open incidents, job throughput, top failing processes).

**Files chính**:

- `application/usecase/GetDashboardOverviewHandler.java` — tổng hợp metrics từ nhiều port.
- `application/usecase/CachedGetDashboardOverviewUseCase.java` — cache-aside decorator (TTL 8s).
- `application/usecase/ExportReportHandler.java` — export báo cáo (delegate qua background job).
- `domain/valueobject/DashboardMetricCount.java`, `JobThroughputPerMinute`, `SuccessRate`, `DurationMillis`.
- `infrastructure/metrics/JpaDashboardIncidentMetricsAdapter.java`, `JpaDashboardJobMetricsAdapter`, ...
- `infrastructure/cache/DashboardQueryCacheAdapter.java` — cache key `dashboard:v1:overview:environment:<id>`.

### 6.14. `notification/` — Alert & webhook

**Vai trò**: Alert khi metric vượt ngưỡng, webhook khi có event.

**Files chính**:

- `domain/model/AlertRule.java`, `NotificationChannel.java`, `WebhookSubscription.java`, `WebhookDeliveryLog.java`.
- `domain/valueobject/AlertMetricType.java`, `AlertComparisonOperator.java`, `AlertThreshold.java`, `AlertWindow.java`.
- `application/usecase/CreateAlertRuleHandler.java`.
- `application/usecase/DispatchWebhookEventHandler.java` — sign payload với HMAC, gọi HTTP.
- `infrastructure/http/HttpWebhookDeliveryAdapter.java` — gọi webhook URL.

### 6.15. `systemconfig/` — System configuration

**Vai trò**: Quản lý config động (Zeebe address, SMTP, v.v.).

**Files chính**:

- `domain/model/SystemConfiguration.java` — config với versioning.
- `domain/policy/SystemConfigPolicy.java` — whitelist config keys.
- `application/port/in/EnvironmentResolver.java` — **rất quan trọng** — resolve `X-Environment` header → UUID.
- `application/usecase/UpdateSystemConfigHandler.java`.
- `application/usecase/ExportSystemConfigHandler.java` — export config cho backup.
- `application/usecase/RestoreSystemConfigHandler.java` — restore từ backup.
- `domain/valueobject/QualifiedConfigKey.java` — format `group.key`.

**Điểm tinh tế**:

- **Whitelist**: chỉ config key trong `SystemConfigPolicy.WHITELIST` mới được update.
- **Test connection**: config group `infrastructure` bắt buộc test connection (Zeebe topology) trước khi save.
- **Config versioning**: mỗi lần update, version tăng, previous value được giữ.

### 6.16. `bpmnevent/` — Publish message / broadcast signal

**Vai trò**: API để satellite service publish BPMN message (async callback) hoặc broadcast signal.

**Files chính**:

- `application/usecase/PublishMessageHandler.java` — gọi `WorkflowMessagePort.publish()`.
- `application/usecase/BroadcastSignalHandler.java` — gọi `WorkflowMessagePort.broadcast()`.
- `domain/valueobject/MessageName`, `CorrelationKey`, `MessageId`, `MessageTtl`, `SignalName`.

### 6.17. `PlatformCoreApplication.java`

Entry point — `@SpringBootApplication` + `@EnableScheduling`.

**Điểm tinh tế**: Không có `@EnableAsync` (dù import). Vì Core không dùng `@Async` — mọi background job đều qua scheduler riêng hoặc thread pool tự quản lý.

---

## Phần 7: Luồng end-to-end — Deploy process definition

Đây là luồng phức tạp nhất trong Core. Đi theo từ khi AdminUI gửi request.

```
① AdminUI: POST /api/v1/process-definitions/deploy (multipart: file BPMN + JSON request)
   │
   ▼
② ProcessDefinitionController.deploy()
   │ → environmentResolver.resolve("dev") → environmentId
   │ → actorContext.findCurrentActor() → actorId
   │ → đọc file → bpmnContent
   │ → mapper.toCommand(...) → DeployProcessDefinitionCommand
   │
   ▼
③ DeployProcessDefinitionUseCase.execute(command)
   │ (thực ra là TransactionalDeployProcessDefinitionUseCase wrap handler)
   │
   ▼
④ DeployProcessDefinitionHandler.execute()
   │
   ├─ Bước 1: bpmnValidatorPort.validate(bpmnContent)
   │   → parse XML → check process element, service task có type, sequence flow hợp lệ
   │
   ├─ Bước 2: processDeploymentPolicy.validateParseResult(...)
   │   → throw nếu invalid
   │
   ├─ Bước 3: bpmnParserPort.parse(bpmnContent)
   │   → ParsedBpmn(bpmnProcessId, processName, serviceTasks)
   │
   ├─ Bước 4: processDeploymentPolicy.validateTopicAssignments(...)
   │   → check topic trong BPMN khớp với topicAssignments trong request
   │
   ├─ Bước 5: processDefinitionRepositoryPort.findByEnvironmentAndBpmnProcessId(...)
   │   → nếu có: existingDefinition
   │   → processDeploymentPolicy.validateCrossTeamConflict(...)
   │
   ├─ Bước 6: processDefinitionDeploymentPort.deploy(bpmnContent, fileName)
   │   → gọi WorkflowEngineProcessDefinitionAdapter
   │   → gọi WorkflowDeploymentPort.deploy()
   │   → gọi ZeebeClient.newDeployResourceCommand().addResourceBytes(...)
   │   → nhận DeploymentResult(deploymentKey, processDefinitionKey)
   │
   ├─ Bước 7: processDefinitionRepositoryPort.save(processDefinition)
   │   → nếu mới: createNew với version=1
   │   → nếu cũ: bumpVersion
   │
   ├─ Bước 8: bpmnHashPort.sha256(bpmnContent) → hash
   │   ProcessDefinitionVersion.createNew(...)
   │   → processDefinitionVersionRepositoryPort.save(...)
   │
   ├─ Bước 9: processTopicPort.synchronize(environmentId, defId, versionId, serviceTasks, now)
   │   → với mỗi serviceTask: find or create Topic
   │   → lưu ProcessTopicReference
   │
   ├─ Bước 10: serviceTopicGrantPort.grantAll(environmentId, grants, actorId)
   │   → với mỗi topic: grant cho service được chỉ định trong request
   │
   ├─ Bước 11: processDefinitionAuditPort.deployed(...)
   │   → audit log
   │
   └─ Return ProcessDefinitionDetailView
   │
   ▼
⑤ ProcessDefinitionController trả về ApiResponse<ProcessDefinitionDetailView>
```

**Tại sao có 11 bước?** Vì deploy là thao tác:

- Phải validate kỹ (BPMN có thể sai cú pháp, thiếu topic, cross-team conflict).
- Phải sync metadata nhiều bảng (process_definition, version, tags, topic references).
- Phải grant permission cho service.

Nếu không có test coverage, rất dễ miss case. Đây là lý do `DeployProcessDefinitionHandler` có comment chi tiết cho từng bước.

---

## Phần 8: Luồng end-to-end — Job lifecycle

Đây là luồng "nhịp tim" của hệ thống. Chạy liên tục.

```
① Satellite service khởi động
   │ → dùng platform-sdk-spring
   │ → auto-config: WorkflowPlatformClient
   │ → @JobWorker(topic="payment-process") được phát hiện
   │ → JobWorkerLifecycle.start() gọi client.newJobWorker().open()
   │ → WebSocketJobStream.start() mở WS tới Core
   │
   ▼
② Core: ApiKeyHandshakeInterceptor.beforeHandshake()
   │ → đọc X-Api-Key
   │ → gọi ServiceApiKeyAuthenticationPort.authenticate(apiKey)
   │   → hash, tìm credential, verify secret, check status
   │ → nếu OK: attributes.put("principal", AuthenticatedService)
   │ → upgrade thành WebSocket
   │
   ▼
③ Core: WorkerWebSocketHandler.afterConnectionEstablished()
   │ → log sessionId
   │
   ▼
④ SDK gửi: { type: "register", workerId, topics: ["payment-process"], maxJobsActive: 10, ... }
   │
   ▼
⑤ Core: WorkerWebSocketHandler.handleRegister()
   │ → lấy principal từ session attributes
   │ → authorization.evaluateTopicGrants(principal, topics)
   │   → check service_topic_permissions
   │ → granted = ["payment-process"], rejected = []
   │ → tạo WorkerSession, register vào WorkerSessionRegistry
   │ → gửi { type: "registered", sessionId, grantedTopics, rejectedTopics }
   │
   ▼
⑥ SDK: WebSocketJobStream.handleMessage(registered)
   │ → log sessionId
   │ (chưa báo capacity — đợi JobDispatcher ready)
   │
   ▼
⑦ SDK: khi app ready, JobDispatcher pool ready
   │ → gọi jobStream.reportCapacity(10)
   │ → gửi { type: "capacity", availableSlots: 10 }
   │
   ▼
⑧ Core: WorkerWebSocketHandler.handleCapacity()
   │ → FetchCoordinator.onCapacity(sessionId, 10)
   │   → session.onCapacityReported(10)
   │   → tryFetchFor(session)
   │     → requestableSlots = 10 - 0 = 10
   │     → chia cho topics: perTopic = 10 / 1 = 10
   │     → fetchExecutor.submit(() -> fetchOne(session, "payment-process", 10))
   │
   ▼
⑨ Core: FetchCoordinator.fetchOne()
   │ → jobs.fetch(List.of(TopicName.of("payment-process")), MaxJobs.of(10), JobTimeout.of(300_000), LongPollTimeout.of(0))
   │   → ZeebeJobCommandAdapter.fetch()
   │     → activateInParallel: 1 topic, không long-poll
   │     → ZeebeClient.newActivateJobsCommand().jobType("payment-process").maxJobsToActivate(10).timeout(5 phút).send().join()
   │   → nhận về List<ActivatedJob> (giả sử 3 job)
   │
   ▼
⑩ Core: với mỗi job:
   │ → session.onJobDispatched(job.jobKey)
   │ → session.send(WsMessages.Job.of(...))
   │   → JSON serialize → ws.sendMessage(TextMessage)
   │
   ▼
⑪ SDK: WebSocketJobStream.handleMessage(job)
   │ → onJobReceived.accept(toJob(j))
   │
   ▼
⑫ SDK: JobDispatcher.dispatch(job)
   │ → activeJobKeys.add(jobKey)
   │ → pool.submit(() -> processOne(job))
   │ → log "job_dispatch_submitted"
   │
   ▼
⑬ SDK: ThreadPoolManager thread chạy processOne
   │ → CorrelationContext.set(correlationId)
   │ → invokeHandler(job)
   │   → HandlerMethodInvoker.handle()
   │     → resolve args
   │     → method.invoke(bean, args)
   │   → user handler trả JobResult.complete(Map.of("paidAt", now))
   │ → reportResult(job, result)
   │   → jobStream.reportComplete(jobKey, vars)
   │
   ▼
⑭ SDK: WebSocketJobStream.sendAsync(Complete)
   │ → serializer.serialize
   │ → ws.sendText(json, true)
   │
   ▼
⑮ Core: WorkerWebSocketHandler.handleComplete()
   │ → jobs.complete(JobKey.of(jobKey), vars)
   │   → ZeebeJobCommandAdapter.complete()
   │     → ZeebeClient.newCompleteCommand(jobKey).variables(vars).send().join()
   │ → coordinator.onJobFinished(sessionId, jobKey)
   │   → session.onJobFinished(jobKey)
   │   → inFlightJobs.decrementAndGet
   │
   ▼
⑯ Zeebe: token đi tiếp trong BPMN
   │
   ▼
⑰ SDK: finally block
   │ → activeJobKeys.remove(jobKey)
   │ → pool.jobFinished()
   │ → jobStream.reportCapacity(pool.availableCapacity())
   │   → gửi { type: "capacity", availableSlots: 1 }  (vì đã xong 1 trong 10)
   │
   ▼
⑱ Core: FetchCoordinator.onCapacity(sessionId, 1)
   │ → requestableSlots = 1
   │ → fetch thêm job
   │
   ▼ (lặp lại)
```

**Song song — mỗi 30s**:

```
SDK: HeartbeatLoop.tick()
  → gửi { type: "heartbeat", activeJobKeys: [123, 456] }
  → Core: WorkerWebSocketHandler.handleHeartbeat()
    → coordinator.onHeartbeat(sessionId, keys)
      → session.onHeartbeat()  [update lastHeartbeatAt]
    → zeebeActiveJobRegistryAdapter.extendDeadlines(workerId, keys)
      → với mỗi key:
        → ZeebeJobTimeoutAdapter.updateJobTimeout(key, Duration.ofMinutes(5))
          → ZeebeClient.newUpdateTimeoutCommand(key).timeout(5 phút).send().join()
        → job deadline được extend
```

---

## Phần 9: Quyết định thiết kế đáng chú ý

### 9.1. Tại sao mỗi module có `wiring/` riêng?

**Để dễ kiểm soát bean graph**. Nếu để `@Service`/`@Component` rải khắp nơi, rất khó debug "bean nào khởi tạo khi nào". Với `@Configuration` tập trung, mọi bean của module đều khai báo ở 1-2 file, có thể đọc từ trên xuống dưới hiểu ngay.

Thêm nữa: business handler không bị "ô nhiễm" bởi Spring annotation. Có thể test bằng `new CreateUserHandler(...)` không cần Spring context.

### 9.2. Tại sao Domain dùng Immutable + Copy-on-Write?

```java
public final class ProcessInstance {
    public ProcessInstance suspend() {
        return transition(ProcessInstanceStatus.SUSPENDED, null, null);
        //             ^^^^^^^^^^ trả về instance MỚI
    }
}
```

**Lý do**:

1. **Thread-safe**: nhiều thread đọc cùng object không cần lock.
2. **Event sourcing ready**: `DomainResult<A>` giữ được old state + event.
3. **Không có setter**: không sợ code vô tình mutate.

### 9.3. Tại sao `AuditLogWriterImpl` có `@Transactional(REQUIRES_NEW)`?

Vì audit là **append-only**, không phụ thuộc business transaction. Nếu business transaction rollback (VD: deploy process fail), audit vẫn phải ghi lại "có attempt deploy" để trace.

Nếu để audit trong cùng transaction: khi business rollback, audit cũng rollback → mất dấu vết. `REQUIRES_NEW` tách audit thành transaction riêng.

### 9.4. Tại sao `FetchCoordinator` dùng bounded ExecutorService thay vì `CompletableFuture.supplyAsync`?

Code cũ (Zeebe `activateInParallel`) dùng `CompletableFuture.supplyAsync` → mặc định chạy trên `ForkJoinPool.commonPool` (3-16 threads). Khi 500 worker đồng loạt fetch, commonPool bị exhaust → block các tác vụ khác.

`FetchCoordinator` dùng `Executors.newFixedThreadPool(16, namedFactory(...))`:

- **Isolated**: không ảnh hưởng tác vụ khác.
- **Named threads**: log `zeebe-activate-1` dễ debug.
- **Daemon**: shutdown app không bị block.

### 9.5. Tại sao `ZoneId` không dùng `Instant` trong business code?

Toàn bộ domain dùng `Instant` (UTC) thay vì `LocalDateTime`. Lý do: multi-region deployment. Business code không cần biết timezone nào, chỉ cần "thời điểm X". Zone info chỉ quan trọng ở tầng presentation.

### 9.6. Tại sao `EnvironmentId` filter ở mọi query?

Đây là nguyên tắc **environment isolation**. Mọi bảng business đều có `environment_id`. Mọi JPA specification đều `.filter(environmentId)`. Khi deploy 3 environments (dev/staging/prod) trên cùng DB, dữ liệu không lẫn nhau.

Nếu không filter: bug security cực nặng — dev environment có thể thấy prod data.

### 9.7. Tại sao `JobGateway` vẫn cần REST cho `Message` / `Signal` / `ProcessInstance`?

Vì các API này **không phải streaming**, không cần long-lived connection. Worker gọi 1 lần publish message rồi xong. Không nên force qua WS — phức tạp vô ích.

WS chỉ dành cho **job lifecycle** — nơi có tương tác 2 chiều liên tục (register → capacity → job → complete → capacity → job...).

### 9.8. Tại sao `ActorPrincipal` có 2 field `id()` và `actorId()`?

`id()` là method của interface `ScopedPrincipal`. `actorId()` là accessor của record. Hai cái trùng nhau — đây là cầu nối giữa interface (dùng cho polymorphism) và record (dùng cho pattern matching).

```java
public record ActorPrincipal(...) implements ScopedPrincipal {
    @Override
    public UUID id() { return actorId; }  // bridge
}
```

### 9.9. Tại sao có `wiring/ApplicationSecurityConfig.java` riêng?

Tất cả config security của các module đều có `@Configuration` riêng (TeamSecurityConfig, UserSecurityConfig, ...). File `ApplicationSecurityConfig` là **top-level** — nó wire `SecurityFilterChain` chính:

```java
@Bean
SecurityFilterChain securityFilterChain(
    HttpSecurity http,
    JwtAuthenticationFilter jwtFilter,
    ApiKeyAuthenticationFilter apiKeyFilter) {
    return http
        .csrf(disable)
        .sessionManagement(STATELESS)
        .authorizeHttpRequests(anyRequest().permitAll())  // filter chain tự lo auth
        .addFilterBefore(jwtFilter, AnonymousAuthenticationFilter.class)
        .addFilterBefore(apiKeyFilter, AnonymousAuthenticationFilter.class)
        .build();
}
```

Filter order: JWT filter và API key filter đều chạy **trước** `AnonymousAuthenticationFilter`. Nếu có JWT trong header → set user. Nếu có API key → set service. Nếu không → anonymous.

`anyRequest().permitAll()` là **cố ý** — vì authorization được làm ở tầng application (qua `ScopeGuard`, `ScopeAuthorizationPort`), không qua Spring Security expression.

---

## Phần 10: Bảng tra nhanh — "Tôi cần sửa gì cho X?"

| Muốn thay đổi             | Sửa ở đâu                                                                                                                                 |
| ---------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------- |
| Thêm REST endpoint mới     | `feature/interfaces/rest/XxxController.java` + `mapper/` + `request/` + `response/`                                                   |
| Thêm use case mới          | `application/port/in/XxxUseCase.java` + `usecase/XxxHandler.java` + `application/command/XxxCommand.java` + wiring `XxxUseCaseConfig` |
| Thêm business rule          | `domain/policy/XxxPolicy.java`                                                                                                              |
| Thêm field vào aggregate   | `domain/model/Xxx.java` + `domain/valueobject/XxxValue.java` + mapper + JPA entity                                                        |
| Đổi database schema        | Thêm file`Vxx__xxx.sql` trong `resources/db/migration/`                                                                                  |
| Thêm cross-module call      | Tạo`application/port/out/XxxPort.java` + `infrastructure/integration/XxxAdapter.java`                                                    |
| Đổi auth (VD: OAuth2)      | `platform/security/authentication/` + `platform/security/config/SecurityConfig`                                                           |
| Đổi cache provider         | `platform/cache/wiring/CacheAdapterConfig.java`                                                                                             |
| Đổi workflow engine        | `platform/workflowengine/` — thêm implementation mới của `WorkflowEnginePort`                                                         |
| Đổi background job polling | `platform/.../wiring/BackgroundJobWorkerConfig.java` + `worker/*.java`                                                                    |
| Thêm metric vào dashboard  | `dashboard/application/port/out/DashboardXxxPort.java` + `infrastructure/metrics/JpaDashboardXxxAdapter.java`                             |

---

## Phần 11: Sơ đồ dependency giữa các module

```
                    PlatformCoreApplication
                            │
                            ▼
        ┌───────── wiring/ApplicationSecurityConfig ─────────┐
        │                    │                               │
        │                    ▼                               │
        │     AuthenticationFilterChain                     │
        │   (JWT + API key + Anonymous)                     │
        └────────────────────┬───────────────────────────────┘
                             │
                             ▼
    ┌────────────────────────────────────────────────────────┐
    │                   BUSINESS MODULES                      │
    │                                                         │
    │  ┌──────────────┐  ┌──────────────┐                    │
    │  │ processdef   │  │ processinst  │                    │
    │  └──────┬───────┘  └──────┬───────┘                    │
    │         │                 │                             │
    │  ┌──────▼───────┐  ┌──────▼───────┐                    │
    │  │  incident    │  │   jobgateway │                    │
    │  └──────┬───────┘  └──────┬───────┘                    │
    │         │                 │                             │
    │  ┌──────▼───────┐  ┌──────▼───────┐                    │
    │  │  integration │  │   worker     │                    │
    │  └──────┬───────┘  └──────┬───────┘                    │
    │         │                 │                             │
    │  ┌──────▼───────┐  ┌──────▼───────┐                    │
    │  │  identity    │  │   topic      │                    │
    │  │  access      │  └──────┬───────┘                    │
    │  └──────┬───────┘         │                             │
    │         │                 │                             │
    │  ┌──────▼───────┐  ┌──────▼───────┐                    │
    │  │  auditlog    │  │  dashboard   │                    │
    │  └──────┬───────┘  └──────┬───────┘                    │
    │         │                 │                             │
    │  ┌──────▼───────┐  ┌──────▼───────┐                    │
    │  │ backgroundjob│  │ notification │                    │
    │  └──────┬───────┘  └──────┬───────┘                    │
    │         │                 │                             │
    │  ┌──────▼───────┐  ┌──────▼───────┐                    │
    │  │  usertask    │  │systemconfig  │                    │
    │  └──────┬───────┘  └──────┬───────┘                    │
    │         │                 │                             │
    │         └─────────┬───────┘                             │
    │                   ▼                                     │
    └───────────────────┼─────────────────────────────────────┘
                        │
    ┌───────────────────┼─────────────────────────────────────┐
    │       PLATFORM INFRASTRUCTURE (shared capabilities)      │
    │                   │                                     │
    │  ┌────────────────┼──────────────────────────────────┐  │
    │  │                ▼                                  │  │
    │  │  cache  lock  ratelimit  time  transaction        │  │
    │  │  security  eventing  observability  http          │  │
    │  │  reporting  workflowengine  persistence           │  │
    │  └────────────────┬──────────────────────────────────┘  │
    └───────────────────┼─────────────────────────────────────┘
                        │
    ┌───────────────────┼─────────────────────────────────────┐
    │          SHARED KERNEL (stable contracts)                │
    │                   │                                     │
    │  ┌────────────────▼──────────────────────────────────┐  │
    │  │  application/  domain/  interfaces/rest/          │  │
    │  │  (ports, error, security, event, VO, response)    │  │
    │  └───────────────────────────────────────────────────┘  │
    └─────────────────────────────────────────────────────────┘
```

---

## Phần 12: So sánh Core với SDK/SDK-Spring

| Khía cạnh    | SDK (core)              | SDK-Spring              | Core                               |
| -------------- | ----------------------- | ----------------------- | ---------------------------------- |
| Kích thước  | ~80 files               | ~10 files               | ~2000 files                        |
| Vai trò       | Client library          | Spring adapter          | Backend service                    |
| Chạy ở đâu | Trong satellite service | Trong satellite service | Server riêng                      |
| Domain model   | Có (Job, JobResult)    | Không                  | 20 bounded contexts                |
| Persistence    | Không                  | Không                  | JPA + PostgreSQL                   |
| REST API       | Không (chỉ gọi)      | Không                  | Có (30+ endpoints)                |
| WebSocket      | Có (client)            | Không trực tiếp      | Có (server)                       |
| Dependency     | Jackson, SLF4J          | Spring Boot             | Spring Boot + JPA + Flyway + Zeebe |
| Testing        | Unit test thuần        | Integration test        | Unit + Integration + E2E           |
| Deploy         | JAR dependency          | JAR dependency          | Docker container                   |

**Quan hệ**: `platform-sdk` (client) ↔ WebSocket/REST ↔ `platform-core` (server). `platform-sdk-spring` là extension của `platform-sdk` cho Spring Boot.

---

## Phần 13: Tóm tắt một trang

**Core = backend service trung tâm**, chia 3 khối:

1. **Business Modules (~18 contexts)**: mỗi module có cùng cấu trúc 5 layer:

   - `application/` — Use cases, commands, queries, views, ports.
   - `domain/` — Aggregates, value objects, policies, events (thuần Java, immutable).
   - `infrastructure/` — JPA adapters, integration adapters, transaction decorators.
   - `interfaces/` — REST controllers.
   - `wiring/` — Spring `@Configuration`.
2. **Platform Infrastructure**: capability kỹ thuật dùng chung:

   - `cache`, `lock`, `ratelimit`, `time`, `transaction` — có memory/redis impl swap qua config.
   - `security` — JWT, BCrypt, ActorPrincipal, ScopeGuard.
   - `eventing` — Outbox pattern.
   - `workflowengine` — Zeebe adapter + export ingest sub-package.
   - `persistence` — BaseEntity, JPA auditing.
   - `observability` — Correlation ID, request logging.
3. **Shared Kernel**: contract ổn định:

   - `application/error/` — `BusinessException`, `ErrorCode`, `ValidationError`.
   - `application/port/out/` — `ClockPort`, `CachePort`, `LockPort`, `EventPublisher`, `OutboxPort`, `UnitOfWorkPort`.
   - `application/security/` — `ActorPrincipal`, `ActorContextPort`.
   - `domain/event/` — `DomainEvent`, `DomainEventMetadata`.
   - `domain/model/` — `DomainResult<A>` (state + events).
   - `interfaces/rest/` — `ApiResponse`, `PageResponse`, `GlobalExceptionHandler`.

**Pattern quan trọng**:

- **Immutable domain**: update = copy-on-write, event được tách khỏi state qua `DomainResult`.
- **Port + Adapter**: domain không biết infrastructure.
- **Transactional decorator**: business handler không có `@Transactional`, wrapper bọc ngoài.
- **Wiring config**: bean khai báo explicit, không dùng `@Service`/`@Component`.
- **Environment isolation**: mọi query filter theo `environment_id`.
- **Append-only audit**: `@Transactional(REQUIRES_NEW)`, sanitize sensitive fields.

**Luồng chính**:

- **Job lifecycle**: SDK WS ↔ Core `FetchCoordinator` ↔ Zeebe gRPC.
- **Process deploy**: 11 bước validate + sync + grant permission.
- **Instance sync**: Zeebe export → `ProcessInstanceZeebeExportAdapter` → shadow DB.
- **Bulk operation**: `backgroundjob` module với worker poll theo `BackgroundJobType`.

**Refactor gần đây**: Bỏ HTTP long-poll, chỉ giữ WebSocket. Xóa `JobGatewayController` + toàn bộ REST layer của job lifecycle. `NoopActiveJobRegistryAdapter` → `ZeebeActiveJobRegistryAdapter` (extend deadline thật).
