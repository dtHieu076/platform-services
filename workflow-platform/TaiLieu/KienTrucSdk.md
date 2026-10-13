# Giải thích SDK Workflow Platform — Từ tổng quan đến chi tiết

## Phần 1: SDK là gì và giải quyết bài toán gì?

### 1.1. Vai trò

SDK là **thư viện client** để các **dịch vụ vệ tinh (satellite services)** — ví dụ `payment-service`, `notification-service`, `report-service` — kết nối tới **Platform Core** để:

1. **Nhận job** từ workflow engine (Zeebe) do Platform điều phối.
2. **Xử lý job** bằng business logic của mình (viết trong handler method).
3. **Báo kết quả** về Platform (thành công / thất bại / lỗi nghiệp vụ).
4. **Gọi API nghiệp vụ** khác: publish message, broadcast signal, start process instance, quản lý user task.

### 1.2. Kiến trúc tương tác

```
┌────────────────────────────────────────────────────────┐
│  Satellite Service (payment-service)                    │
│                                                         │
│  ┌─────────────────────────────────────────────────┐   │
│  │ @JobWorker(topic="payment-process")              │   │
│  │ public JobResult handle(Job job) { ... }         │   │
│  └────────────────────┬────────────────────────────┘   │
│                       │                                 │
│         ┌─────────────▼──────────────┐                  │
│         │      platform-sdk           │                  │
│         │  (thư viện client thuần Java)│                  │
│         └─────────────┬───────────────┘                  │
└───────────────────────┼──────────────────────────────────┘
                        │
           ┌────────────┴────────────┐
           │                         │
     WebSocket                 HTTP REST
     (job lifecycle)      (message/signal/process)
           │                         │
           ▼                         ▼
┌──────────────────────────────────────────────────────────┐
│                    Platform Core                          │
│  /api/v1/sdk/workers/ws   ← WS endpoint (duy nhất)        │
│  /api/v1/messages/publish ← HTTP                          │
│  /api/v1/signals/broadcast ← HTTP                         │
│  /api/v1/process-instances ← HTTP                         │
└──────────────────────────────────────────────────────────┘
```

### 1.3. Điểm cốt lõi

- **Một worker = một WebSocket connection**. Trên connection đó, mọi message của job lifecycle (register / capacity / complete / fail / bpmn-error / heartbeat / deregister) đều được multiplex.
- **Worker-driven pull**: worker báo "tôi còn 5 slot", Core mới gọi Zeebe fetch job về push xuống. Core **không tự động fetch** — vì lock deadline của Zeebe bắt đầu tính từ lúc `ActivateJobs` trả về, không phải lúc worker nhận job.
- **Backpressure**: số job đang xử lý (`maxJobsActive`) là giới hạn cứng — worker không bao giờ nhận nhiều hơn con số này.

---

## Phần 2: Kiến trúc tổng quan — phân lớp

SDK được tổ chức thành **6 tầng**, mỗi tầng có trách nhiệm rõ ràng:

```
┌─────────────────────────────────────────────────────────────┐
│ Layer 6: worker/            — Job worker runtime            │
│   Argument resolution, dispatch, thread pool, lifecycle     │
├─────────────────────────────────────────────────────────────┤
│ Layer 5: client/            — API operations                │
│   Message/Signal/Process/UserTask ops + WorkflowPlatformClient│
├─────────────────────────────────────────────────────────────┤
│ Layer 4: transport/         — HTTP transport                │
│   HttpClient, retry, JSON serialization                     │
├─────────────────────────────────────────────────────────────┤
│ Layer 3: dto/               — Data transfer objects         │
│   Request/Response POJOs cho REST API                       │
├─────────────────────────────────────────────────────────────┤
│ Layer 2: api/               — Public contract               │
│   Job, JobResult, JobHandler, JobStream, exceptions         │
├─────────────────────────────────────────────────────────────┤
│ Layer 1: annotation/        — User-facing annotations       │
│   @JobWorker, @Variable, @Variables                         │
└─────────────────────────────────────────────────────────────┘
```

**Quy tắc phụ thuộc**: tầng thấp KHÔNG được import tầng cao.

- `api/` không được import `client/`, `worker/`, `transport/`.
- `worker/` được import `api/`, `annotation/`, `transport/serialization/`.
- `client/` được import `api/`, `dto/`, `transport/`.

Lý do: `api/` là hợp đồng ổn định với developer; `worker/` và `client/` là implementation có thể thay đổi (như việc vừa chuyển long-poll → WebSocket chỉ đụng `worker/` + `client/`, không đụng `api/`).

---

## Phần 3: Chi tiết từng thư mục

### 3.1. `annotation/` — Cổng vào của developer

**Mục đích**: annotation để developer đánh dấu method nào nhận job, tham số nào là biến từ job.

| File               | Vai trò                                                                                                                       |
| ------------------ | ------------------------------------------------------------------------------------------------------------------------------ |
| `JobWorker.java` | Đánh dấu method nhận job. Có các attribute:`topic` (bắt buộc), `maxJobsActive`, `jobTimeoutMs`, `workerId`.    |
| `Variable.java`  | Đánh dấu parameter sẽ nhận giá trị từ một biến cụ thể trong job (theo tên). Có`required`, `defaultValue`.    |
| `Variables.java` | Đánh dấu parameter sẽ deserialize toàn bộ (hoặc một nhánh con của) map biến thành POJO. Có`path`, `required`. |

**Ví dụ sử dụng**:

```java
@JobWorker(topic = "payment-process")
public JobResult handle(
    @Variable("orderId") String orderId,
    @Variable("amount") BigDecimal amount,
    @Variables CustomerInfo customer,   // toàn bộ biến → POJO
    Job job                              // inject job gốc
) {
    // ...
}
```

Các annotation này có `RetentionPolicy.RUNTIME` — chúng chỉ có tác dụng lúc runtime, khi SDK quét class để tìm handler.

---

### 3.2. `api/` — Public contract (bất biến với developer)

**Mục đích**: định nghĩa những gì developer nhìn thấy và tương tác trực tiếp. **Không phụ thuộc bất kỳ thư viện nào** (trừ Jackson cho POJO — qua `VariableConverter` SPI).

#### Nhóm 1: Model

| File                     | Vai trò                                                                                                                                                                                                                                                                                 |
| ------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `Job.java`             | Job được push từ Core xuống. Chứa:`jobKey`, `topicName`, `processInstanceId`, `elementId`, `deadline`, `variables`, v.v. Có helper `getStringRequired(...)`, `getLongRequired(...)`, `getAs(Class<T>)` để lấy biến kiểu type-safe. Immutable, có builder. |
| `JobKey.java`          | Wrapper cho`long` ID của Zeebe. Tránh nhầm lẫn giữa các loại key khác (`processInstanceKey`, `elementInstanceKey`).                                                                                                                                                        |
| `ProcessInstance.java` | Snapshot process instance khi start/get.                                                                                                                                                                                                                                                 |
| `Message.java`         | Value object cho BPMN Message (publish async callback). Builder pattern.                                                                                                                                                                                                                 |
| `Signal.java`          | Value object cho BPMN Signal (broadcast 1-nhiều).                                                                                                                                                                                                                                       |

#### Nhóm 2: Handler contract

| File                            | Vai trò                                                                                                                   |
| ------------------------------- | -------------------------------------------------------------------------------------------------------------------------- |
| `JobHandler.java`             | Functional interface — method duy nhất`JobResult handle(Job)`. Developer có thể dùng lambda hoặc method reference. |
| `JobResult.java`              | Abstract class với 3 static factory:`complete()`, `fail(...)`, `bpmnError(...)`. Trả về subtype tương ứng.     |
| `result/CompleteResult.java`  | Subtype cho thành công — có`variables` merge vào instance. Immutable.                                               |
| `result/FailResult.java`      | Subtype cho lỗi kỹ thuật — có`errorMessage`, `errorDetails`, `retryBackoff`.                                    |
| `result/BpmnErrorResult.java` | Subtype cho lỗi nghiệp vụ — có`errorCode` (phải khớp BPMN), `errorMessage`, `variables`.                      |

**Semantic khác biệt quan trọng**:

|                | `FailResult`                           | `BpmnErrorResult`                                                         |
| -------------- | ---------------------------------------- | --------------------------------------------------------------------------- |
| Ý nghĩa      | Lỗi**kỹ thuật**, có thể retry | Lỗi**nghiệp vụ**, không retry — BPMN sẽ route sang nhánh khác |
| Zeebe command  | `FailJobCommand`                       | `ThrowErrorCommand`                                                       |
| Tạo incident? | Có (nếu retries hết)                  | Không                                                                      |
| Ví dụ        | Bank timeout, network lỗi               | Card bị từ chối, KYC fail                                                |

#### Nhóm 3: Transport abstraction

| File                        | Vai trò                                                                                                                                                                                                    |
| --------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `JobStream.java`          | **Interface trừu tượng cho transport**. Có `start(Consumer<Job>)`, `stop()`, `awaitStop()`, `isRunning()`, và các method `reportXxx(...)` (default no-op) để gửi message về Core. |
| `VariableConverter.java`  | SPI để convert giữa`Map<String, Object>` và POJO/scalar. Implement mặc định là `JacksonVariableConverter`.                                                                                      |
| `POJOValidator.java`      | SPI hook để module`platform-sdk-spring` chạy Jakarta Validation.                                                                                                                                       |
| `CorrelationContext.java` | ThreadLocal cho correlation ID. Có`set(String)` trả về `Scope` để dùng try-with-resources.                                                                                                        |

#### Nhóm 4: Exceptions

| File                                           | Vai trò                                                                                                                                                                        |
| ---------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `exception/PlatformException.java`           | Base class cho lỗi từ Platform (HTTP error envelope hoặc transport failure). Có`errorCode`, `httpStatus`, `details`.                                                  |
| `exception/PlatformAuthException.java`       | Subclass cho 401/403.**Không bao giờ được retry** — circuit breaker dừng worker ngay.                                                                              |
| `exception/BpmnErrorException.java`          | **KHÔNG** extend `PlatformException`. Đây là cách developer signal lỗi nghiệp vụ bằng cách throw. Framework sẽ catch và chuyển thành `BpmnErrorResult`. |
| `exception/HandlerMappingException.java`     | Base cho lỗi argument resolution (abstract).**Fail-fast**: handler không bao giờ được gọi.                                                                         |
| `exception/MissingVariableException.java`    | Biến bắt buộc thiếu. Có`variableName`, `availableVariables`.                                                                                                           |
| `exception/VariableTypeException.java`       | Coercion thất bại (VD: String "abc" → BigDecimal). Có`receivedValue`, `expectedType`.                                                                                   |
| `exception/VariableValidationException.java` | POJO validation fail (`@Valid` + `@Variables`).                                                                                                                             |
| `exception/CircuitOpenException.java`        | Circuit breaker đang OPEN, request bị short-circuit. Có`retryAfter`.                                                                                                       |

---

### 3.3. `dto/` — Data Transfer Objects cho REST API

**Mục đích**: POJO cho serialization/deserialization của HTTP REST (không phải WS). Chỉ dùng cho các API message/signal/process/user-task.

| Thư mục         | Chứa                                                                                             |
| ----------------- | ------------------------------------------------------------------------------------------------- |
| `dto/common/`   | `ApiResponse<T>`, `ErrorDetail`, `ResponseMeta` — envelope chuẩn của mọi response REST. |
| `dto/message/`  | `PublishMessageRequest`, `PublishMessageResponse`.                                            |
| `dto/signal/`   | `BroadcastSignalRequest`, `BroadcastSignalResponse`.                                          |
| `dto/process/`  | `StartProcessInstanceRequest`, `ProcessInstanceResponse`, `CancelInstanceRequest`, v.v.     |
| `dto/usertask/` | `AssignUserTaskRequest`, `CompleteUserTaskRequest`, `UserTaskResponse`.                     |

**Envelope chuẩn**:

```json
{
  "success": true,
  "data": { ... },
  "error": null,
  "meta": { "requestId": "...", "timestamp": "..." }
}
```

`HttpResponseParser` unwrap `data` nếu `success=true`, throw exception nếu `success=false`.

**Lưu ý**: Job lifecycle KHÔNG còn DTO nào ở đây — đã bị xóa cùng long-poll. Job messages đi qua WS dùng `worker/stream/WsMessage.java`.

---

### 3.4. `client/` — API operations

**Mục đích**: định nghĩa các thao tác API public mà developer gọi. Mỗi nhóm API có 3 file theo pattern Factory-Interface-Impl.

#### Entry point

| File                            | Vai trò                                                                                                                                                                                   |
| ------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `WorkflowPlatformClient.java` | Entry point chính. Khởi tạo`HttpClient`, tạo sẵn các operations. Cung cấp `newJobWorker()` để tạo worker builder.                                                            |
| `WorkflowPlatformConfig.java` | Immutable config. Chứa URL, API key, environment, timeout, retry policy, các WS tuning param. Có`deriveWsUrl()` chuyển `http(s)://host` → `ws(s)://host/api/v1/sdk/workers/ws`. |

#### Các operations (HTTP REST)

Mỗi nhóm có 3 file:

- `XxxOperations.java` — interface (public contract).
- `XxxOperationsFactory.java` — static factory.
- `XxxOperationsImpl.java` — implementation (package-private).

| Thư mục            | Endpoint                                 | Chức năng                                          |
| -------------------- | ---------------------------------------- | ---------------------------------------------------- |
| `client/message/`  | `POST /api/v1/messages/publish`        | Publish BPMN message.                                |
| `client/signal/`   | `POST /api/v1/signals/broadcast`       | Broadcast BPMN signal.                               |
| `client/process/`  | `POST/GET /api/v1/process-instances/*` | Start/get/cancel/history/BPMN của process instance. |
| `client/usertask/` | `GET/POST /api/v1/user-tasks/*`        | Get/list/claim/unclaim/complete user task.           |

**Không còn** `client/job/`, `client/heartbeat/`, `client/worker/` — đã xóa cùng long-poll.

---

### 3.5. `transport/` — HTTP transport

**Mục đích**: cung cấp HTTP layer dùng chung cho tất cả REST operations.

| File                                                      | Vai trò                                                                                                                                                                                                                                                                                            |
| --------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `HttpClient.java`                                       | Wrapper quanh`java.net.http.HttpClient`. Tự động thêm headers chuẩn (`X-Api-Key`, `X-Environment`, `X-Correlation-Id`, `Content-Type`, `Accept`). Chạy interceptor chain trước khi gửi. Có `get()`, `post()`, `delete()` — unwrap envelope qua `HttpResponseParser`. |
| `HttpInterceptor.java`                                  | SPI hook để thêm header vào mọi outbound request (VD:`TracingHttpInterceptor` inject `traceparent`).                                                                                                                                                                                       |
| `HttpRequestBuilder.java`                               | Build URI từ baseUrl + apiVersion + path + query params. Xử lý list-valued query param (repeated entries).                                                                                                                                                                                       |
| `HttpResponseParser.java`                               | Parse envelope. Route exception: 401/403 →`PlatformAuthException`, còn lại → `PlatformException`.                                                                                                                                                                                           |
| `transport/retry/RetryPolicy.java`                      | Immutable config:`maxAttempts`, `initialBackoff`, `multiplier`, `maxBackoff`, `jitter`, `retryableErrorCodes`. Có preset `defaultPolicy()` và `noRetry()`.                                                                                                                        |
| `transport/retry/RetryExecutor.java`                    | Chạy supplier với retry policy. Auth exception không bao giờ retry. Jitter random hóa delay.                                                                                                                                                                                                   |
| `transport/serialization/JsonMapper.java`               | ObjectMapper singleton cấu hình:`LOWER_CAMEL_CASE`, `JavaTimeModule`, `FAIL_ON_UNKNOWN_PROPERTIES=false`.                                                                                                                                                                                   |
| `transport/serialization/JacksonVariableConverter.java` | Implementation của`VariableConverter` dùng `JsonMapper`.                                                                                                                                                                                                                                      |

**Lưu ý**: **Không còn `LongPollingSupport.java`** — đã xóa cùng long-poll.

---

### 3.6. `worker/` — Job worker runtime (phần phức tạp nhất)

**Mục đích**: chạy worker lifecycle — kết nối WS, nhận job, phân phối cho thread pool, gọi handler, gửi kết quả về.

#### 3.6.1. Public builder — `worker/JobWorkerBuilder.java`

Entry point để developer tạo worker:

```java
JobWorker worker = client.newJobWorker()
    .topic("payment-process")
    .maxJobsActive(20)
    .jobTimeoutMs(60_000L)
    .handlerMethod(this, method)
    .open();
```

`open()` thực hiện:

1. Validate (có topic, có handler).
2. Resolve worker identity (auto-generate `workerId` nếu không set).
3. Build `WorkerConfig` immutable.
4. Tạo `CircuitBreaker`, `ReconnectStrategy`, `ThreadPoolManager`.
5. Tạo `WebSocketJobStream` (transport).
6. Tạo `JobDispatcher`, `HeartbeatLoop`.
7. Tạo `GracefulShutdown`.
8. Tạo `DefaultJobWorker` và gọi `start()`.

#### 3.6.2. Worker contract — `worker/JobWorker.java`

Interface nhỏ: `isRunning()`, `close()`. Extends `AutoCloseable` để dùng try-with-resources.

#### 3.6.3. Configuration

| File                           | Vai trò                                                                                                                                                                                      |
| ------------------------------ | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `config/WorkerConfig.java`   | Immutable config:`workerId`, `serviceName`, `podName`, `version`, `zone`, `topics[]`, `maxJobsActive`, `jobTimeoutMs`. Có `toMetadata()` build map gửi kèm `register`. |
| `config/ShutdownConfig.java` | Cấu hình graceful shutdown 3 phase:`drainTimeout` (25s), `reportTimeout` (3s), `cleanupTimeout` (2s).                                                                                 |

**Không còn `config/JobSourceMode.java`** — đã xóa.

#### 3.6.4. Implementation — `worker/impl/DefaultJobWorker.java`

Class duy nhất implements `JobWorker`. Sở hữu 5 dependency:

- `JobStream` (transport).
- `JobDispatcher` (routing job → handler).
- `HeartbeatLoop` (deadline extension).
- `ThreadPoolManager` (worker threads).
- `GracefulShutdown` (orchestrator shutdown).

`start()` gọi `heartbeatLoop.start()` + `jobStream.start(dispatcher::dispatch)`.

`close()` gọi `shutdown.execute()` — idempotent qua `AtomicBoolean`.

#### 3.6.5. Lifecycle — `worker/lifecycle/`

| File                       | Vai trò                                                                                                                                                                                                                                                                                                                                                                                                                   |
| -------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `JobDispatcher.java`     | Trái tim của runtime. Nhận`Job` từ stream → submit vào `ThreadPoolManager` → invoke handler → route `JobResult` → gọi `jobStream.reportXxx(...)`. Track `activeJobKeys` (Set<Long></long>) cho heartbeat. Catch `BpmnErrorException` → chuyển thành `BpmnErrorResult`. Catch `HandlerMappingException` → fail với `retries=0`. Catch `RuntimeException` khác → fail với stack trace. |
| `ThreadPoolManager.java` | Fixed thread pool (`maxJobsActive` thread). Track `activeJobs` qua `AtomicInteger`. `availableCapacity()` = `max - active` — dùng cho backpressure. `initiateShutdown()`, `awaitTermination()`, `forceShutdown()`.                                                                                                                                                                                       |
| `HeartbeatLoop.java`     | Scheduled executor chạy mỗi 30s. Mỗi tick: lấy`dispatcher.getActiveJobKeys()` → gọi `jobStream.reportHeartbeat(keys)`. Log lỗi không throw.                                                                                                                                                                                                                                                                    |
| `GracefulShutdown.java`  | Orchestrate 4 phase shutdown: (1)`jobStream.stop()`; (2) `pool.initiateShutdown()` + wait `drainTimeout`; (3) nếu còn job, force-fail qua `jobStream.reportFail(...)` + `pool.forceShutdown()`; (4) `heartbeatLoop.stop()`.                                                                                                                                                                                  |

#### 3.6.6. Stream (transport) — `worker/stream/`

| File                         | Vai trò                                                                                                                                                                                                                                             |
| ---------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `WebSocketJobStream.java`  | Implementation duy nhất của`JobStream`. Quản lý WS connection: open với headers `X-Api-Key` + `X-Environment`, gửi `register`, wait `registered`, chạy vòng lặp nhận message. Reconnect qua `ReconnectStrategy` khi WS đóng. |
| `WsMessage.java`           | POJO cho tất cả WS message. Sealed interface`Incoming` cho Core→Worker với `@JsonSubTypes` cho Jackson polymorphism.                                                                                                                         |
| `WsMessageSerializer.java` | Thin wrapper quanh`JsonMapper` để serialize/deserialize.                                                                                                                                                                                         |

**Chi tiết `WebSocketJobStream`**:

```java
public final class WebSocketJobStream implements JobStream {
    // State
    private final AtomicBoolean running;          // stream có đang chạy
    private final AtomicReference<WebSocket> currentWs;  // WS handle
    private final AtomicBoolean registered;       // đã nhận "registered" chưa
    private volatile Thread runThread;            // thread chạy runLoop()
    private volatile Consumer<Job> onJobReceived; // callback từ dispatcher

    // Vòng lặp chính
    private void runLoop() {
        while (running.get()) {
            circuit.beforeAttempt();      // circuit breaker check
            connectAndProcess();           // block cho đến khi WS đóng
            reconnect.recordSuccess();
        }
        // reconnect backoff nếu cần
    }

    // Kết nối + xử lý
    private void connectAndProcess() {
        WebSocket ws = buildAsync(URI, listener).join();
        sendBlocking(ws, Register.of(...));  // gửi register ngay
        registered.set(true);
        // chờ cho đến khi WS đóng hoặc running=false
        closed.await(...);
    }

    // Nhận message
    private void handleMessage(String payload) {
        WsMessage.Incoming incoming = serializer.deserialize(payload);
        switch (incoming) {
            case Registered r -> log(...);
            case Job j -> onJobReceived.accept(toJob(j));  // push xuống dispatcher
            case Ping p -> sendAsync(Pong.of());
            case Shutdown s -> running.set(false);
            case ReRegisterRequired r -> running.set(false);
        }
    }

    // Outbound (từ dispatcher gọi)
    public void reportCapacity(int slots) { sendAsync(Capacity.of(slots)); }
    public void reportComplete(long key, Map vars) { sendAsync(Complete.of(key, vars)); }
    public void reportFail(...) { sendAsync(Fail.of(...)); }
    public void reportBpmnError(...) { sendAsync(BpmnError.of(...)); }
    public void reportHeartbeat(List<Long> keys) { sendAsync(Heartbeat.of(keys)); }
}
```

#### 3.6.7. Argument resolution — `worker/argument/`

| File                              | Vai trò                                                                                                                                                                                                                            |
| --------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `ArgumentResolver.java`         | Interface cho resolver. Có`supports(Parameter)` và `resolve(Parameter, Job)`.                                                                                                                                                 |
| `ArgumentResolverRegistry.java` | Chain of resolvers.`defaultRegistry(converter)` xây chain: `VariableResolver` → `VariablesResolver` → `JobObjectResolver`. Thứ tự quan trọng (annotation-based trước, type-based sau).                              |
| `VariableResolver.java`         | Xử lý`@Variable("x") T param`. Nếu biến có → coerce. Nếu không → dùng `defaultValue` hoặc throw `MissingVariableException`.                                                                                        |
| `VariablesResolver.java`        | Xử lý`@Variables T pojo`. Deserialize map (hoặc sub-path) thành POJO. Nếu parameter có `@Valid` + có `POJOValidator` → validate.                                                                                      |
| `JobObjectResolver.java`        | Xử lý parameter có type`Job` — inject job gốc.                                                                                                                                                                               |
| `HandlerMethodInvoker.java`     | Adapter từ method reflection →`JobHandler`. Validate signature lúc construct (fail-fast). Pre-compute resolver cho từng parameter. Tại runtime: resolve args → `method.invoke()` → unwrap `InvocationTargetException`. |

#### 3.6.8. Resilience — `worker/resilience/`

| File                       | Vai trò                                                                                                                                                                                                                                            |
| -------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `BackoffPolicy.java`     | Immutable config exponential backoff:`initial=1s`, `multiplier=2`, `cap=30s`, `jitter=20%`. Method `nextDelay(attempt)` trả delay đã jitter.                                                                                           |
| `ReconnectStrategy.java` | State machine`CONNECTED` ↔ `CONNECTING`. Track `consecutiveFailures`. `nextBackoff()` gọi `backoffPolicy.nextDelay(failures)`. Reset khi `recordSuccess()`.                                                                           |
| `CircuitBreaker.java`    | 3-state:`CLOSED` → `OPEN` → `HALF_OPEN`. `beforeAttempt()` throw `CircuitOpenException` khi OPEN chưa hết recovery window. `recordFailure()` increment counter; ngưỡng → OPEN với delay exponential. `recordSuccess()` reset. |

---

## Phần 4: Luồng end-to-end (happy path)

Hãy đi theo 1 job từ Zeebe về satellite service:

```
① Zeebe sinh job (BPMN Service Task được activate)
   │
   ▼
② Core: FetchCoordinator gọi Zeebe ActivateJobs
   │ (chỉ khi worker báo capacity)
   ▼
③ Core: WorkerSession.send(WsMessages.Job) → WebSocket
   │
   ▼
④ SDK: WebSocketJobStream.handleMessage() nhận "job"
   │ → onJobReceived.accept(toJob(j))
   ▼
⑤ SDK: JobDispatcher.dispatch(job)
   │ → activeJobKeys.add(jobKey)
   │ → pool.submit(() -> processOne(job))
   ▼
⑥ SDK: ThreadPoolManager executor chạy processOne trên worker thread
   │
   ▼
⑦ SDK: JobDispatcher.processOne()
   │ → CorrelationContext.set(job.correlationId())  [scope]
   │ → invokeHandler(job)
   ▼
⑧ SDK: HandlerMethodInvoker.handle(job)
   │ → resolver[0].resolve(p0, job)   [@Variable]
   │ → resolver[1].resolve(p1, job)   [@Variables]
   │ → resolver[2].resolve(p2, job)   [Job]
   │ → method.invoke(bean, args)
   ▼
⑨ User handler: business logic → trả JobResult
   │
   ▼
⑩ SDK: JobDispatcher.reportResult(job, result)
   │ Nếu CompleteResult → jobStream.reportComplete(jobKey, vars)
   │ Nếu FailResult    → jobStream.reportFail(...)
   │ Nếu BpmnErrorResult → jobStream.reportBpmnError(...)
   ▼
⑪ SDK: WebSocketJobStream.sendAsync(message)
   │ → serializer.serialize()
   │ → ws.sendText(json)
   ▼
⑫ Core: WorkerWebSocketHandler.handleTextMessage()
   │ → jobs.complete(jobKey, vars)  [gọi Zeebe CompleteJobCommand]
   ▼
⑬ Zeebe: token đi tiếp trong BPMN
   │
   ▼
⑭ SDK: finally block trong processOne
   │ → activeJobKeys.remove(jobKey)
   │ → pool.jobFinished()
   │ → jobStream.reportCapacity(pool.availableCapacity())
   │
   ▼
⑮ Core: nhận "capacity" → FetchCoordinator.tryFetchFor(session)
   │ → gọi Zeebe ActivateJobs lại
```

Song song đó, **mỗi 30 giây**:

```
HeartbeatLoop.tick()
  → dispatcher.getActiveJobKeys()  [snapshot set các job key đang chạy]
  → jobStream.reportHeartbeat(keys)
  → Core: ZeebeActiveJobRegistryAdapter.extendDeadlines(workerId, keys)
  → Zeebe: UpdateTimeoutCommand cho từng job → đẩy deadline xa thêm 5 phút
```

---

## Phần 5: Những quyết định thiết kế đáng chú ý

### 5.1. Vì sao `JobStream` là interface mà không phải class?

Để dễ swap transport trong tương lai. Hiện tại chỉ có `WebSocketJobStream`. Nếu sau này cần gRPC streaming hay AMQP, chỉ cần thêm implementation mới; `JobDispatcher`, `HeartbeatLoop`, `GracefulShutdown` không đổi.

### 5.2. Vì sao `reportCapacity` là default method?

Để worker không phải implement nếu transport không cần (VD: nếu tương lai có pull-based transport thì `reportCapacity` no-op). Các method `reportXxx` khác cũng vậy.

### 5.3. Vì sao `BpmnErrorException` KHÔNG extend `PlatformException`?

Để `catch (PlatformException)` không vô tình bắt luôn lỗi nghiệp vụ. BPMN error là kết quả hợp lệ, không phải lỗi hệ thống — cần phân biệt rõ trong code.

### 5.4. Vì sao `HandlerMethodInvoker` pre-compute resolver?

Reflection lookup (`parameter.getAnnotation(...)`) tốn chi phí. Pre-compute 1 lần lúc register worker, runtime chỉ gọi `resolver[i].resolve(...)`. Với hàng nghìn job/giây, tiết kiệm đáng kể.

### 5.5. Vì sao circuit breaker và reconnect strategy là 2 class riêng?

- **ReconnectStrategy**: quyết định *thời điểm* thử lại (backoff cadence).
- **CircuitBreaker**: quyết định *có được thử không* (ngưỡng lỗi liên tiếp).

Hai concern khác nhau. Circuit breaker có thể "đóng băng" worker 60s khi Platform down hoàn toàn; reconnect strategy chạy bên trong khoảng đó.

### 5.6. Vì sao `CorrelationContext` dùng ThreadLocal mà không dùng MDC trực tiếp?

`api/` phải zero-dependency. `ThreadLocal` có sẵn trong JDK. MDC thuộc SLF4J. Bridge qua `MdcCorrelationInterceptor` trong module Spring.

### 5.7. Vì sao cần `WsMessage` sealed interface?

Jackson polymorphism: `type` field quyết định class nào. Sealed interface đảm bảo compiler biết tất cả subtype, `switch` pattern matching exhaustive — thêm case mới sẽ compile error ở mọi `switch`.

---

## Phần 6: Bảng tra nhanh — "Tôi cần sửa gì cho X?"

| Muốn thay đổi             | Sửa file nào                                                                                                        |
| ---------------------------- | --------------------------------------------------------------------------------------------------------------------- |
| Thêm field mới vào Job    | `api/Job.java` + `worker/stream/WebSocketJobStream.toJob()` + Core's `WsMessages.Job`                           |
| Thêm API REST mới          | Tạo`client/xxx/XxxOperations{,Factory,Impl}.java` + `dto/xxx/*` + thêm accessor vào `WorkflowPlatformClient` |
| Đổi cách resolve argument | `worker/argument/*Resolver.java` + `ArgumentResolverRegistry`                                                     |
| Đổi retry policy HTTP      | `transport/retry/RetryPolicy.java`                                                                                  |
| Đổi backoff WS reconnect   | `worker/resilience/BackoffPolicy.java`                                                                              |
| Đổi shutdown phases        | `worker/config/ShutdownConfig.java` + `worker/lifecycle/GracefulShutdown.java`                                    |
| Thêm message type WS mới   | `worker/stream/WsMessage.java` + `handleMessage()` switch + Core's `WsMessages`                                 |
| Đổi cách auth WS          | `WebSocketJobStream.connectAndProcess()` — header setup                                                            |
| Thêm interceptor HTTP       | Implement`HttpInterceptor` + register như bean Spring                                                              |

---

## Phần 7: Sơ đồ dependency giữa các package

```
                    annotation/
                        │
                        │ (được scan bởi)
                        ▼
    api/  ◄────── worker/ ─────────► transport/serialization/
     ▲              │                          │
     │              │                          │
     │              ▼                          ▼
     │         worker/stream/            transport/
     │         (WebSocketJobStream)      (HttpClient)
     │              │                          │
     │              │                          │
     └──────────────┴──────────────┐          │
                                   │          │
                                   ▼          ▼
                              client/  ────► dto/
                                   │
                                   ▼
                          WorkflowPlatformClient
                          (entry point cho user)
```

**Hướng phụ thuộc**:

- `annotation/` ← không phụ thuộc gì.
- `api/` ← không phụ thuộc (ngoài Jackson SPI).
- `transport/` ← chỉ `api/exception/`.
- `dto/` ← không phụ thuộc.
- `client/` ← `dto/`, `transport/`, `api/`.
- `worker/` ← `api/`, `annotation/`, `transport/serialization/`, `client/WorkflowPlatformConfig`.
- `WorkflowPlatformClient` (top) ← tất cả.

---

## Phần 8: Tóm tắt một trang

**SDK = 6 tầng**:

1. `annotation/` — `@JobWorker`, `@Variable`, `@Variables` — developer gõ.
2. `api/` — contract ổn định: `Job`, `JobResult`, `JobHandler`, `JobStream`, exceptions.
3. `dto/` — POJOs cho REST (message/signal/process/user-task).
4. `transport/` — HTTP client + retry + JSON.
5. `client/` — operations cho REST API + entry point `WorkflowPlatformClient`.
6. `worker/` — runtime: builder, dispatcher, argument resolution, thread pool, WS stream, resilience.

**Luồng job**: Zeebe → Core → WS push → SDK `WebSocketJobStream` → `JobDispatcher.dispatch` → thread pool → `HandlerMethodInvoker` (resolve args) → user handler → `JobResult` → `reportXxx` over WS → Core → Zeebe.

**Điểm sáng thiết kế**:

- `JobStream` interface cho phép swap transport.
- `BpmnErrorException` tách biệt khỏi `PlatformException`.
- `HandlerMethodInvoker` pre-compute resolver cho performance.
- Circuit breaker + reconnect strategy tách biệt concern.
- `CorrelationContext` ThreadLocal để `api/` zero-dependency.
- Sealed interface `WsMessage.Incoming` cho exhaustive switch.

**Nếu bạn cần trace 1 bug**, hãy đọc theo thứ tự:

1. `WebSocketJobStream.handleMessage` (message vào).
2. `JobDispatcher.processOne` (routing).
3. `HandlerMethodInvoker.handle` (argument + invoke).
4. `JobDispatcher.reportResult` (kết quả ra).
