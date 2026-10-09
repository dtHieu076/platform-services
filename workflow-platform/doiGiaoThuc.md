
# Skill: Chuyển đổi giao thức Worker ↔ Core từ HTTP Long-Poll sang WebSocket

> **Mục đích tài liệu:** Đây là căn cứ kỹ thuật thống nhất để bất kỳ AI/developer nào nhận được `core.txt` và `sdk.txt` đều hiểu rõ:
>
> - Hiện trạng đang là gì
> - Cần thay đổi những file nào
> - Protocol giữa Core và SDK ra sao
> - Thứ tự triển khai và tiêu chí nghiệm thu
>
> Tài liệu KHÔNG bao gồm phần frontend real-time (sẽ có skill riêng).

---

## 1. Bối cảnh

### 1.1. Hiện trạng

Worker SDK đang dùng cơ chế **HTTP long-poll** để lấy job từ Core:

```
Worker ──HTTP GET /api/v1/sdk/jobs/fetch──► Core ──gRPC ActivateJobs──► Zeebe
```

Với mỗi worker:

- Vòng lặp `HttpLongPollJobSource.run()` liên tục gọi fetch.
- Nếu response rỗng → sleep `pollInterval` (mặc định 1s) → gọi lại.
- Mỗi fetch = M gRPC calls (M = số topic mà worker subscribe).

### 1.2. Vấn đề

Với N worker × M topic:

| Chỉ số                          | Công thức    | Ví dụ N=500, M=5, T=1s |
| --------------------------------- | -------------- | ------------------------ |
| HTTP req/s đến Core             | N/T            | 500                      |
| gRPC calls/s đến Zeebe          | N×M/T         | 2500                     |
| Auth + DB check/s                 | N/T            | 500                      |
| Tomcat thread chiếm đồng thời | N × latency/T | 50-400 (dao động)      |

Hệ quả quan sát được:

- **ForkJoinPool.commonPool** (3-16 thread) bị exhaust vì `activateInParallel` dùng `CompletableFuture.supplyAsync` không có executor riêng.
- **Tomcat thread pool** (200) bị chiếm lâu → accept queue đầy → worker nhận `ConnectException`.
- Worker thấy "mạng đứt" nhưng thực chất là **thread starvation trên Core**.
- Vòng xoáy tử thần: Core chậm → worker timeout → retry ngay → Core càng chậm.

### 1.3. Mục tiêu

Chuyển transport Worker ↔ Core từ HTTP long-poll sang WebSocket, giữ nguyên semantics **worker-driven pull** (worker vẫn là bên báo capacity, Core không tự fetch khi không có worker sẵn sàng).

Kỳ vọng:

| Chỉ số                 | Trước      | Sau                               |
| ------------------------ | ------------ | --------------------------------- |
| HTTP req/s đến Core    | N/T          | ~0 (chỉ khi complete/fail)       |
| Auth + DB check/s        | N/T          | ~0 (chỉ 1 lần/session)          |
| gRPC calls/s đến Zeebe | N×M/T       | N×M/T × (chỉ khi có capacity) |
| Latency push job         | 0-1s         | < 50ms                            |
| Tomcat thread cho worker | N (blocking) | N (WS handler)                    |

**Lưu ý:** WebSocket không giảm gRPC calls trong trường hợp worker luôn có capacity. Nhưng giảm mạnh overhead lặp lại (auth, DB, HTTP framing, thread contention).

---

## 2. Nguyên tắc thiết kế

1. **Giữ nguyên semantics pull.** Worker vẫn là bên khởi xướng fetch. Core chỉ fetch khi worker báo có slot.
2. **Không để Core tự fetch.** Lý do: lock deadline của Zeebe bắt đầu đếm từ lúc `ActivateJobs` trả về, không phải từ lúc worker nhận job.
3. **Backpressure ở tầng application.** Core theo dõi `reportedCapacity - inFlightJobs` để quyết định fetch.
4. **Fallback an toàn.** Giữ `HttpLongPollJobSource` trong 1-2 tháng đầu, có config flag để switch.
5. **Không đổi `JobSource` interface.** Chỉ thêm impl mới, không phá vỡ abstraction hiện tại.
6. **Không đổi `JobHandler`, `JobResult`, `Job` API.** Chỉ đổi transport, không đổi business contract.

---

## 3. Kiến trúc mới

### 3.1. Sơ đồ

```
┌──────────────────────────────────────────────────────────────────┐
│                          Worker SDK                              │
│                                                                  │
│  ┌──────────────────┐    ┌──────────────────┐                    │
│  │ JobWorkerBuilder │───►│ WebSocketJobSource│                   │
│  └──────────────────┘    └────────┬─────────┘                    │
│                                   │                              │
│                          ┌────────▼─────────┐                    │
│                          │ JobDispatcher    │                    │
│                          └────────┬─────────┘                    │
│                                   │                              │
│                    onJobReceived  │  reportCapacity(slots)       │
│                                   │                              │
└───────────────────────────────────┼──────────────────────────────┘
                                    │
                    WebSocket (1 connection/worker)
                                    │
┌───────────────────────────────────▼──────────────────────────────┐
│                          Platform Core                           │
│                                                                  │
│  ┌──────────────────────┐   ┌──────────────────────────┐         │
│  │ WorkerWebSocketHandler│──►│ WorkerSessionRegistry    │         │
│  └──────────────────────┘   └──────────┬───────────────┘         │
│                                        │                         │
│                                        ▼                         │
│                          ┌──────────────────────────┐            │
│                          │ FetchCoordinator         │            │
│                          │ - on capacity reported   │            │
│                          │ - check requestableSlots │            │
│                          │ - call Zeebe ActivateJobs│            │
│                          │ - push via WS            │            │
│                          └──────────┬───────────────┘            │
│                                     │                            │
│                                     ▼                            │
│                          ┌──────────────────────────┐            │
│                          │ ZeebeJobCommandAdapter   │            │
│                          │ (existing, unchanged)    │            │
│                          └──────────────────────────┘            │
└──────────────────────────────────────────────────────────────────┘
```

### 3.2. Luồng happy path

```
1.  Worker mở WebSocket tới Core
2.  Worker gửi: { type: "register", workerId, topics, maxJobsActive, ... }
3.  Core trả:   { type: "registered", sessionId, grantedTopics, rejectedTopics }
4.  Worker gửi: { type: "capacity", availableSlots: 10 }
5.  Core nhận → FetchCoordinator.tryFetchFor(session)
6.  FetchCoordinator gọi Zeebe ActivateJobs cho từng topic (với slots đã chia)
7.  Zeebe trả về job → Core push: { type: "job", jobKey, topic, variables, deadline }
8.  Worker xử lý job → gửi: { type: "complete", jobKey, variables }
9.  Core gọi Zeebe CompleteJob
10. Worker xử lý xong → gửi: { type: "capacity", availableSlots: 1 }
11. Lặp lại từ bước 5
```

---

## 4. Protocol specification

### 4.1. WebSocket endpoint

```
GET /api/v1/sdk/workers/ws
Headers:
  X-Api-Key: <raw api key>
  X-Environment: <env code>
  Upgrade: websocket
  Connection: Upgrade
```

Core xác thực API key qua `ApiKeyAuthenticationFilter` hiện có. Nếu OK → upgrade thành WebSocket.

### 4.2. Message format

Tất cả message dùng JSON. Có trường `type` để phân biệt.

### 4.3. Message types — Worker → Core

| Type           | Payload                                                                       | Khi nào gửi                                      |
| -------------- | ----------------------------------------------------------------------------- | -------------------------------------------------- |
| `register`   | `workerId`, `topics[]`, `maxJobsActive`, `jobTimeoutMs`, `metadata` | Ngay sau khi WS mở                                |
| `capacity`   | `availableSlots`                                                            | Sau mỗi lần job hoàn thành, hoặc sau register |
| `complete`   | `jobKey`, `variables`                                                     | Job xử lý thành công                           |
| `fail`       | `jobKey`, `errorMessage`, `errorDetails`, `retryBackoffMs`            | Job thất bại tạm thời                          |
| `bpmn-error` | `jobKey`, `errorCode`, `errorMessage`, `variables`                    | Job lỗi nghiệp vụ                               |
| `heartbeat`  | `activeJobKeys[]`                                                           | Mỗi 30s để extend deadline                      |
| `deregister` | `reason`                                                                    | Trước khi đóng WS                              |

### 4.4. Message types — Core → Worker

| Type                     | Payload                                                                  | Khi nào gửi                                                        |
| ------------------------ | ------------------------------------------------------------------------ | -------------------------------------------------------------------- |
| `registered`           | `sessionId`, `grantedTopics[]`, `rejectedTopics[]`, `serverTime` | Sau khi nhận`register`                                            |
| `job`                  | `jobKey`, `topic`, `variables`, `deadline`, `retryCount`       | Khi Zeebe trả job                                                   |
| `ping`                 | (empty)                                                                  | Mỗi 30s để check health                                           |
| `shutdown`             | `reason`, `gracePeriodMs`                                            | Core pod sắp tắt                                                   |
| `re-register-required` | `reason`                                                               | Platform yêu cầu worker đăng ký lại (VD: registry TTL expired) |

### 4.5. Error handling

Nếu Core không xác thực được API key → đóng WS với close code `4401`.
Nếu worker gửi message không hợp lệ → Core log + đóng WS với close code `4400`.
Nếu worker không pong sau 2 lần ping → Core đóng WS với close code `4408`.

---

## 5. Thay đổi phía SDK

### 5.1. File cần sửa

| File                                            | Loại               | Ghi chú                                           |
| ----------------------------------------------- | ------------------- | -------------------------------------------------- |
| `worker/lifecycle/HttpLongPollJobSource.java` | Giữ nguyên        | Fallback, không xóa                              |
| `worker/lifecycle/WebSocketJobSource.java`    | **TẠO MỚI** | Impl chính                                        |
| `api/JobSource.java`                          | Sửa                | Thêm method`reportCapacity(int slots)`          |
| `worker/JobWorkerBuilder.java`                | Sửa                | Chọn impl theo`JobSourceMode`                   |
| `worker/config/JobSourceMode.java`            | Sửa                | Thêm enum`WEBSOCKET`                            |
| `client/WorkflowPlatformConfig.java`          | Sửa                | Thêm config WS                                    |
| `worker/lifecycle/JobDispatcher.java`         | Sửa                | Gọi`jobSource.reportCapacity(...)` sau mỗi job |
| `worker/lifecycle/ThreadPoolManager.java`     | Sửa                | Expose`availableCapacity()` (đã có)           |
| `worker/lifecycle/HeartbeatLoop.java`         | Sửa                | Chuyển sang gửi heartbeat qua WS                 |
| `worker/resilience/ReconnectStrategy.java`    | Giữ nguyên        | Dùng cho WS reconnect                             |
| `worker/resilience/BackoffPolicy.java`        | Giữ nguyên        |                                                    |
| `worker/resilience/CircuitBreaker.java`       | Giữ nguyên        |                                                    |
| `worker/lifecycle/GracefulShutdown.java`      | Sửa                | Gửi`deregister` trước khi đóng WS           |
| `worker/ws/`                                  | **TẠO MỚI** | Package chứa WebSocket utilities                  |
| `worker/ws/WsMessage.java`                    | **TẠO MỚI** | POJO cho message                                   |
| `worker/ws/WsMessageSerializer.java`          | **TẠO MỚI** | JSON serialize/deserialize                         |
| `worker/ws/WsSessionState.java`               | **TẠO MỚI** | Track session state                                |

### 5.2. Contract chi tiết của `JobSource` (sửa)

```java
public interface JobSource {
    void start(Consumer<Job> onJobReceived);
    void stop();
    boolean awaitStop(Duration timeout) throws InterruptedException;
    boolean isRunning();

    /**
     * MỚI: Worker báo cho source biết còn bao nhiêu slot trống.
     * Với HTTP long-poll: có thể no-op (source tự poll).
     * Với WebSocket: gửi message "capacity" lên Core.
     *
     * @param availableSlots số job còn có thể nhận thêm
     */
    default void reportCapacity(int availableSlots) {
        // no-op by default
    }
}
```

### 5.3. Contract của `WebSocketJobSource`

Trách nhiệm:

- Mở WebSocket tới `/api/v1/sdk/workers/ws` với headers `X-Api-Key`, `X-Environment`.
- Gửi `register` ngay sau khi mở.
- Nhận `registered` → lưu `sessionId`, `grantedTopics`.
- Nhận `job` → đẩy vào callback `onJobReceived`.
- Nhận `ping` → trả `pong`.
- Nhận `shutdown` → ngừng nhận job mới, chờ job đang chạy xong.
- Gửi `capacity` khi `reportCapacity(slots)` được gọi.
- Gửi `complete`/`fail`/`bpmn-error` khi handler trả kết quả.
- Gửi `heartbeat` mỗi 30s với `activeJobKeys`.
- Reconnect khi WS đóng: dùng `ReconnectStrategy` + `BackoffPolicy` hiện có.
- Khi reconnect: gửi `register` lại (session cũ bị bỏ).

### 5.4. Thay đổi trong `JobDispatcher`

Hiện tại:

```java
private void processOne(Job job) {
    try (var scope = ...) {
        JobResult result = invokeHandler(job);
        reportResult(job, result);
    } finally {
        activeJobKeys.remove(jobKey);
        pool.jobFinished();
    }
}
```

Sửa thành:

```java
private void processOne(Job job) {
    try (var scope = ...) {
        JobResult result = invokeHandler(job);
        reportResult(job, result);
    } finally {
        activeJobKeys.remove(jobKey);
        pool.jobFinished();

        // MỚI: báo capacity cho source
        // Với WebSocket, source sẽ gửi message "capacity" lên Core
        // Với long-poll, source no-op
        jobSource.reportCapacity(pool.availableCapacity());
    }
}
```

**Lưu ý:** `JobDispatcher` cần tham chiếu tới `JobSource` để gọi `reportCapacity`. Hiện tại `JobDispatcher` không có tham chiếu này → cần thêm vào constructor.

### 5.5. Message classes

```java
// worker/ws/WsMessage.java
public sealed interface WsMessage
    permits WsRegister, WsCapacity, WsComplete, WsFail, WsBpmnError,
            WsHeartbeat, WsDeregister, WsRegistered, WsJob, WsPing,
            WsShutdown, WsReRegisterRequired {}

public record WsRegister(String workerId, List<String> topics, int maxJobsActive,
                          long jobTimeoutMs, Map<String,Object> metadata) implements WsMessage {}

public record WsCapacity(int availableSlots) implements WsMessage {}

public record WsComplete(long jobKey, Map<String,Object> variables) implements WsMessage {}

public record WsFail(long jobKey, String errorMessage, String errorDetails,
                     Long retryBackoffMs) implements WsMessage {}

public record WsBpmnError(long jobKey, String errorCode, String errorMessage,
                           Map<String,Object> variables) implements WsMessage {}

public record WsHeartbeat(List<Long> activeJobKeys) implements WsMessage {}

public record WsDeregister(String reason) implements WsMessage {}

public record WsRegistered(String sessionId, List<String> grantedTopics,
                            List<RejectedTopic> rejectedTopics, Instant serverTime) implements WsMessage {}

public record WsJob(long jobKey, String topic, Map<String,Object> variables,
                    Instant deadline, Integer retryCount) implements WsMessage {}

public record WsPing() implements WsMessage {}

public record WsShutdown(String reason, long gracePeriodMs) implements WsMessage {}

public record WsReRegisterRequired(String reason) implements WsMessage {}
```

### 5.6. Config mới trong `WorkflowPlatformConfig`

```java
public final class WorkflowPlatformConfig {
    // ... existing fields

    private final JobSourceMode mode;                    // đã có, thêm WEBSOCKET value
    private final Duration wsHeartbeatInterval;          // default 30s
    private final Duration wsReconnectInitialDelay;      // default 1s
    private final Duration wsReconnectMaxDelay;          // default 30s
    private final Duration wsPingTimeout;                // default 10s
    private final int wsMessageBufferSize;               // default 64 KB
    // getters, builder methods
}
```

`JobSourceMode` thêm:

```java
public enum JobSourceMode {
    HTTP_LONG_POLL,
    WEBSOCKET     // MỚI
}
```

### 5.7. Wiring trong `JobWorkerBuilder`

```java
private JobSource createJobSource(WorkerConfig config, ThreadPoolManager pool,
                                   ReconnectStrategy reconnect, CircuitBreaker circuit) {
    return switch (mode) {
        case WEBSOCKET -> new WebSocketJobSource(
            config, jobOps, heartbeatOps, workerOps,
            pool, reconnect, circuit, variableConverter,
            wsConfig);
        case HTTP_LONG_POLL -> new HttpLongPollJobSource(
            config, jobOps, pool, reconnect, circuit, variableConverter);
    };
}
```

---

## 6. Thay đổi phía Core

### 6.1. File cần sửa

| File                                                                     | Loại                      | Ghi chú                                                  |
| ------------------------------------------------------------------------ | -------------------------- | --------------------------------------------------------- |
| `jobgateway/interfaces/rest/JobGatewayController.java`                 | Sửa                       | Không thêm gì — giữ REST cho complete/fail/heartbeat |
| `jobgateway/interfaces/ws/WorkerWebSocketHandler.java`                 | **TẠO MỚI**        | Xử lý WS endpoint                                       |
| `jobgateway/interfaces/ws/WorkerWebSocketConfig.java`                  | **TẠO MỚI**        | Spring WS config                                          |
| `jobgateway/application/ws/WorkerSessionRegistry.java`                 | **TẠO MỚI**        | Quản lý session                                         |
| `jobgateway/application/ws/WorkerSession.java`                         | **TẠO MỚI**        | State của 1 worker                                       |
| `jobgateway/application/ws/FetchCoordinator.java`                      | **TẠO MỚI**        | Điều phối fetch                                        |
| `jobgateway/application/ws/WsMessageMapper.java`                       | **TẠO MỚI**        | Map WS message ↔ DTO                                     |
| `jobgateway/application/usecase/FetchJobsHandler.java`                 | Sửa                       | Có thể giữ cho fallback HTTP                           |
| `jobgateway/application/usecase/RegisterWorkerHandler.java`            | Sửa                       | Thêm method cho WS context                               |
| `jobgateway/infrastructure/platform/NoopActiveJobRegistryAdapter.java` | **SỬA QUAN TRỌNG** | Extend deadline thật                                     |
| `jobgateway/infrastructure/platform/ZeebeJobCommandAdapter.java`       | Sửa                       | Thêm method extendDeadline                               |
| `platform/security/config/SecurityConfig.java`                         | Sửa                       | Cho phép WS endpoint                                     |
| `application.yml`                                                      | Sửa                       | Thêm config WS                                           |

### 6.2. `WorkerWebSocketHandler`

```java
public final class WorkerWebSocketHandler extends TextWebSocketHandler {

    private final WorkerSessionRegistry registry;
    private final FetchCoordinator coordinator;
    private final ServiceCredentialAuthenticationPort auth;
    private final WsMessageMapper mapper;
    private final ObjectMapper objectMapper;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        // Chưa làm gì — chờ message register
        // Có thể set timeout: nếu 10s không register → đóng
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        WsMessage msg = mapper.parse(message.getPayload());

        switch (msg) {
            case WsRegister r -> handleRegister(session, r);
            case WsCapacity c -> coordinator.onCapacity(session.getId(), c.availableSlots());
            case WsComplete c -> handleComplete(session, c);
            case WsFail f -> handleFail(session, f);
            case WsBpmnError e -> handleBpmnError(session, e);
            case WsHeartbeat h -> coordinator.onHeartbeat(session.getId(), h.activeJobKeys());
            case WsDeregister d -> handleDeregister(session, d);
            case WsPong p -> { /* mark alive */ }
            default -> {
                log.warn("Unknown message type from session {}", session.getId());
                session.close(CloseStatus.BAD_DATA);
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        registry.remove(session.getId());
    }

    private void handleRegister(WebSocketSession session, WsRegister r) {
        // 1. Lấy service principal từ session attributes (đã auth ở handshake)
        var principal = (AuthenticatedService) session.getAttributes().get("principal");

        // 2. Evaluate topic grants
        var grants = authorization.evaluateTopicGrants(principal, parseTopics(r.topics()));
        var granted = grants.stream().filter(WorkerTopicGrant::granted).map(...).toList();

        // 3. Tạo session state
        var workerSession = new WorkerSession(
            session.getId(), r.workerId(), principal, granted,
            r.maxJobsActive(), r.jobTimeoutMs(), session);

        registry.register(workerSession);

        // 4. Gửi registered
        send(session, new WsRegistered(
            session.getId(), granted, rejected, Instant.now()));

        // 5. Báo coordinator để fetch nếu worker báo capacity
        // (không fetch ngay — chờ capacity message)
    }
}
```

### 6.3. `WorkerSession`

```java
public final class WorkerSession {
    private final String sessionId;
    private final String workerId;
    private final AuthenticatedService principal;
    private final Set<String> grantedTopics;
    private final int maxJobsActive;
    private final long jobTimeoutMs;
    private final WebSocketSession ws;

    private final AtomicInteger reportedCapacity = new AtomicInteger(0);
    private final AtomicInteger inFlightJobs = new AtomicInteger(0);
    private final Set<Long> activeJobKeys = ConcurrentHashMap.newKeySet();
    private final AtomicLong lastHeartbeatAt = new AtomicLong(0);
    private final AtomicBoolean closed = new AtomicBoolean(false);

    /** Slot thực sự có thể fetch thêm. */
    public int requestableSlots() {
        return Math.max(0, reportedCapacity.get() - inFlightJobs.get());
    }

    public void onCapacityReported(int slots) {
        reportedCapacity.set(Math.min(slots, maxJobsActive));
    }

    public void onJobDispatched(long jobKey) {
        inFlightJobs.incrementAndGet();
        activeJobKeys.add(jobKey);
    }

    public void onJobFinished(long jobKey) {
        inFlightJobs.decrementAndGet();
        activeJobKeys.remove(jobKey);
    }

    public void onHeartbeat(List<Long> keys) {
        lastHeartbeatAt.set(System.currentTimeMillis());
    }

    public void send(WsMessage message) throws IOException {
        String json = JsonMapper.writeValueAsString(message);
        ws.sendMessage(new TextMessage(json));
    }

    public void close(String reason) {
        if (closed.compareAndSet(false, true)) {
            try { ws.close(new CloseStatus(1000, reason)); } catch (IOException ignored) {}
        }
    }
}
```

### 6.4. `WorkerSessionRegistry`

```java
@Component
public final class WorkerSessionRegistry {
    private final ConcurrentMap<String, WorkerSession> sessions = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, String> workerIdToSession = new ConcurrentHashMap<>();

    public void register(WorkerSession session) {
        // Nếu workerId cũ đang có session, đóng session cũ
        String old = workerIdToSession.put(session.workerId(), session.sessionId());
        if (old != null && !old.equals(session.sessionId())) {
            WorkerSession oldSession = sessions.get(old);
            if (oldSession != null) {
                oldSession.close("replaced-by-new-session");
            }
            sessions.remove(old);
        }
        sessions.put(session.sessionId(), session);
    }

    public Optional<WorkerSession> find(String sessionId) {
        return Optional.ofNullable(sessions.get(sessionId));
    }

    public void remove(String sessionId) {
        WorkerSession removed = sessions.remove(sessionId);
        if (removed != null) {
            workerIdToSession.remove(removed.workerId(), sessionId);
            // Release in-flight jobs: mark as failed so Zeebe re-dispatches
            coordinator.onSessionClosed(removed);
        }
    }

    public Collection<WorkerSession> all() {
        return List.copyOf(sessions.values());
    }
}
```

### 6.5. `FetchCoordinator` — trái tim của thay đổi

```java
@Component
public final class FetchCoordinator {

    private final ZeebeJobCommandPort jobs;
    private final WorkerSessionRegistry registry;
    private final ExecutorService fetchExecutor;   // bounded, KHÔNG dùng ForkJoinPool

    public FetchCoordinator(ZeebeJobCommandPort jobs, WorkerSessionRegistry registry) {
        this.jobs = jobs;
        this.registry = registry;
        this.fetchExecutor = Executors.newFixedThreadPool(
            16,  // config
            new ThreadFactory() { /* named threads */ });
    }

    /**
     * Được gọi khi worker báo capacity.
     */
    public void onCapacity(String sessionId, int slots) {
        registry.find(sessionId).ifPresent(session -> {
            session.onCapacityReported(slots);
            tryFetchFor(session);
        });
    }

    private void tryFetchFor(WorkerSession session) {
        int requestable = session.requestableSlots();
        if (requestable <= 0) return;
        if (session.isClosed()) return;

        List<String> topics = List.copyOf(session.grantedTopics());
        int perTopic = Math.max(1, requestable / topics.size());

        for (String topic : topics) {
            int budget = Math.min(perTopic, requestable);
            if (budget <= 0) break;

            fetchExecutor.submit(() -> {
                try {
                    var activated = jobs.fetch(
                        List.of(TopicName.of(topic)),
                        MaxJobs.of(budget),
                        JobTimeout.of(session.jobTimeoutMs()),
                        LongPollTimeout.of(0)   // KHÔNG long-poll ở tầng Zeebe
                    );

                    if (activated.isEmpty()) {
                        return;
                    }

                    for (var job : activated) {
                        session.onJobDispatched(job.jobKey().value());
                    }

                    // Push jobs qua WS (tuần tự để giữ thứ tự)
                    for (var job : activated) {
                        session.send(toWsJob(job));
                    }
                } catch (Exception e) {
                    log.error("Fetch failed for session {} topic {}",
                        session.sessionId(), topic, e);
                    // Không retry ngay — chờ worker báo capacity tiếp theo
                }
            });
        }
    }

    /**
     * Khi worker complete/fail/bpmn-error job → gọi từ handler.
     */
    public void onJobFinished(String sessionId, long jobKey) {
        registry.find(sessionId).ifPresent(session -> {
            session.onJobFinished(jobKey);
            // Worker sẽ tự báo capacity mới — không fetch ngay
        });
    }

    /**
     * Khi session đóng → release in-flight jobs.
     */
    public void onSessionClosed(WorkerSession session) {
        for (Long jobKey : session.activeJobKeys()) {
            try {
                jobs.fail(JobKey.of(jobKey),
                    "Worker disconnected",
                    "Session closed unexpectedly",
                    RetryBackoff.of(null));
            } catch (Exception e) {
                log.warn("Failed to release job {} on session close", jobKey, e);
            }
        }
    }
}
```

**Điểm khác biệt then chốt so với `activateInParallel` cũ:**

| Khía cạnh  | Cũ (`activateInParallel`)               | Mới (`FetchCoordinator`)       |
| ------------ | ------------------------------------------ | --------------------------------- |
| Executor     | `ForkJoinPool.commonPool` (shared, 3-16) | Fixed pool (16, riêng)           |
| Trigger      | Mỗi HTTP fetch                            | Mỗi capacity message             |
| Long-poll    | Có (`longPollMs`)                       | Không (0)                        |
| Fan-out      | Mỗi request × M topics                   | Mỗi capacity × M topics         |
| Retry        | Tự động qua`CompletableFuture`        | Không retry, chờ capacity tiếp |
| Backpressure | Không                                     | `requestableSlots`              |

### 6.6. Extend deadline thật (sửa `NoopActiveJobRegistryAdapter`)

Đây là fix quan trọng, độc lập với WS nhưng nên làm cùng.

**Hiện tại:**

```java
public int extendDeadlines(String workerId, List<Long> activeJobKeys) {
    // chỉ log, KHÔNG gửi lệnh tới Zeebe
    return requestedJobKeys.size();
}
```

**Sửa thành:**

```java
public int extendDeadlines(String workerId, List<Long> activeJobKeys) {
    int extended = 0;
    for (Long jobKey : activeJobKeys) {
        try {
            zeebeClient.newUpdateJobCommand(jobKey)
                .updateTimeout(Duration.ofMillis(defaultJobTimeoutMs))
                .send().join();
            extended++;
        } catch (Exception e) {
            log.warn("Failed to extend deadline for job {}", jobKey, e);
        }
    }
    return extended;
}
```

**Lưu ý về Zeebe version:** `newUpdateJobCommand` có từ Zeebe 8.1+. Nếu version thấp hơn, dùng `ModifyProcessInstance` hoặc chấp nhận rằng deadline không extend được (trong trường hợp đó, phải tăng `jobTimeoutMs` ở config).

Thêm method vào `ZeebeJobCommandAdapter`:

```java
public void updateJobTimeout(long jobKey, Duration newTimeout) {
    exceptions.execute("update job timeout", () ->
        zeebeClient.newUpdateJobCommand(jobKey)
            .updateTimeout(newTimeout)
            .send().join());
}
```

### 6.7. Spring WebSocket config

```java
@Configuration
@EnableWebSocket
public class WorkerWebSocketConfig implements WebSocketConfigurer {

    private final WorkerWebSocketHandler handler;
    private final ApiKeyHandshakeInterceptor authInterceptor;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/api/v1/sdk/workers/ws")
            .addInterceptors(authInterceptor)
            .setAllowedOriginPatterns("*");  // Điều chỉnh theo môi trường
    }
}

@Component
public class ApiKeyHandshakeInterceptor implements HandshakeInterceptor {

    private final ServiceApiKeyAuthenticationPort auth;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                    WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String apiKey = request.getHeaders().getFirst("X-Api-Key");
        if (apiKey == null || apiKey.isBlank()) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }

        String environment = request.getHeaders().getFirst("X-Environment");
        var authenticated = auth.authenticate(apiKey);
        if (authenticated.isEmpty()) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }

        // Verify environment match
        if (!authenticated.get().environmentId().equals(resolveEnvironment(environment))) {
            response.setStatusCode(HttpStatus.FORBIDDEN);
            return false;
        }

        attributes.put("principal", authenticated.get());
        return true;
    }

    @Override
    public void afterHandshake(...) { /* no-op */ }
}
```

### 6.8. Shutdown hook

```java
@Component
public class WorkerWebSocketShutdown {

    private final WorkerSessionRegistry registry;

    @PreDestroy
    public void shutdown() {
        log.info("Broadcasting shutdown to {} worker sessions", registry.all().size());

        for (WorkerSession session : registry.all()) {
            try {
                session.send(new WsShutdown("graceful", 25_000));
            } catch (IOException e) {
                // Session đã đóng — bỏ qua
            }
        }

        // Chờ grace period cho worker hoàn thành job
        try { Thread.sleep(25_000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }

        // Đóng tất cả
        for (WorkerSession session : registry.all()) {
            session.close("server-shutdown");
        }
    }
}
```

---

## 7. Config mới

### 7.1. SDK (`WorkflowPlatformConfig`)

```yaml
platform:
  sdk:
    mode: websocket                    # hoặc http-long-poll
    websocket:
      heartbeat-interval: 30s
      reconnect-initial-delay: 1s
      reconnect-max-delay: 30s
      ping-timeout: 10s
      message-buffer-size: 65536
```

### 7.2. Core (`application.yml`)

```yaml
platform:
  worker-ws:
    enabled: true
    path: /api/v1/sdk/workers/ws
    fetch-executor-size: 16
    session-idle-timeout: 90s
    ping-interval: 30s
    shutdown-grace-period: 25s
  zeebe:
    job-extend-enabled: true
    job-extend-timeout-ms: 300000
```

---

## 8. Migration strategy

### 8.1. Giai đoạn 1 — Chuẩn bị (1 tuần)

- Thêm `JobSourceMode.WEBSOCKET` vào enum (không đổi default).
- Thêm `reportCapacity` vào `JobSource` với default no-op.
- Sửa `JobDispatcher` gọi `reportCapacity`.
- Viết `WebSocketJobSource` (chưa enable).
- Core: viết `WorkerWebSocketHandler`, `WorkerSessionRegistry`, `FetchCoordinator` (chưa enable).

### 8.2. Giai đoạn 2 — Test nội bộ (1 tuần)

- Deploy Core với WS endpoint bật.
- Chạy 10 worker test dùng `mode: websocket`.
- Verify:
  - Job được push đúng.
  - Capacity được tôn trọng (không fetch quá slot).
  - Reconnect khi Core restart.
  - Heartbeat extend deadline thật (verify qua Zeebe).
- Đo throughput, latency, memory.

### 8.3. Giai đoạn 3 — Canary (2 tuần)

- Deploy 10% worker production dùng WS.
- Monitor:
  - HTTP req/s đến Core (kỳ vọng giảm 90%+).
  - gRPC calls/s đến Zeebe.
  - Job success rate.
  - Reconnect count.
- Rollback nếu:
  - Job success rate giảm > 1%.
  - Reconnect count > 1/worker/giờ.
  - Memory Core tăng đột biến.

### 8.4. Giai đoạn 4 — Full rollout (2 tuần)

- Tăng dần 50% → 100%.
- Sau 2 tuần ổn định → deprecate `HttpLongPollJobSource`.
- Xóa code sau 3 tháng.

---

## 9. Tiêu chí nghiệm thu

### 9.1. Functional

- [ ] Worker kết nối WS thành công với API key hợp lệ.
- [ ] Worker nhận `registered` với granted/rejected topics.
- [ ] Worker báo capacity → Core fetch → push job.
- [ ] Worker gửi `complete`/`fail`/`bpmn-error` → Core gọi Zeebe.
- [ ] Worker gửi `heartbeat` → Core extend deadline thật (verify bằng Zeebe query).
- [ ] Core restart → worker reconnect, đăng ký lại, tiếp tục nhận job.
- [ ] Core shutdown → worker nhận `shutdown`, hoàn thành job đang chạy, reconnect.
- [ ] Worker shutdown → gửi `deregister`, Core release in-flight jobs.

### 9.2. Non-functional

- [ ] Với N=200 worker, M=5 topic:
  - HTTP req/s đến Core < 50 (chỉ complete/fail).
  - Job dispatch latency (Core push → worker nhận) < 50ms p99.
  - Memory Core tăng < 20% so với trước.
- [ ] Với N=500 worker:
  - Không có `ConnectException` / `SocketTimeoutException` trong log worker.
  - Tomcat thread pool không vượt 50% capacity.
  - Không có request nào bị reject.

### 9.3. Regression

- [ ] `HttpLongPollJobSource` vẫn hoạt động nếu `mode: http-long-poll`.
- [ ] Không ảnh hưởng đến các API khác (`/sdk/jobs/{key}/complete`, etc).
- [ ] Zeebe exporter vẫn hoạt động bình thường.
- [ ] Shadow DB vẫn cập nhật đúng.

---

## 10. Rủi ro và mitigation

| Rủi ro                                                           | Xác suất | Tác động | Mitigation                                                                        |
| ----------------------------------------------------------------- | :---------: | :---------: | --------------------------------------------------------------------------------- |
| Corporate proxy chặn WS                                          |    Thấp    |     Cao     | Fallback`http-long-poll` qua config                                             |
| `newUpdateJobCommand` không có trong Zeebe version hiện tại | Trung bình |     Cao     | Verify version; nếu không có, tăng`jobTimeoutMs`                            |
| Memory leak do session không đóng                              | Trung bình |     Cao     | Ping/pong timeout,`@PreDestroy` cleanup, monitor session count                  |
| Bug backpressure → fetch quá nhiều                             | Trung bình |     Cao     | Unit test`requestableSlots`, integration test với mock Zeebe                   |
| Worker SDK cũ không tương thích                              |     Cao     | Trung bình | Version negotiation trong`register` message                                     |
| Race condition khi worker reconnect                               | Trung bình | Trung bình | Session registry dùng`ConcurrentHashMap`, đóng session cũ trước           |
| Core pod chết đột ngột                                        |    Thấp    | Trung bình | In-flight jobs tự hết lock sau`jobTimeoutMs`; worker reconnect tới pod khác |

---

## 11. Những gì KHÔNG làm trong scope này

- **Không** đổi REST endpoint `/sdk/jobs/{key}/complete`, `/fail`, `/bpmn-error` → vẫn dùng HTTP POST. Chỉ đổi transport cho **fetch job**.
- **Không** đổi `JobHandler`, `JobResult`, `Job` API.
- **Không** đổi Zeebe exporter.
- **Không** đổi shadow DB schema.
- **Không** đổi `HeartbeatOperations` HTTP (chỉ thêm đường WS song song, sau này có thể deprecate).
- **Không** đổi frontend real-time (sẽ có skill riêng).

---

## 12. Checklist khi nhận `core.txt` và `sdk.txt`

Khi AI/developer nhận 2 file này, thứ tự đọc và làm:

### Bước 1 — Đọc và xác nhận hiểu

- [ ] Đọc `sdk.txt`:

  - `api/JobSource.java` → interface cần sửa.
  - `worker/lifecycle/HttpLongPollJobSource.java` → impl cũ, giữ làm fallback.
  - `worker/JobWorkerBuilder.java` → nơi chọn impl.
  - `worker/config/JobSourceMode.java` → enum cần thêm `WEBSOCKET`.
  - `worker/lifecycle/JobDispatcher.java` → nơi gọi `reportCapacity`.
  - `client/WorkflowPlatformConfig.java` → config mới.
  - `transport/HttpClient.java` → không dùng cho WS (WS dùng `java.net.http.WebSocket`).
- [ ] Đọc `core.txt`:

  - `jobgateway/interfaces/rest/JobGatewayController.java` → endpoint fetch hiện tại.
  - `jobgateway/application/usecase/FetchJobsHandler.java` → logic fetch.
  - `jobgateway/infrastructure/platform/ZeebeJobCommandAdapter.java` → gọi Zeebe.
  - `jobgateway/infrastructure/platform/NoopActiveJobRegistryAdapter.java` → cần fix.
  - `jobgateway/wiring/JobGatewayTransactionConfig.java` → wiring.
  - `application.yml` → config.

### Bước 2 — Tạo task list

- [ ] SDK: `WsMessage` classes.
- [ ] SDK: `WebSocketJobSource`.
- [ ] SDK: sửa `JobSource` thêm `reportCapacity`.
- [ ] SDK: sửa `JobDispatcher`.
- [ ] SDK: sửa `JobWorkerBuilder` chọn impl.
- [ ] SDK: sửa `JobSourceMode`.
- [ ] SDK: sửa `WorkflowPlatformConfig`.
- [ ] SDK: sửa `HeartbeatLoop` dùng WS.
- [ ] SDK: sửa `GracefulShutdown` gửi `deregister`.
- [ ] Core: `WorkerWebSocketHandler`.
- [ ] Core: `WorkerWebSocketConfig`.
- [ ] Core: `ApiKeyHandshakeInterceptor`.
- [ ] Core: `WorkerSessionRegistry`.
- [ ] Core: `WorkerSession`.
- [ ] Core: `FetchCoordinator`.
- [ ] Core: `WsMessageMapper`.
- [ ] Core: sửa `ZeebeJobCommandAdapter` thêm `updateJobTimeout`.
- [ ] Core: sửa `NoopActiveJobRegistryAdapter` extend thật.
- [ ] Core: `WorkerWebSocketShutdown`.
- [ ] Core: config trong `application.yml`.

### Bước 3 — Kiểm tra tính tương thích

- [ ] `JobSource` interface giữ nguyên signature cũ (chỉ thêm default method).
- [ ] `JobWorkerBuilder.open()` vẫn hoạt động với mode cũ.
- [ ] `HttpLongPollJobSource` không bị xóa.
- [ ] REST endpoint `/sdk/jobs/fetch` vẫn hoạt động (cho fallback).
- [ ] Zeebe exporter không bị ảnh hưởng.

### Bước 4 — Viết test

- [ ] Unit test `WorkerSession.requestableSlots`.
- [ ] Unit test `FetchCoordinator` với mock Zeebe.
- [ ] Integration test: worker WS kết nối, register, nhận job, complete.
- [ ] Integration test: Core restart, worker reconnect.
- [ ] Integration test: Core shutdown, worker nhận `shutdown`.
- [ ] Load test: 200 worker × 5 topic.

---

## 13. Tóm tắt một trang

**Vấn đề:** Worker SDK poll HTTP fetch 1s/lần → Core gọi Zeebe N×M lần/s → exhaust ForkJoinPool + Tomcat thread → nghẽn.

**Giải pháp:** Chuyển transport fetch job từ HTTP long-poll sang WebSocket. Giữ semantics worker-driven pull.

**Nguyên tắc:**

1. Worker vẫn là bên báo capacity.
2. Core chỉ fetch khi `reportedCapacity - inFlight > 0`.
3. Dùng bounded executor, không dùng ForkJoinPool.
4. Fix `NoopActiveJobRegistryAdapter` extend deadline thật.
5. Giữ `HttpLongPollJobSource` làm fallback.

**Thay đổi chính:**

- **SDK:** thêm `WebSocketJobSource`, `WsMessage` classes; sửa `JobSource`, `JobDispatcher`, `JobWorkerBuilder`, `JobSourceMode`, `WorkflowPlatformConfig`.
- **Core:** thêm `WorkerWebSocketHandler`, `WorkerSessionRegistry`, `FetchCoordinator`, `WorkerSession`; sửa `ZeebeJobCommandAdapter`, `NoopActiveJobRegistryAdapter`.

**Endpoint:** `GET /api/v1/sdk/workers/ws` (auth qua `X-Api-Key`).

**Protocol:** JSON, `type` field phân biệt message. Worker → Core: `register`, `capacity`, `complete`, `fail`, `bpmn-error`, `heartbeat`, `deregister`. Core → Worker: `registered`, `job`, `ping`, `shutdown`, `re-register-required`.

**Không đổi:** REST `/sdk/jobs/{key}/complete`, `/fail`, `/bpmn-error` (vẫn HTTP POST). Zeebe exporter. Shadow DB schema.

**Tiêu chí thành công:** HTTP req/s đến Core giảm 90%+. Không còn `ConnectException`/`SocketTimeoutException` ở worker khi N=500. Job dispatch latency < 50ms p99.

---

Tài liệu này đủ để một AI khác đọc `core.txt` + `sdk.txt` và bắt đầu triển khai. Nếu cần skill chi tiết hơn cho từng component (ví dụ: chỉ riêng `FetchCoordinator`), có thể tách thành tài liệu con.
