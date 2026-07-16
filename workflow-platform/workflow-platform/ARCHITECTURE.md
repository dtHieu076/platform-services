# Workflow Platform — Architecture

> Camunda 8 / Zeebe based workflow orchestration platform. 3 Maven modules: `platform-core`
> (the service), `platform-sdk` (pure-Java client for satellite services), `platform-sdk-spring`
> (Spring Boot auto-config wrapper around the SDK). Derived from `04-workflow-platform-api-spec-c8.md`
> (+ Phần 2) and `03-database-spec-v2.md`.

---

## 1. Stack and versions

| Concern            | Choice                                                                                             |
| ------------------ | -------------------------------------------------------------------------------------------------- |
| Language           | Java 21                                                                                            |
| Framework (core)   | Spring Boot 3.3.4 (Web, Data JPA, Security, Redis, Kafka, Actuator)                                |
| Workflow engine    | Zeebe (Camunda 8) —`zeebe-client-java` 8.5.4, gRPC Gateway                                      |
| Database           | PostgreSQL 16 + Flyway 10.17 migrations, 30 tables per`03-database-spec-v2.md`                   |
| Engine sync        | Zeebe Exporter → Kafka topic (`zeebe.exporter.kafka_topic`) → Sync Consumer (`spring-kafka`) |
| Cache / registries | Redis — worker registry (TTL 60s), rate-limit token buckets                                       |
| Auth               | JWT Bearer (AdminUI users) +`X-Api-Key` (satellite services / external systems)                  |
| Build              | Maven multi-module, single`<dependencyManagement>` in root POM                                   |
| SDK transport      | `java.net.http.HttpClient` (JDK built-in — zero extra HTTP dependency)                          |
| SDK serialization  | Jackson (`jackson-databind` + `jackson-datatype-jsr310`)                                       |

---

## 2. Module responsibilities

**`platform-core`** is the only deployable artifact: a Spring Boot application exposing the full
Admin/Operator REST API (process definitions, instances, incidents, services, users, dashboards,
webhooks, etc.) plus the `/sdk/*` Job Gateway endpoints consumed by satellite services. It owns all
business logic, JPA persistence, Zeebe gRPC command dispatch (`ZeebeCommandService`), and the
**Sync Consumer** pipeline that keeps shadow tables (`process_instances`, `process_instance_elements`,
`process_instance_variables`, `jobs`, `incidents`) in near-real-time sync with Zeebe, since Zeebe itself
exposes no synchronous query API for current state (see DB spec §0).

**`platform-sdk`** is a dependency-free Java library that any satellite service (in any stack, or any
Spring Boot app that doesn't want the auto-config) can embed directly. It wraps the `/sdk/*` HTTP
endpoints — worker registration, job fetch/complete/fail/bpmn-error, heartbeat — plus the read/start
process-instance endpoints callable via API key. It has **no** Spring dependency so it never forces a
framework version on the consumer; Lombok is `provided`-scope (compile-time only, not a runtime dependency).

**`platform-sdk-spring`** is a thin auto-configuration shim: it reads `platform.*` properties
(`PlatformProperties`) and exposes a ready-to-`@Autowired` `PlatformClient` bean
(`PlatformAutoConfiguration`, `@ConditionalOnMissingBean` so consumers can still override it). It depends
only on `platform-sdk` + `spring-boot-autoconfigure` (`provided`, so the host app's own Spring Boot
version wins at runtime — no version lock-in).

---

## 3. Package structure (platform-core)

Feature-based, not layer-based. Every feature folder is self-contained (`Controller` + `Service` +
`Repository` + `Entity` + `dto/`); cross-cutting concerns live in `infrastructure/` and `common/`.

| Package                     | Covers (Use Cases)                          | 1-line description                                                                                                                                                                                |
| --------------------------- | ------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `processdefinition`       | UC-01 → UC-12                              | Deploy/list/suspend/activate/archive/migrate BPMN process definitions; version diff & validation.                                                                                                 |
| `processinstance`         | UC-13 → UC-23                              | Start/list/get/terminate/suspend/resume instances; variable override; token move; execution history.                                                                                              |
| `job`                     | UC-24, UC-32                                | Read/list side of Zeebe Job shadow records (pending/locked/completed/failed).                                                                                                                     |
| `incident`                | UC-25 → UC-29                              | List/get/retry/bulk-retry/resolve incidents (job-linked and non-job-linked branches).                                                                                                             |
| `topic`                   | UC-30, UC-31,`GET /topics`                | Job Type registry (`zeebe:taskDefinition type`) + retry/timeout config per topic.                                                                                                               |
| `integration`             | UC-33 → UC-40                              | Satellite service registration, credentials, topic permissions, health checks.                                                                                                                    |
| `jobgateway`              | UC-59 → UC-66                              | The`/sdk/*` endpoints: worker registration, job fetch/complete/fail/bpmn-error, heartbeat — the server side that `platform-sdk` talks to.                                                    |
| `systemconfig`            | UC-41 → UC-47                              | Infra/engine/security config (whitelist-validated), environments, export/restore, log proxy.                                                                                                      |
| `user`                    | UC-48 → UC-52                              | Users, roles, teams, team-scopes, SSO config — fully engine-independent.                                                                                                                         |
| `auditlog`                | UC-51                                       | Read side of the append-only`audit_logs` table.                                                                                                                                                 |
| `dashboard`               | UC-53 → UC-55, UC-58                       | Real-time overview + process/service performance reports + report export.                                                                                                                         |
| `alert`                   | UC-56, UC-57                                | Alert rules + notification channels CRUD.                                                                                                                                                         |
| `webhook`                 | UC-68                                       | Webhook subscriptions + background`WebhookDispatcher` reacting to domain events.                                                                                                                |
| `backgroundjob`           | UC-10, UC-28, UC-46, UC-58 (async variants) | Generic`background_jobs` polling endpoint + the 4 workers that process bulk/migrate/restore/export jobs.                                                                                        |
| `infrastructure.zeebe`    | —                                          | gRPC client config +`ZeebeCommandService`, the single place every Zeebe command (Deploy/Create/Cancel/Activate/Complete/Fail/ThrowError/Modify/Migrate/SetVariables/Topology…) is issued from. |
| `infrastructure.sync`     | —                                          | Sync Consumer: Kafka listener on the Exporter topic + per-record-type handlers that upsert shadow tables +`sync_checkpoints`.                                                                   |
| `infrastructure.kafka`    | —                                          | Generic Kafka producer + internal domain events (consumed by`webhook`, `alert`).                                                                                                              |
| `infrastructure.redis`    | —                                          | Worker registry, generic cache, rate limiting (token bucket) for`jobgateway`.                                                                                                                   |
| `infrastructure.security` | —                                          | JWT filter (Bearer, AdminUI users) + API Key filter (satellite services / external systems).                                                                                                      |
| `common.exception`        | —                                          | `BusinessException` + `GlobalExceptionHandler` + `ErrorCode` enum (all codes from API spec §9.1/§10.1).                                                                                   |
| `common.response`         | —                                          | `ApiResponse<T>` / `PageResponse<T>` envelopes matching the spec's `success/data/pagination/meta` shape.                                                                                    |
| `common.base`             | —                                          | `BaseEntity` (`id`, `createdAt`, `updatedAt`).                                                                                                                                            |
| `common.scope`            | —                                          | `ScopeGuard` — reusable team-scope filtering helper used by every feature's `list`/`getById`.                                                                                              |

---

## 4. Infrastructure usage — how features call Kafka/Redis/Zeebe without reading infra files

Features never construct Kafka producers, Redis clients, or the Zeebe gRPC client directly — they
inject a single infrastructure service interface and call a domain-level method:

- **Zeebe:** any feature service calls `ZeebeCommandService.deploy(...)`,
  `.startInstance(...)`, `.cancelInstance(...)`, `.activateJobs(...)`, `.completeJob(...)`,
  `.failJob(...)`, `.throwBpmnError(...)`, `.updateJobTimeout(...)`, `.updateJobRetries(...)`,
  `.resolveIncident(...)`, `.modifyInstance(...)`, `.migrateInstance(...)`, `.setVariables(...)`,
  `.checkTopology(...)`. Each method wraps exactly one gRPC command from API spec §9.3 and translates
  gRPC status codes into `BusinessException`s with the matching `ErrorCode` (`ENGINE_UNAVAILABLE`,
  `JOB_NOT_FOUND`, `JOB_DEADLINE_EXCEEDED`, …).
- **Kafka (outbound):** features call `KafkaProducerService.publish(event)` with a typed event
  (`ProcessInstanceStartedEvent`, `IncidentOpenedEvent`, …); the producer config/topic naming lives
  entirely in `infrastructure.kafka`.
- **Kafka (inbound / sync):** features never consume Zeebe Exporter records directly — only
  `infrastructure.sync.ZeebeRecordListener` does, dispatching to per-record handlers that write to
  the shadow tables features already query via their own repositories.
- **Redis:** `jobgateway` calls `WorkerRegistryService.register(...)/get(...)` and
  `RateLimitService.tryAcquire(...)`; other features that need generic caching call `CacheService`.
  No feature opens a `RedisTemplate` itself.
- **Security context:** every controller reads the caller via `CurrentUser` (JWT) or
  `CurrentServicePrincipal` (API key) injected by Spring Security — features never parse headers
  themselves.

---

## 5. SDK public API surface (`platform-sdk`)

Single entry point, grouped by domain per the SDK design rules:

```java
PlatformClient client = new PlatformClient(PlatformConfig.builder()
    .url("https://workflow.internal/api/v1")
    .apiKey("svc_xxx")
    .timeout(Duration.ofSeconds(5))
    .retryPolicy(RetryPolicy.defaultPolicy())
    .build());
```

| Accessor                     | Method                                                                                | Maps to API                                                       |
| ---------------------------- | ------------------------------------------------------------------------------------- | ----------------------------------------------------------------- |
| `client.worker()`          | `RegisterWorkerResponse register(RegisterWorkerRequest request)`                    | `POST /sdk/workers/register` (UC-59)                            |
| `client.job()`             | `FetchJobsResponse fetch(FetchJobsRequest request)`                                 | `GET /sdk/jobs/fetch` (UC-60, supports `long_poll_ms`)        |
| `client.job()`             | `CompleteJobResponse complete(long jobKey, CompleteJobRequest request)`             | `POST /sdk/jobs/{jobKey}/complete` (UC-61)                      |
| `client.job()`             | `FailJobResponse fail(long jobKey, FailJobRequest request)`                         | `POST /sdk/jobs/{jobKey}/fail` (UC-62)                          |
| `client.job()`             | `ThrowBpmnErrorResponse throwBpmnError(long jobKey, ThrowBpmnErrorRequest request)` | `POST /sdk/jobs/{jobKey}/bpmn-error` (UC-63)                    |
| `client.heartbeat()`       | `HeartbeatResponse send(HeartbeatRequest request)`                                  | `POST /sdk/heartbeat` (UC-64)                                   |
| `client.processInstance()` | `ProcessInstanceResponse start(StartProcessInstanceRequest request)`                | `POST /process-instances` via API key (UC-66/67)                |
| `client.processInstance()` | `ProcessInstanceDetailResponse get(String instanceId)`                              | `GET /process-instances/{id}` via API key, read-only (UC-65/69) |

All models under `sdk.model.request` / `sdk.model.response` are immutable (`@Value`/records), mirror
the core DTOs field-for-field (JSON-plain variables, no Camunda-7-style type wrapper), and live in a
separate package from the core module — the SDK never depends on `platform-core`.

---

## 6. Key shared classes

| Class                                          | Description                                                                                                                                                                                              |
| ---------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `common.response.ApiResponse<T>`             | Standard success envelope:`success`, `data`, `meta{request_id,timestamp}` — matches API spec §1.3.                                                                                               |
| `common.response.PageResponse<T>`            | Adds`pagination{page,page_size,total_items,total_pages}` for list endpoints.                                                                                                                           |
| `common.exception.ErrorCode`                 | Enum of every error code in API spec §9.1 + Phần 2 §10.1 (`BPMN_MISSING_JOB_TYPE`, `PROCESS_SUSPENDED`, `JOB_DEADLINE_EXCEEDED`, `CONFIRMATION_REQUIRED`, …), each carrying its HTTP status. |
| `common.exception.GlobalExceptionHandler`    | `@RestControllerAdvice` translating `BusinessException` / gRPC exceptions into the standard error envelope.                                                                                          |
| `common.scope.ScopeGuard`                    | Applies`owner_team_id IN (user.team_ids)` filtering unless caller is `platform_admin` — used by every `list`/`getById` per the spec's §9.2/§10.3 permission tables.                           |
| `infrastructure.zeebe.ZeebeCommandService`   | Single choke point for all outbound Zeebe gRPC calls (see §4).                                                                                                                                          |
| `infrastructure.sync.ZeebeRecordListener`    | Kafka`@KafkaListener` on `zeebe.exporter.kafka_topic`; dispatches by record type to handlers; advances `sync_checkpoints`.                                                                         |
| `infrastructure.redis.WorkerRegistryService` | In-memory-via-Redis registry of`worker_id → {service_id, granted topics, max_jobs, timeout}`, TTL 60s (DB spec §3.4 note).                                                                           |
| `sdk.internal.HttpClient`                    | Package-private JDK`HttpClient` wrapper: adds `X-Api-Key`/`X-Environment` headers, retry policy, long-poll timeout handling.                                                                       |
| `sdk.exception.PlatformException`            | Wraps the API's`{success:false, error:{code,message,details}}` envelope as a typed exception with `errorCode`.                                                                                       |

---

## 7. Notable design decisions carried over from the spec

- **No engine calls for suspend/activate on Process Definition or Process Instance** — both are
  Platform-DB-only state transitions (DB spec §0 rows 4–5); `ZeebeCommandService` is deliberately
  **not** invoked from `processdefinition.suspend/activate` or `processinstance.suspend/resume`.
- **`ActivateJobsCommand` fan-out** — `jobgateway.JobGatewayService.fetch()` calls
  `ZeebeCommandService.activateJobs()` once per requested topic in parallel (Zeebe has no multi-type
  fetch), then merges/truncates to `max_jobs`.
- **Incident retry has two branches** — `IncidentService.retry()` dispatches to
  `UpdateJobRetriesCommand` (job-linked) or `ResolveIncidentCommand` (non-job, e.g.
  `IO_MAPPING_ERROR`), per DB spec §5.
- **Variables are JSON-plain everywhere** — no `{value,type}` wrapper in any DTO, core or SDK.
