
# Hướng dẫn Agent: Chuyển Worker Gateway từ WebSocket sang HTTP Long-Poll + Purgatory

> **Mục tiêu**: Loại bỏ WebSocket worker gateway. Worker (SDK) chuyển sang HTTP long-poll `/api/v1/sdk/jobs/activate`. Core áp dụng cơ chế **Purgatory** giống Kafka: khi không có job, HTTP request được **suspend (DeferredResult)** — **không giữ Tomcat thread** — và chỉ được đánh thức khi job mới xuất hiện hoặc timeout. Nhờ đó hàng chục nghìn worker có thể long-poll đồng thời mà không cạn thread pool.
>
> **Nguyên tắc**:
>
> - Tomcat NIO + Spring `DeferredResult` → không chiếm thread khi chờ.
> - Zeebe streaming (`StreamJobs`) **vẫn giữ nguyên** — Core subscribe 1 lần / topic, đẩy job vào purgatory.
> - Không có state session (stateless). Mỗi request `/activate` tự xác thực + tự cấp quyền.
> - **Kế hoạch tổng — không chia phase.**

---

## 1. Kiến trúc đích

### 1.1. Hiện tại (sẽ bỏ)

```
Worker SDK ──WebSocket /api/v1/sdk/workers/ws──► WorkerWebSocketHandler
                                                    ├── ApiKeyHandshakeInterceptor (auth)
                                                    ├── WorkerSessionService.register()
                                                    │     ├── ServiceWorkerAuthorizationPort (grants)
                                                    │     ├── WorkerLifecyclePort.register() (Redis)
                                                    │     └── WorkerStreamCoordinator.ensureStreamsFor()
                                                    ├── WorkerSession (per connection)
                                                    ├── WorkerSessionRegistry (in-memory map)
                                                    └── messages: capacity, heartbeat, complete, fail, bpmn-error, register

Core ──Zeebe StreamJobs (server-push)──► ZeebeJobStreamAdapter
                                          └── StreamLifecycleManager.TopicStream
                                                ├── onJob() → WorkerSession.tryAcceptJob() → session.send(Job)
                                                ├── fallback: PendingJobQueue.offer()
                                                └── LockExtender (renew lock cho job trong queue)
```

### 1.2. Đích (long-poll + Purgatory)

```
Worker SDK ──HTTP POST /api/v1/sdk/jobs/activate──► WorkerJobActivationController
                                                      ├── ApiKeyAuthenticationFilter (auth, has sẵn)
                                                      ├── WorkerActivationService
                                                      │     ├── validate request (topics, maxJobs, timeoutMs)
                                                      │     ├── WorkerGrantResolver (cache grants ngắn hạn)
                                                      │     ├── WorkerLifecyclePort.register/heartbeat (Redis)
                                                      │     ├── PendingJobQueue.poll(topic) — nếu có → trả ngay
                                                      │     └── JobPurgatory.suspend(request, deadline) — nếu rỗng
                                                      │           └── DeferredResult<List<ActivatedJobResponse>>
                                                      └── trả 200 OK {jobs: [...]} (khi ready hoặc timeout)

Worker SDK ──HTTP POST /api/v1/sdk/jobs/{jobKey}/complete──► WorkerJobCommandController
Worker SDK ──HTTP POST /api/v1/sdk/jobs/{jobKey}/fail──────►   ├── complete
Worker SDK ──HTTP POST /api/v1/sdk/jobs/{jobKey}/bpmn-error►  ├── fail
                                                              └── throwBpmnError
                                                                    └── JobGatewayCommandService (giữ nguyên)

Core ──Zeebe StreamJobs (server-push)──► ZeebeJobStreamAdapter
                                          └── StreamLifecycleManager.TopicStream
                                                ├── onJob() → JobPurgatory.deliver(job)
                                                │                ├── khớp với waiting slot → DeferredResult.setResult()
                                                │                └── không có slot → PendingJobQueue.offer(job)
                                                └── LockExtender (giữ nguyên — renew lock cho job trong queue)

JobPurgatory (per topic)
  ├── Deque<PurgatorySlot> waiting       (FIFO, mỗi slot có remainingCapacity)
  ├── PurgatorySlot { DeferredResult; remaining; deadline; }
  ├── PurgatoryTimeoutWorker             (scheduled 1s — quét slot hết hạn → setResult(empty))
  └── enqueue(), deliver(), expire(), removeByPrincipal()
```

**Điểm mấu chốt**:

- Khi worker gọi `/activate`, nếu chưa có job → request **được treo (suspend)** trong purgatory. **Không thread nào bị giữ** — Tomcat NIO coi request là "async" và giải phóng worker thread của servlet.
- Khi `StreamLifecycleManager` (chạy trên virtual thread riêng, subscribe Zeebe `StreamJobs`) nhận được job mới → gọi `purgatory.deliver(job)`, purgatory chọn slot FIFO còn capacity → `slot.result.setResult(jobs)` → Tomcat tự wake socket và ghi response.
- Timeout 30s (configurable): slot tự `setResult(empty)` để worker re-poll.

---

## 2. Danh sách XÓA (delete)

### 2.1. Toàn bộ package WebSocket

| File                                                          | Lý do                                                                           |
| ------------------------------------------------------------- | -------------------------------------------------------------------------------- |
| `jobgateway/WorkerWebSocketConfig.java`                     | Không còn WS endpoint                                                          |
| `jobgateway/WorkerWebSocketHandler.java`                    | Không còn WS handler                                                           |
| `jobgateway/WorkerWebSocketShutdown.java`                   | Không còn shutdown message                                                     |
| `jobgateway/ApiKeyHandshakeInterceptor.java`                | Chỉ dùng cho WS handshake — auth HTTP đã có `ApiKeyAuthenticationFilter` |
| `jobgateway/dto/WsMessages.java`                            | Message contract WS — bỏ                                                       |
| `jobgateway/service/WorkerSessionService.java`              | Interface WS session — bỏ                                                      |
| `jobgateway/service/impl/WorkerSessionServiceImpl.java`     | Logic register WS — bỏ, port sang `WorkerActivationService`                  |
| `jobgateway/session/WorkerSession.java`                     | Session WS — bỏ                                                                |
| `jobgateway/session/WorkerSessionRegistry.java`             | Registry in-memory WS session — bỏ                                             |
| `jobgateway/session/WorkerSessionWatchdog.java`             | Đã comment — bỏ luôn file                                                   |
| `jobgateway/session/WorkerStreamCoordinator.java`           | Chỉ điều phối WS ↔ stream — bỏ, logic chuyển sang purgatory/service      |
| `jobgateway/session/WorkerMetricsThrottle.java`             | Throttle WS push — bỏ                                                          |
| `jobgateway/service/JobGatewayCommandService.java`          | Sửa signature (xem 4.6) — nhưng không xoá hẳn                              |
| `jobgateway/service/impl/JobGatewayCommandServiceImpl.java` | Sửa — không xoá                                                              |
| `jobgateway/session/StreamLifecycleManager.java`            | Sửa mạnh — không xoá                                                        |

### 2.2. Trong module khác

| File                                                          | Lý do                                                                                                                                          |
| ------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------- |
| `integration/web/ApiKeyAuthenticationFilter.java`           | **GIỮ** — HTTP đã có, không đổi                                                                                                   |
| `platform/security/context/SecurityContextActorWriter.java` | Giữ — dùng chung                                                                                                                             |
| `worker/**` (module worker)                                 | **GIỮ NGUYÊN** — `WorkerRepository`, `WorkerCommandService.register/refreshHeartbeat` vẫn dùng trong `WorkerActivationService` |

### 2.3. Endpoint WS trong `application.yml` / security config

- Bỏ `platform.worker-ws.*` trong `application.yml` — thay bằng `platform.sdk.long-poll.*` (xem 4.12).
- Trong `ApplicationSecurityConfig` (`wiring/ApplicationSecurityConfig.java`), **không cần** thêm gì — filter đã hoạt động cho mọi URL.

---

## 3. Danh sách THÊM MỚI (create)

### 3.1. Controller (HTTP endpoints cho SDK)

| File                                                   | Endpoint                                                                                                                    | Vai trò                                                                                                                                                                                                                                  |
| ------------------------------------------------------ | --------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `jobgateway/http/WorkerJobActivationController.java` | `POST /api/v1/sdk/jobs/activate`                                                                                          | Long-poll, `DeferredResult<ActivateJobsResponse>`, timeout = `request.timeoutMs` (clamp ≤ 60s). Gọi `WorkerActivationService.activate(request, principal)`                                                                        |
| `jobgateway/http/WorkerJobCommandController.java`    | `POST /api/v1/sdk/jobs/{jobKey}/completePOST /api/v1/sdk/jobs/{jobKey}/fail``POST /api/v1/sdk/jobs/{jobKey}/bpmn-error` | Command endpoints cho complete/fail/bpmn-error. Mỗi endpoint gọi `JobGatewayCommandService.{complete/fail/throwBpmnError}(...)` (đã có, chỉ đổi signature nhận `workerId, serviceId, environmentId` thay vì `sessionId`). |

### 3.2. DTO

| File                                                  | Vai trò                                                                                                                              |
| ----------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------- |
| `jobgateway/dto/request/ActivateJobsRequest.java`   | `{ topics: List<String>, maxJobs: int, timeoutMs: long }`                                                                           |
| `jobgateway/dto/request/CompleteJobRequest.java`    | `{ variables: Map<String,Object> }`                                                                                                 |
| `jobgateway/dto/request/FailJobRequest.java`        | `{ errorMessage, errorDetails, retryBackoffMs }`                                                                                    |
| `jobgateway/dto/request/ThrowBpmnErrorRequest.java` | `{ errorCode, errorMessage, variables }`                                                                                            |
| `jobgateway/dto/response/ActivateJobsResponse.java` | `{ jobs: List<ActivatedJobResponse> }`                                                                                              |
| `jobgateway/dto/response/ActivatedJobResponse.java` | `{ jobKey, topicName, processInstanceId, processKey, elementId, elementName, elementInstanceKey, variables, deadline, retryCount }` |

### 3.3. Service

| File                                                         | Vai trò                                                                                          |
| ------------------------------------------------------------ | ------------------------------------------------------------------------------------------------- |
| `jobgateway/service/WorkerActivationService.java`          | Interface: `DeferredResult<ActivateJobsResponse> activate(ActivateJobsRequest, ActorPrincipal)` |
| `jobgateway/service/impl/WorkerActivationServiceImpl.java` | Logic chính (mục 3.4)                                                                           |

### 3.4. Purgatory

| File                                                 | Vai trò                                                                                                                                                                                                                            |
| ---------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `jobgateway/purgatory/JobPurgatory.java`           | Map `topicName → PurgatoryTopic`. Public API: `DeliverResult deliver(ActivatedJob job)`, `void suspend(PurgatorySlot slot)`, `void removeByPrincipal(UUID serviceId)`                                                      |
| `jobgateway/purgatory/PurgatoryTopic.java`         | Per-topic state: `Deque<PurgatorySlot> waiting`, methods `enqueue`, `matchAndDeliver`, `expire`, `size`. Thread-safe (`ReentrantLock` hoặc `ConcurrentLinkedDeque` + CAS)                                            |
| `jobgateway/purgatory/PurgatorySlot.java`          | `record PurgatorySlot(DeferredResult<ActivateJobsResponse> result, List<String> topics, int remainingCapacity, Instant deadline, UUID serviceId)` — không phải record (mutable `remainingCapacity`), dùng class             |
| `jobgateway/purgatory/PurgatoryTimeoutWorker.java` | `@Scheduled(fixedDelay = 1000)` — quét slot hết hạn → `setResult(empty)`. Nếu dùng `DeferredResult.setResult(empty)` **không** thì sẽ trả về 503 — cần `setResult(new ActivateJobsResponse(List.of()))` |

### 3.5. Grant resolver

| File                                            | Vai trò                                                                                                                                                   |
| ----------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `jobgateway/service/WorkerGrantResolver.java` | Cache kết quả `ServiceWorkerAuthorizationPort.evaluateTopicGrants(principal, topics)` với TTL 30s (Caffeine). Tránh query DB mỗi lần `/activate` |

### 3.6. Command path enrichment (phối hợp File 1)

| File                                                                       | Vai trò                                                                                                                                                                                                                      |
| -------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `jobgateway/integration/adapter/JobProjectionWorkerContextUpserter.java` | Adapter ghi `job_projection.locked_by_service_id / worker_instance_id / locked_by_service_name` — gọi bởi `JobGatewayCommandServiceImpl` sau mỗi command thành công. Dùng `JdbcTemplate.update(...)` với UPSERT |

---

## 4. Danh sách SỬA (modify)

### 4.1. `jobgateway/session/StreamLifecycleManager.java` → SỬA

**Bỏ** đoạn `TopicStream.onJob(ActivatedJob job)` cũ:

```java
// XÓA
if (tryDispatch(job)) { return; }
enqueue(job);
```

**Thay bằng**:

```java
@Override
public void onJob(ActivatedJob job) {
  lastJobAtMs.set(System.currentTimeMillis());
  jobFlowMetrics.recordReceived();

  // 1. Thử match với purgatory (worker đang chờ)
  JobPurgatory.DeliverResult result = jobPurgatory.deliver(job);
  if (result == JobPurgatory.DeliverResult.DELIVERED) {
    jobFlowMetrics.recordDispatched();
    return;
  }

  // 2. Không có worker chờ → push vào PendingJobQueue
  boolean accepted = pendingQueue.offer(topic, job, job.deadline());
  if (!accepted) {
    jobFlowMetrics.recordQueueRejected();
    jobCommandPort.fail(
        JobKey.of(job.jobKey().value()),
        "CORE_QUEUE_FULL",
        "Pending queue full for topic " + topic,
        RetryBackoff.of(1000L));
  } else {
    jobFlowMetrics.recordQueued();
  }
}
```

**Bỏ** method `tryDispatch`, `drainQueue`, `cacheWorkerContext`, `buildJobMessage`, `broadcastMetrics`. `broadcastMetrics` chuyển sang `WorkerActivationService` (khi trả job) và `JobGatewayCommandServiceImpl` (khi complete/fail) — publish `UiRealtimePublisher.publishWorkerStatus`.

**Bỏ** dependency `WorkerSessionRegistry`, `WorkerSession`, `WorkerMetricsThrottle`.

**Giữ** dependency `JobStreamPort`, `ZeebeClientHolder`, `PendingJobQueue`, `JobCommandPort`, `JobFlowMetrics`, `LockExtender` (nếu dùng — LockExtender là bean riêng).

**Thêm** dependency `JobPurgatory`.

**Bỏ** method `onSessionClosed(WorkerSession)` — không còn session.

**Bỏ** `computeBuffer()` dựa trên `registry.totalMaxJobsActive(topic)` — thay bằng `purgatory.waitingWorkerCount(topic) * maxJobsPerWorker` (xem 4.3).

### 4.2. `jobgateway/session/PendingJobQueue.java` → SỬA NHẸ

- Giữ nguyên phần lớn.
- Thêm method `Optional<PendingJobQueue.QueuedJob> pollIfAvailable(String topic)` — không block, dùng bởi `WorkerActivationService` khi warm-start.
- Thêm method `int capacityPerTopic()` — dùng cho `StreamLifecycleManager.computeBuffer()`.
- Đổi tên field `capacityPerTopic` → public getter.

### 4.3. `jobgateway/session/LockExtender.java` → GIỮ NGUYÊN

Không đổi — vẫn renew lock cho job nằm trong `PendingJobQueue`.

### 4.4. `jobgateway/service/impl/JobGatewayCommandServiceImpl.java` → SỬA

**Signature cũ**:

```java
void complete(String sessionId, long jobKey, Map<String,Object> variables);
void fail(String sessionId, long jobKey, String msg, String details, Long backoffMs);
void throwBpmnError(String sessionId, long jobKey, String code, String msg, Map<String,Object> vars);
```

**Signature mới**:

```java
void complete(String workerId, UUID serviceId, UUID environmentId, long jobKey, Map<String,Object> variables);
void fail(String workerId, UUID serviceId, UUID environmentId, long jobKey, String msg, String details, Long backoffMs);
void throwBpmnError(String workerId, UUID serviceId, UUID environmentId, long jobKey, String code, String msg, Map<String,Object> vars);
```

**Logic**:

```java
@Override
public void complete(String workerId, UUID serviceId, UUID environmentId, long jobKey, Map<String,Object> variables) {
  try {
    jobs.complete(JobKey.of(jobKey), variables);
    // BỎ: sessions.onJobFinished(sessionId, jobKey)  ← không còn session
    jobProjectionWorkerContextUpserter.upsert(jobKey, workerId, serviceId, environmentId);
    realtime.publishWorkerStatus(environmentId, workerId, serviceId, "online", List.of(), Instant.now(), null, null, Map.of());
  } catch (RuntimeException e) {
    log.warn("job_complete_failed workerId={} jobKey={} error={}", workerId, jobKey, e.getMessage());
  }
}
```

Tương tự cho `fail`, `throwBpmnError`.

**Cần inject**: `JobProjectionWorkerContextUpserter`, `UiRealtimePublisher` (nếu chưa có).

### 4.5. `jobgateway/service/JobGatewayCommandService.java` → SỬA interface

Đồng bộ signature với impl (4.4).

### 4.6. `jobgateway/domain/model/WorkerRegistration.java`, `WorkerTopicGrant.java`, `WorkerId.java` → GIỮ NGUYÊN

Không đổi — vẫn dùng trong `WorkerActivationService`.

### 4.7. `jobgateway/integration/WorkerLifecyclePort.java` + `WorkerLifecycleAdapter.java` → GIỮ NGUYÊN

`register()`, `heartbeat()`, `markDisconnected()` vẫn dùng.

`WorkerActivationService` sẽ gọi:

- `workerLifecycle.heartbeat(workerId, serviceId, environmentId, metadata, now)` mỗi lần `/activate`.
- Không cần `register()` (đã có trong `WorkerRepository.register` — hoặc gọi khi `findActive` miss).

Thực tế: dùng `WorkerCommandServiceImpl.register()` (đã có) khi miss, hoặc `refreshHeartbeat()` khi hit. `WorkerActivationService`:

```java
if (workerRepository.findActiveById(workerId).isEmpty()) {
  workerCommandService.register(new RegisterWorkerRequest(...));
} else {
  workerCommandService.refreshHeartbeat(new RefreshWorkerHeartbeatRequest(...));
}
```

### 4.8. `jobgateway/integration/ServiceCredentialAuthenticationPort` + adapter → GIỮ NGUYÊN

Vẫn dùng để auth API key (qua `ApiKeyAuthenticationFilter` đã có).

### 4.9. `jobgateway/integration/ServiceWorkerAuthorizationPort` + adapter → GIỮ NGUYÊN

Vẫn dùng, gọi từ `WorkerGrantResolver`.

### 4.10. `jobgateway/integration/WorkerLiveStatsPort` + `WorkerLiveStatsAdapter` → SỬA

Đổi nguồn dữ liệu: bỏ `WorkerSessionRegistry.findByServiceId`. Thay bằng:

- `WorkerRepository.findActiveWorkers()` (đã có) — lấy danh sách worker theo serviceId.
- `inFlight` per service: dùng `InFlightTracker` mới (xem 3.6 trong file này — hoặc tách riêng).

**Tạo mới**: `jobgateway/session/InFlightTracker.java` — `ConcurrentMap<UUID serviceId, AtomicInteger>`:

- `increment(serviceId, n)` khi `/activate` trả job.
- `decrement(serviceId, 1)` khi `/complete` / `/fail` / `/bpmn-error` thành công.
- `current(serviceId)` — đọc cho `WorkerLiveStatsPort`.

### 4.11. `WorkerRosterAdapter` (trong `realtime/integration/adapter/`) → GIỮ NGUYÊN

Vẫn đọc từ `WorkerRepository.findActiveWorkers()`.

### 4.12. `application.yml` → SỬA

Bỏ:

```yaml
platform.worker-ws.*  # toàn bộ block
```

Thêm:

```yaml
platform:
  sdk:
    long-poll:
      default-timeout-ms: 30000          # worker mặc định nếu không set
      max-timeout-ms: 60000              # clamp
      max-jobs-per-call: 100             # clamp
      grant-cache-ttl-ms: 30000
      purgatory-scan-interval-ms: 1000   # timeout worker quét
      buffer-slack-percent: 20           # dùng trong computeBuffer: total * (100 + 20)/100
```

### 4.13. `application-{dev,staging,production}.yml` → KIỂM TRA

Bỏ override `platform.worker-ws.*` nếu có. Thêm override `platform.sdk.long-poll.*` nếu cần.

### 4.14. `WorkerWebSocketConfig` → XÓA (đã ở mục 2)

### 4.15. `ApplicationSecurityConfig` → KHÔNG SỬA

`/api/v1/sdk/jobs/**` sẽ được `ApiKeyAuthenticationFilter` xử lý tự động (filter chạy cho mọi request, tự bỏ qua nếu không có `X-Api-Key`).

---

## 5. Thiết kế `JobPurgatory` (chi tiết)

### 5.1. Cấu trúc

```java
@Component
public class JobPurgatory {

  private final ConcurrentMap<String, PurgatoryTopic> topics = new ConcurrentHashMap<>();

  public DeliverResult deliver(ActivatedJob job) {
    PurgatoryTopic topic = topics.get(job.topicName().value());
    if (topic == null) return DeliverResult.NO_WAITER;
    return topic.matchAndDeliver(job);
  }

  public void suspend(PurgatorySlot slot) {
    for (String topic : slot.topics()) {
      topics.computeIfAbsent(topic, PurgatoryTopic::new).enqueue(slot);
    }
  }

  public void removeByPrincipal(UUID serviceId) {
    topics.values().forEach(t -> t.removeByServiceId(serviceId));
  }

  public int waitingWorkerCount(String topic) {
    PurgatoryTopic t = topics.get(topic);
    return t == null ? 0 : t.waitingSlotCount();
  }

  public enum DeliverResult { DELIVERED, NO_WAITER }
}
```

### 5.2. `PurgatoryTopic.matchAndDeliver(job)`

```java
public DeliverResult matchAndDeliver(ActivatedJob job) {
  lock.lock();
  try {
    // Duyệt FIFO, tìm slot đầu tiên còn capacity và còn hạn
    Iterator<PurgatorySlot> it = waiting.iterator();
    while (it.hasNext()) {
      PurgatorySlot slot = it.next();
      if (slot.isExpired()) { it.remove(); slot.result().setResult(emptyResponse()); continue; }
      if (!slot.accepts(job.topicName().value())) continue;
      if (!slot.tryConsume(1)) continue;

      slot.buffer().add(job);
      if (slot.remainingCapacity() == 0) {
        it.remove();
        slot.result().setResult(new ActivateJobsResponse(slot.drainBuffer()));
      }
      return DeliverResult.DELIVERED;
    }
    return DeliverResult.NO_WAITER;
  } finally {
    lock.unlock();
  }
}
```

**Lưu ý**: slot có buffer nhỏ (vd 5-10 job) để "chờ thêm" — giảm round-trip khi burst job. Nếu worker yêu cầu 100 job và 10 job đến cùng lúc, ta có thể chờ 50ms để gom thêm. Có thể bỏ buffer, trả ngay khi có 1 job (đơn giản). **Chọn**: **không buffer** — trả ngay khi `remainingCapacity > 0` và `buffer.size() >= 1` (tức là trả ngay). Đơn giản, khớp Zeebe semantic (ActivateJobs trả ngay khi có ≥ 1 job).

### 5.3. `PurgatorySlot`

```java
public final class PurgatorySlot {
  private final DeferredResult<ActivateJobsResponse> result;
  private final Set<String> topics;
  private final UUID serviceId;
  private final Instant deadline;
  private final AtomicInteger remaining;
  private final List<ActivatedJob> buffer = new ArrayList<>(); // synchronized by lock

  public boolean tryConsume(int n) {
    while (true) {
      int cur = remaining.get();
      if (cur < n) return false;
      if (remaining.compareAndSet(cur, cur - n)) return true;
    }
  }

  public boolean isExpired() { return Instant.now().isAfter(deadline); }
  public boolean accepts(String topic) { return topics.contains(topic); }
}
```

### 5.4. `PurgatoryTimeoutWorker`

```java
@Scheduled(fixedDelayString = "${platform.sdk.long-poll.purgatory-scan-interval-ms:1000}")
public void expire() {
  jobPurgatory.expireAll();  // duyệt từng topic, setResult(empty) cho slot hết hạn
}
```

### 5.5. `WorkerActivationServiceImpl.activate()`

```java
public DeferredResult<ActivateJobsResponse> activate(ActivateJobsRequest req, ActorPrincipal principal) {
  // 1. Validate
  List<String> topics = req.topics();
  if (topics == null || topics.isEmpty()) throw BusinessException(VALIDATION_ERROR, "topics required");
  int maxJobs = clamp(req.maxJobs(), 1, MAX_JOBS_PER_CALL);
  long timeoutMs = clamp(req.timeoutMs(), 1000, MAX_TIMEOUT_MS);

  // 2. Auth + grants
  ServicePrincipal servicePrincipal = new ServicePrincipal(ServiceId.of(principal.actorId()), ..., principal.environmentId(), ...);
  List<WorkerTopicGrant> grants = grantResolver.evaluate(servicePrincipal, topics);
  Set<String> grantedTopics = grants.stream().filter(WorkerTopicGrant::granted).map(...).collect(toSet());
  if (grantedTopics.isEmpty()) throw BusinessException(SERVICE_NOT_AUTHORIZED, ...);

  // 3. Register/heartbeat worker
  String workerId = req.workerId();
  if (workerRepository.findActiveById(workerId).isEmpty()) {
    workerCommandService.register(new RegisterWorkerRequest(workerId, serviceId, envId, serviceName, grantedTopics, maxJobs, timeoutMs, metadata, now));
  } else {
    workerCommandService.refreshHeartbeat(new RefreshWorkerHeartbeatRequest(workerId, serviceId, envId, metadata, now));
  }

  // 4. Đảm bảo stream đang mở cho các topic
  streamLifecycle.ensureStreamsFor(grantedTopics);

  // 5. Thử lấy từ PendingJobQueue (nếu worker cũ còn job tồn)
  List<ActivatedJob> immediate = new ArrayList<>();
  for (String topic : grantedTopics) {
    while (immediate.size() < maxJobs) {
      var queued = pendingQueue.poll(topic);
      if (queued == null) break;
      immediate.add(queued.job());
    }
  }
  if (!immediate.isEmpty()) {
    inFlightTracker.increment(serviceId, immediate.size());
    return completedDeferred(immediate);
  }

  // 6. Không có job → suspend trong purgatory
  DeferredResult<ActivateJobsResponse> deferred = new DeferredResult<>(timeoutMs);
  deferred.onTimeout(() -> deferred.setResult(new ActivateJobsResponse(List.of())));
  deferred.onCompletion(() -> {
    ActivateJobsResponse r = deferred.getResult();
    if (r != null && !r.jobs().isEmpty()) {
      inFlightTracker.increment(serviceId, r.jobs().size());
      realtime.publishWorkerStatus(envId, workerId, serviceId, "online", grantedTopics, now, null, maxJobs, Map.of());
    }
  });

  PurgatorySlot slot = new PurgatorySlot(deferred, grantedTopics, serviceId, now.plusMillis(timeoutMs), maxJobs);
  jobPurgatory.suspend(slot);
  return deferred;
}
```

**Lưu ý**: `deferred.onCompletion` được gọi khi `setResult` hoặc timeout — dùng để increment in-flight.

### 5.6. `StreamLifecycleManager.computeBuffer()`

```java
private int computeBuffer() {
  int waitingWorkers = registry.activeTopics().contains(topic)
      ? jobPurgatory.waitingWorkerCount(topic)
      : 0;
  int estimatedMaxJobs = waitingWorkers * 10;  // ước lượng
  int slack = Math.max(10, estimatedMaxJobs / 5);
  return Math.max(50, estimatedMaxJobs + slack);
}
```

Đơn giản hơn: hằng số `buffer = 1000` (hoặc configurable). Không cần tính động phức tạp vì PendingJobQueue đã hấp thụ burst.

### 5.7. `ApiKeyAuthenticationFilter` → KHÔNG SỬA

Đã có ở `integration/web/ApiKeyAuthenticationFilter`. Nó sẽ tự chạy cho `/api/v1/sdk/jobs/**`, set `ActorPrincipal` vào `SecurityContext`.

`WorkerJobActivationController` lấy principal qua `actorContext.requireCurrentActor()`.

---

## 6. Cross-module dependency

### 6.1. `JobGatewayCommandServiceImpl` cần

- `JobProjectionWorkerContextUpserter` (mới — mục 3.6).
- `UiRealtimePublisher` (đã có).
- Không còn `WorkerSessionService` — đã xóa.

### 6.2. `StreamLifecycleManager` cần

- `JobPurgatory` (mới).
- `PendingJobQueue` (đã có).
- `LockExtender` (đã có, bean riêng).
- Bỏ `WorkerSessionRegistry`, `WorkerSession`, `WorkerMetricsThrottle`.

### 6.3. `WorkerLiveStatsAdapter` cần

- `WorkerRepository` (đã có).
- `InFlightTracker` (mới) — hoặc đọc từ `WorkerRepository.metadata()` nếu muốn giữ 1 nguồn. **Chọn** `InFlightTracker` cho đơn giản, tách khỏi Redis.

### 6.4. `IntegrationServiceWorkerCountPort` + `IntegrationServiceTopicWorkerCountPort` → KHÔNG ĐỔI

Đã đọc từ `WorkerRepository.findActiveWorkers()`. Vẫn đúng.

---

## 7. Kiểm thử

| Loại                     | Cách kiểm tra                                                                                                                                                                                         |
| ------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Unit `JobPurgatory`     | Slot FIFO, `tryConsume` atomic, timeout setResult(empty), `removeByPrincipal`.                                                                                                                      |
| Integration `/activate` | 2 worker long-poll; produce 3 job → worker 1 nhận cả 3 (FIFO), worker 2 timeout.                                                                                                                     |
| Integration `/complete` | Worker 1 nhận job → gọi `/complete` → Zeebe mock nhận command, `job_projection.locked_by_service_id` upsert.                                                                                   |
| Backpressure (thread)     | 10,000 worker long-poll đồng thời, assert Tomcat `busyThreads` không tăng vọt (dùng `TomcatMetrics`). Chỉ có `maxThreads` thread xử lý `/activate` ban đầu, sau đó giải phóng. |
| Timeout                   | Worker long-poll 30s, không có job → nhận response `{jobs: []}` đúng hạn.                                                                                                                      |
| Grant deny                | Worker request topic không được cấp → 403 `SERVICE_NOT_AUTHORIZED`.                                                                                                                             |
| Reconnect                 | Worker crash giữa chừng → in-flight tracker không âm; job sau bị timeout lock và Zeebe redeliver.                                                                                                |
| Real-time UI              | `/api/v1/ui/ws` nhận event `worker.status` khi worker online / complete / fail.                                                                                                                    |

---

## 8. Rollback plan

1. Code cũ (WebSocket) giữ branch `legacy/worker-websocket`.
2. Deploy Core mới (long-poll) + SDK mới (hỗ trợ long-poll). Nếu lỗi:
   - Deploy Core cũ → SDK cũ vẫn kết nối được.
   - Hoặc giữ Core mới, nhưng **SDK phải** dùng long-poll.
3. Không cho phép mixed mode (WS + long-poll đồng thời) — chọn 1.
4. Feature flag `platform.sdk.transport=long-poll|websocket` — nếu muốn giữ 2 mode song song:
   - Giữ `WorkerWebSocketConfig` + `WorkerWebSocketHandler` cũ.
   - Điều kiện `@ConditionalOnProperty(name = "platform.sdk.transport", havingValue = "websocket")`.
   - `WorkerActivationController` `@ConditionalOnProperty(name = "platform.sdk.transport", havingValue = "long-poll", matchIfMissing = true)`.
   - **Khuyến nghị**: xoá hẳn WS, không mixed mode, vì mục tiêu là đơn giản hoá.

---

## 9. Checklist cho agent

- [ ] Xoá toàn bộ file trong mục 2.
- [ ] Tạo `WorkerJobActivationController`, `WorkerJobCommandController` (mục 3.1).
- [ ] Tạo DTO request/response (mục 3.2).
- [ ] Tạo `WorkerActivationService` + impl (mục 3.3).
- [ ] Tạo `JobPurgatory` + `PurgatoryTopic` + `PurgatorySlot` + `PurgatoryTimeoutWorker` (mục 3.4).
- [ ] Tạo `WorkerGrantResolver` + `InFlightTracker` + `JobProjectionWorkerContextUpserter` (mục 3.5, 3.6).
- [ ] Sửa `StreamLifecycleManager` (mục 4.1).
- [ ] Sửa `PendingJobQueue` (mục 4.2).
- [ ] Sửa `JobGatewayCommandService` + impl (mục 4.4, 4.5).
- [ ] Sửa `WorkerLiveStatsAdapter` (mục 4.10).
- [ ] Cập nhật `application.yml` (mục 4.12).
- [ ] Không xoá `ApiKeyAuthenticationFilter`, `ActorContextPort`, `WorkerRepository`, `LockExtender`.
- [ ] Verify không còn import `WsMessages`, `WorkerSession`, `WorkerSessionRegistry`, `WorkerWebSocketHandler` trong bất kỳ file nào (grep).
- [ ] `mvn clean compile` pass.
- [ ] Test manual: `curl -X POST /api/v1/sdk/jobs/activate -H "X-Api-Key: ..." -d '{"topics":["t1"],"maxJobs":5,"timeoutMs":10000}'` — verify timeout trả về `{jobs:[]}`.
- [ ] Test manual: start Zeebe + produce 1 job vào topic `t1`, gọi `/activate` → nhận job trong < 100ms.
