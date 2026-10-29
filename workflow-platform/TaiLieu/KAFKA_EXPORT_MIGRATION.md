
# Hướng dẫn Agent: Chuyển Zeebe Export từ Webhook + WAL + RocksDB sang Kafka

> **Mục tiêu**: Loại bỏ toàn bộ pipeline tự chế (WAL, vShard/pShard, coalescer, backpressure, RocksDB state, projection outbox, dedup HMAC) và thay bằng **Kafka** làm lớp durability. Consumer trong Core đọc Kafka → reduce → UPSERT vào PostgreSQL read-model → commit offset.
>
> **Nguyên tắc**:
>
> - Kafka là WAL. Offset commit sau DB transaction là nguồn sự thật.
> - Idempotent UPSERT (đã có sẵn trong `ProjectionWriter`) đảm bảo at-least-once an toàn.
> - Bỏ mọi cơ chế "tự xây lại Kafka" trong nội bộ: WAL, phân mảnh, coalescer, backpressure, dedup Redis.
> - **Kế hoạch tổng — không chia phase.**

---

## 1. Kiến trúc đích

### 1.1. Hiện tại (sẽ bỏ)

```
Zeebe Broker
  └── WebhookExporter (JSON, HMAC) ─► HTTP /api/v1/ingest
      hoặc gRPC IngestStreamService
          └── IngestZeebeRecordBatchServiceImpl
              ├── SignaturePort (HMAC verify)
              ├── BackpressureGate (DemandTracker)
              ├── CoalescerRegistry (CoalescingWalAppender)
              ├── ShardedWriteAheadLog (FileChannel, segments, recovery)
              ├── PartitionRouter + ResizeCoordinator (vShard → pShard)
              ├── VirtualShard (JCTools queue)
              ├── BatchPipeline (per pShard, virtual thread)
              │     └── BatchProcessingService
              │           ├── DedupPort (Caffeine + Redis)
              │           ├── ReducerRegistry (RocksDB state)
              │           ├── PShardStateStore (RocksDB, KeySpace)
              │           └── ProjectionOutboxRegistry (CF PROJECTION_PENDING)
              ├── ProjectionWorker (drain outbox → ProjectionWriter)
              ├── TimelineWorker (drain TL_PENDING → TimelineBatchWriter)
              ├── RecoveryOrchestrator (WAL replay)
              └── WsCoalescingQueue + WsWorker (realtime)
```

### 1.2. Đích (sẽ dựng)

```
Zeebe Broker
  └── Kafka Exporter (built-in / community plugin, KHÔNG phải code Core)
        └── Kafka Topic: zeebe-records (partition key = processInstanceKey || recordKey)
              └── Core Consumer Group: platform-core-zeebe-consumer
                    ├── ZeebeRecordBatchListener (batch, AckMode.MANUAL_IMMEDIATE)
                    │     ├── ReducerRegistry.resolve(record)
                    │     │     ├── ProcessInstanceProjector
                    │     │     ├── VariableProjector
                    │     │     ├── JobProjector
                    │     │     ├── IncidentProjector
                    │     │     └── UserTaskProjector
                    │     │           └── ProjectionContext (in-batch cache + DB fallback)
                    │     └── ProjectionWriter.writeBatch(context.stateBatch())
                    │           ├── process_instance_projection
                    │           ├── element_instance_projection
                    │           ├── variable_projection
                    │           ├── job_projection
                    │           ├── incident_projection
                    │           └── user_task_projection
                    ├── commitSync() — SAU KHI DB transaction commit
                    └── DefaultErrorHandler + DeadLetterPublishingRecoverer
                          └── Kafka topic: zeebe-records.DLT
```

**Command path không đổi**: `ProcessInstanceCommandServiceImpl.start/suspend/resume/terminate` vẫn ghi thẳng vào DB (không qua Kafka), vì các thao tác này không có event từ Zeebe (suspend/resume/terminate) hoặc cần phản hồi đồng bộ (start). Consumer có UPSERT idempotent nên không đè `started_by_*`.

---

## 2. Danh sách XÓA (delete)

### 2.1. Trong thư mục `src/main/java/com/workflowplatform/core/platform/workflowengine/zeebe/export/`

| File / nhóm                                                                                                                                                                                                                                                                               | Lý do                                                                      |
| ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | --------------------------------------------------------------------------- |
| `config/DedupConfig.java`                                                                                                                                                                                                                                                                | Redis + Caffeine dedup — Kafka partition key + idempotent UPSERT thay thế |
| `config/WorkerConfig.java`                                                                                                                                                                                                                                                               | Tạo vShard — không còn shard                                            |
| `config/ZeebeExportSecurityConfig.java`                                                                                                                                                                                                                                                  | HMAC webhook — không còn webhook                                         |
| `dto/request/IngestZeebeRecordBatchRequest.java`                                                                                                                                                                                                                                         | HTTP contract cũ                                                           |
| `dto/response/ZeebeIngestReceiptResponse.java`                                                                                                                                                                                                                                           | HTTP contract cũ                                                           |
| `grpc/IngestStreamService.java`                                                                                                                                                                                                                                                          | gRPC ingest — bỏ                                                          |
| `grpc/ProtobufMapper.java`                                                                                                                                                                                                                                                               | gRPC ingest — bỏ                                                          |
| `integration/adapter/HmacSignatureAdapter.java`                                                                                                                                                                                                                                          | HMAC — bỏ                                                                 |
| `integration/adapter/LayeredDedupAdapter.java`                                                                                                                                                                                                                                           | Dedup — bỏ                                                                |
| `integration/adapter/RedisDedupAdapter.java`                                                                                                                                                                                                                                             | Dedup — bỏ                                                                |
| `integration/DedupPort.java`                                                                                                                                                                                                                                                             | Dedup — bỏ                                                                |
| `integration/SignaturePort.java`                                                                                                                                                                                                                                                         | HMAC — bỏ                                                                 |
| `integration/ZeebeClusterIdentity.java`                                                                                                                                                                                                                                                  | Chỉ dùng cho dedup key namespace — bỏ                                   |
| `pipeline/backpressure/*` (BackpressureConfig, BackpressureGate, BackpressureRejectedException, DemandTracker)                                                                                                                                                                           | Kafka producer có backpressure tự nhiên                                  |
| `pipeline/batch/*` (BatchAccumulator, BatchConfig, BatchContext, BatchPipeline, BatchPipelineLifecycle, BatchProcessingService)                                                                                                                                                          | Logic reduce chuyển vào consumer, phần còn lại bỏ                     |
| `pipeline/observability/PartitionHealthIndicator.java`                                                                                                                                                                                                                                   | Không còn partition                                                       |
| `pipeline/observability/WalMetrics.java`                                                                                                                                                                                                                                                 | Không còn WAL                                                             |
| `pipeline/partition/*` (JumpConsistentHash, PartitionAssignment, PartitionConfig, PartitionRouter, PhysicalShard, ResizeCoordinator, VirtualShard)                                                                                                                                       | Kafka partition thay thế                                                   |
| `pipeline/projection/ProjectionOutboxRegistry.java`                                                                                                                                                                                                                                      | Không cần outbox (Kafka offset là outbox)                                |
| `pipeline/projection/ProjectionPendingEntry.java`                                                                                                                                                                                                                                        | Không cần pending entry                                                   |
| `pipeline/projection/ProjectionWorker.java`                                                                                                                                                                                                                                              | Consumer thay thế                                                          |
| `pipeline/projection/TimelinePendingEntry.java`                                                                                                                                                                                                                                          | Không cần outbox timeline                                                 |
| `pipeline/projection/TimelineWorker.java`                                                                                                                                                                                                                                                | Ghi timeline trực tiếp từ consumer                                       |
| `pipeline/recovery/RecoveryOrchestrator.java`                                                                                                                                                                                                                                            | Kafka offset thay thế                                                      |
| `pipeline/state/KeySpace.java`                                                                                                                                                                                                                                                           | Không còn RocksDB                                                         |
| `pipeline/state/PShardStateStore.java`                                                                                                                                                                                                                                                   | Không còn RocksDB                                                         |
| `pipeline/state/PShardStateStoreRegistry.java`                                                                                                                                                                                                                                           | Không còn RocksDB                                                         |
| `pipeline/state/StateCache.java`                                                                                                                                                                                                                                                         | Không còn cache                                                           |
| `pipeline/state/StateCacheConfig.java`                                                                                                                                                                                                                                                   | Không còn cache                                                           |
| `pipeline/state/StoreWriteLock.java`                                                                                                                                                                                                                                                     | Không còn RocksDB write lock                                              |
| `pipeline/wal/*` (CoalescerRegistry, CoalescingWalAppender, FileChannelWriteAheadLog, ShardedWriteAheadLog, WalAppendResult, WalConfig, WalCorruptionException, WalEntry, WalEntryCodec, WalIndex, WalRecoveryService, WalSegment, WalSegmentHeader, WalSegmentTruncator, WriteAheadLog) | Kafka là WAL                                                               |
| `pipeline/PipelineConfig.java`                                                                                                                                                                                                                                                           | Sẽ thay bằng `KafkaConsumerConfig` mới                                 |
| `pipeline/PipelineShutdownHook.java`                                                                                                                                                                                                                                                     | Spring Kafka tự shutdown                                                   |
| `service/impl/IngestZeebeRecordBatchServiceImpl.java`                                                                                                                                                                                                                                    | Consumer thay thế                                                          |
| `service/IngestZeebeRecordBatchService.java`                                                                                                                                                                                                                                             | Consumer thay thế                                                          |
| `ZeebeExportIngestController.java`                                                                                                                                                                                                                                                       | Không còn HTTP ingest                                                     |
| `ZeebeExportQueueController.java`                                                                                                                                                                                                                                                        | Không còn pipeline queue API                                              |

### 2.2. Trong module khác

| File                                                                                                             | Lý do                                                                                      |
| ---------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------- |
| `src/main/proto/zeebe_export.proto`                                                                            | Chỉ dùng cho gRPC ingest — bỏ                                                           |
| `processinstance/pipeline/InstanceStateCommandWriter.java`                                                     | Command path sẽ ghi thẳng DB, không cần RocksDB writer                                  |
| Repo `zeebe-webhook-exporter` (ZeebeExport.txt): `WebhookConfig.java`, `WebhookExporter.java`, `pom.xml` | Thay bằng Kafka exporter chuẩn của Camunda (config trong broker, không phải code Core) |

### 2.3. Dependency trong `pom.xml` (xoá)

```xml
<dependency><groupId>org.rocksdb</groupId><artifactId>rocksdbjni</artifactId></dependency>
<dependency><groupId>org.jctools</groupId><artifactId>jctools-core</artifactId></dependency>
```

> Ghi chú: `Caffeine` có thể giữ lại nếu `BpmnElementNameResolver` còn dùng (xem mục SỬA). Nếu dọn hết có thể bỏ.

---

## 3. Danh sách THÊM MỚI (create)

### 3.1. Consumer infrastructure (`platform/workflowengine/zeebe/export/kafka/`)

| File                              | Vai trò                                                                                                                                                                                                                                                                                                 |
| --------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `KafkaConsumerConfig.java`      | `@Configuration` — `ConsumerFactory<String, ZeebeRecordMessage>`, `ConcurrentKafkaListenerContainerFactory`, `DefaultErrorHandler` + `DeadLetterPublishingRecoverer`, `BatchListener=true`, `AckMode.MANUAL_IMMEDIATE`, `max.poll.records`, concurrency = số partition (configurable). |
| `KafkaTopicProperties.java`     | `@ConfigurationProperties(prefix = "platform.zeebe-export.kafka")` — `topic`, `consumerGroup`, `deadLetterTopic`, `concurrency`.                                                                                                                                                              |
| `ZeebeRecordBatchListener.java` | `@KafkaListener` — nhận `List<ConsumerRecord<String, ZeebeRecordMessage>>`, xử lý batch, commit offset sau DB commit, map offset → partition/topic ghi vào log MDC.                                                                                                                            |
| `ZeebeRecordMessage.java`       | DTO trung gian — các field giống `ZeebeExportedRecord` (key, position, partitionId, recordType, valueType, intent, timestamp, rawRecordJson, valueJson). Có `toDomain()` trả `ZeebeExportedRecord`.                                                                                           |
| `ZeebeRecordDeserializer.java`  | `org.apache.kafka.common.serialization.Deserializer<ZeebeRecordMessage>` — parse JSON do Kafka exporter gửi sang.                                                                                                                                                                                    |

### 3.2. Projection context + projectors

| File                                         | Vai trò                                                                                                                                                                                                                                                                                                                                          |
| -------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `projection/ProjectionContext.java`        | Chứa: (a) `Map<Long, ProcessInstanceState> piCache` (in-batch), (b) `Map<String, Object> resolvedCache` (definitions, envs), (c) `ProjectionStateBatch` — tập hợp state records cần UPSERT, (d) method `findProcessInstance(zeebeKey)`, `resolveEnv(zeebeProcessDefinitionKey)`, `emit(state)`, `emitTimeline(TimelineEvent)`. |
| `projection/ProjectionStateBatch.java`     | Record chứa `List<ProcessInstanceState>`, `List<ElementInstanceState>`, `List<JobState>`, `List<IncidentState>`, `List<UserTaskState>`, `List<VariableState>`, `List<TimelineEvent>`.                                                                                                                                              |
| `projection/ProcessInstanceProjector.java` | Thay `ProcessInstanceReducer`. Logic giống hệt nhưng đọc state từ DB qua `ProjectionContext`, không đọc RocksDB. Emit `ProcessInstanceState` + `ElementInstanceState` (nếu là element) + timeline payload.                                                                                                                     |
| `projection/VariableProjector.java`        | Thay `VariableReducer`. Emit `VariableState`.                                                                                                                                                                                                                                                                                                 |
| `projection/JobProjector.java`             | Thay `JobReducer`. Emit `JobState`. Bỏ đoạn đọc `zeebe:jobw:` cache — thay bằng pre-emptive UPSERT `job_projection.locked_by_service_id` ở `JobGatewayCommandServiceImpl` (xem mục SỬA).                                                                                                                                      |
| `projection/IncidentProjector.java`        | Thay `IncidentReducer`. Emit `IncidentState`.                                                                                                                                                                                                                                                                                                 |
| `projection/UserTaskProjector.java`        | Thay `UserTaskReducer`. Emit `UserTaskState`.                                                                                                                                                                                                                                                                                                 |

### 3.3. Rewrite `Reducer` interface

**File**: `pipeline/state/Reducer.java` → chuyển sang `projection/Reducer.java`

```java
public interface Reducer {
  String valueType();
  void reduce(ZeebeExportedRecord record, ProjectionContext ctx);
}
```

`ReducerRegistry.java` — chuyển sang `projection/ReducerRegistry.java`, giữ nguyên logic map valueType → reducer, chỉ đổi package.

### 3.4. `ProjectionWriter` signature mới

**File**: `projection/ProjectionWriter.java` (đã có, sẽ sửa — xem mục SỬA bên dưới)

### 3.5. Timeline

**File mới**: `projection/TimelineEventWriter.java` — nhận `List<TimelineEvent>` (event đã build sẵn từ `TimelineOutboxBuilder` trong context) và INSERT batch (tái dùng SQL đã có trong `TimelineBatchWriter`). Có thể chỉ cần giữ `TimelineBatchWriter` (xem mục SỬA) và gọi trực tiếp từ listener.

---

## 4. Danh sách SỬA (modify)

### 4.1. `processinstance/pipeline/ProcessInstanceState.java` (giữ làm DTO)

- **Giữ nguyên trường.**
- **Xóa** field `lastPosition` (không dùng để chống stale nữa vì Kafka partition đảm bảo ordering).
- Nếu giữ `lastPosition` thì vẫn OK — consumer batch đã sort theo position trước khi reduce, nên `lastPosition` chỉ dùng để skip record trùng — chấp nhận được.
- **Quyết định**: **giữ** `lastPosition` nhưng không còn phụ thuộc RocksDB. `ProcessInstanceProjector` sẽ giữ `lastPosition` từ bản ghi DB cũ.

### 4.2. `processinstance/pipeline/VariableState.java` (giữ làm DTO)

- Giữ nguyên.
- Không cần `putRaw`/composite key RocksDB nữa — `VariableProjector` emit `VariableState` với key là `(processInstanceId, name, scopeKey)`.

### 4.3. `processinstance/pipeline/ElementInstanceState.java`, `job/pipeline/JobState.java`, `incident/pipeline/IncidentState.java`, `usertask/pipeline/UserTaskState.java`

- Giữ nguyên làm DTO.

### 4.4. `processinstance/pipeline/ProcessInstanceReducer.java` → XÓA

Logic chuyển sang `projection/ProcessInstanceProjector.java` (mới). Những thay đổi cụ thể khi port:

| Đoạn code cũ                                                             | Thay bằng                                                                                                                                        |
| --------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------- |
| `store.get(KeySpace.PROCESS_INSTANCE, piKey, ProcessInstanceState.class)` | `ctx.findProcessInstance(piKey)` — cache in-batch, fallback `SELECT * FROM process_instance_projection WHERE zeebe_process_instance_key = ?` |
| `cache.get("zeebe:env:" + piKey)`                                         | Bỏ — projector tra cứu qua `process_definition_versions.zeebe_process_definition_key = record.value.processDefinitionKey`                    |
| `store.put(KeySpace.PROCESS_INSTANCE, ...)`                               | `ctx.emit(state)`                                                                                                                               |
| `store.put(KeySpace.ELEMENT_INSTANCE, ...)`                               | `ctx.emit(elementState)`                                                                                                                        |
| `wsQueue.offer(WsUpdate...)`                                              | Giữ nguyên — `WsCoalescingQueue` chuyển sang package mới (xem 4.8)                                                                         |

### 4.5. `processinstance/pipeline/VariableReducer.java` → XÓA

Logic sang `VariableProjector`:

- Lookup `ProcessInstanceState` từ `ctx.findProcessInstance(piKey)` — vẫn throw `VARIABLE_REQUIRES_PI_STATE` nếu null, vì consumer đã sort PROCESS_INSTANCE trước.
- Emit `VariableState`. Bỏ `store.putRaw(...)`.

### 4.6. `job/pipeline/JobReducer.java` → XÓA

Logic sang `JobProjector`:

- Bỏ **hoàn toàn** đoạn đọc `cache.get("zeebe:jobw:" + jobKey)` — không còn cache này.
- `locked_by_service_id`, `worker_instance_id`, `locked_by_service_name` **lấy từ bản ghi `job_projection` hiện tại trong DB** (do `JobGatewayCommandServiceImpl` UPSERT trước khi gọi `Zeebe Complete/Fail`). Nếu bản ghi chưa tồn tại tại thời điểm `JOB.CREATED`, để null — lần sau `JOB.ACTIVATED` (khi worker activate) sẽ có `worker` từ Zeebe, và UPSERT bổ sung. Nhưng `locked_by_service_id` vẫn null.

**Giải pháp bắt buộc**: sửa `JobGatewayCommandServiceImpl.complete/fail/throwBpmnError` để UPSERT `job_projection` với `locked_by_service_id = serviceId`, `worker_instance_id = workerId`, `locked_by_service_name = serviceName` **ngay sau** khi gọi Zeebe thành công (hoặc trước khi gọi Zeebe để chắc chắn không mất context nếu Core crash giữa chừng). Dùng `JdbcTemplate.update` với `INSERT ... ON CONFLICT (zeebe_key) DO UPDATE SET locked_by_service_id = EXCLUDED.locked_by_service_id, ...` (chỉ update các cột worker-context, không đụng status).

- Bỏ `BpmnElementNameResolver` — element name lấy từ `record.value.elementId` (Zeebe đã có), hoặc bỏ trống. **Quyết định**: bỏ trống `element_name` ở `JobProjector`; nếu cần, `ProjectionWriter` bổ sung sau qua bảng `process_definition_versions.bpmn_content` — không bắt buộc cho lần migration này.
- `intent` mapping, `statusFor(intent)` giữ nguyên.

### 4.7. `incident/pipeline/IncidentReducer.java`, `usertask/pipeline/UserTaskReducer.java` → XÓA

Logic sang `IncidentProjector`, `UserTaskProjector` — pattern giống hệt `ProcessInstanceProjector`. Bỏ mọi `store.get/put`.

### 4.8. `pipeline/realtime/*` → DI CHUYỂN

Chuyển `WsCoalescingQueue`, `WsUpdate`, `WsWorker` từ:

```
platform/workflowengine/zeebe/export/pipeline/realtime/
```

sang:

```
shared/realtime/coalescing/
```

Không đổi nội dung — chỉ đổi package. Lý do: `WsCoalescingQueue` được dùng bởi `ProcessInstanceCommandServiceImpl` (không liên quan export), cần tách khỏi `zeebe/export` sắp bị xóa.

### 4.9. `projection/ProjectionWriter.java` → SỬA

Đổi signature:

```java
// CŨ
public void writeBatch(int pShardId, List<ProjectionPendingEntry> entries)

// MỚI
public void writeBatch(ProjectionStateBatch batch)
```

Logic bên trong: bỏ vòng lặp `stateStores.get(pShardId).get(...)` — state đã có sẵn trong `ProjectionStateBatch`. Mỗi loại gọi `projectProcessInstances(batch.processInstances())` v.v. — cùng SQL, cùng `ProjectionUpsertBuilder.chunk(...)`, cùng thứ tự (PI → ELEMENT → JOB → INCIDENT → USER_TASK → VARIABLE).

Bỏ dependency `PShardStateStoreRegistry` khỏi constructor.

### 4.10. `projection/TimelineBatchWriter.java` → GIỮ NGUYÊN

Dùng lại làm nơi INSERT timeline event. Consumer gọi:

```java
timelineBatchWriter.writeBatch(ctx.timelineEvents());
```

Với `ctx.timelineEvents()` là `List<TimelinePendingEntry>` — nhưng `TimelinePendingEntry` đã bị xóa. **Đổi** `TimelineBatchWriter` sang nhận `List<TimelineEvent>` (record mới):

```java
public record TimelineEvent(
    long sequence, long processInstanceIdHash, String payloadJson) {}
```

Trùng với `TimelinePendingEntry` cũ (3 field giống hệt), đặt trong package `projection/`.

### 4.11. `projection/TimelineOutboxBuilder.java` → GIỮ + ĐỔI TÊN

Đổi tên `TimelineOutboxBuilder` → `TimelineEventBuilder` (chỉ đổi tên, logic giữ nguyên), package `projection/`. Consumer gọi `timelineEventBuilder.buildFromRecord(record, envId)`.

### 4.12. `processinstance/service/impl/ProcessInstanceCommandServiceImpl.java` → SỬA

- **Xóa** dòng `stateWriter.updateStatus(...)` ở 3 method `suspend`, `resume`, `terminate`. Thay bằng **chỉ** `repo.save(entity)` (đã có sẵn ở method terminate; bổ sung ở suspend/resume).
- **Xóa** import `InstanceStateCommandWriter`, field `stateWriter`.
- **Xóa** đoạn `cache.put(ENV_CACHE_PREFIX + zeebeKey, environmentId.toString(), ...)` ở `start()` — không còn `zeebe:env:` cache. Consumer resolve envId bằng cách tra `process_definition_versions`.
- **Xóa** field `cache` nếu không còn dùng — nhưng `ClockPort`, `objectMapper` vẫn cần. Kiểm tra `CachePort` khác dùng — nếu không, bỏ bean.

### 4.13. `jobgateway/service/impl/JobGatewayCommandServiceImpl.java` → SỬA

Thêm logic UPSERT `job_projection` worker-context:

```java
@Override
public void complete(String sessionId, long jobKey, Map<String, Object> variables) {
  // 1. Gọi Zeebe complete (giữ nguyên)
  jobs.complete(JobKey.of(jobKey), variables);

  // 2. XÓA dòng: sessions.onJobFinished(sessionId, jobKey);  ← session không còn

  // 3. UPSERT job_projection với worker context
  //    (để JobProjector biết locked_by_service_id khi nhận JOB.COMPLETED từ Kafka)
  upsertWorkerContext(jobKey);
}
```

`upsertWorkerContext` gọi `JdbcTemplate.update` với:

```sql
INSERT INTO job_projection (zeebe_key, locked_by_service_id, worker_instance_id, locked_by_service_name, status, environment_id, updated_at)
VALUES (?, ?, ?, ?, 'locked', ?, now())
ON CONFLICT (zeebe_key) DO UPDATE
SET locked_by_service_id = EXCLUDED.locked_by_service_id,
    worker_instance_id   = EXCLUDED.worker_instance_id,
    locked_by_service_name = EXCLUDED.locked_by_service_name,
    updated_at = now();
```

Worker context lấy từ `WorkerRepository` (Redis/memory) — `findActiveById(workerId)` → `serviceId`, `serviceName`, `environmentId`. Có thể lấy từ `ApiKeyAuthenticationFilter` gán vào `ActorPrincipal` — nhưng `complete` hiện nhận `sessionId`. **Sửa signature** `complete(String sessionId, ...)` → `complete(String workerId, UUID serviceId, UUID environmentId, ...)` và tương tự cho `fail`, `throwBpmnError` — **đồng bộ với File 2** (long-poll cần serviceId từ API key).

### 4.14. `jobgateway/session/StreamLifecycleManager.java` → SỬA (phối hợp File 2)

- **Xóa** method `cacheWorkerContext(long jobKey, WorkerSession session)` và lời gọi `cacheWorkerContext(...)` trong `tryDispatch`/`drainQueue` — vì không còn `zeebe:jobw:` cache. Đã chuyển sang `JobGatewayCommandServiceImpl` (4.13).
- Phần còn lại của `StreamLifecycleManager` **giữ nguyên** (sẽ tái sử dụng trong File 2 — worker long-poll).

### 4.15. `DeadLetterReplayService.java` → SỬA

Đổi nguồn replay:

- **Cũ**: gọi `ingestService.replayInternal(seq, request)` — không còn service này.
- **Mới**: publish lại vào Kafka topic `zeebe-records` (hoặc gọi trực tiếp `ZeebeRecordBatchListener.onBatch(records)` — không khuyến nghị vì phá transaction của consumer). **Chọn** publish vào Kafka topic bằng `KafkaTemplate<String, ZeebeRecordMessage>` — đơn giản, không phá offset.

Cần inject `KafkaTemplate`. Payload `dl.getPayload()` (JSON của record) → parse → `ZeebeRecordMessage` → send.

### 4.16. `PipelineAdminController.java` → GIỮ 1 PHẦN

Chỉ giữ:

- `GET /api/v1/zeebe-export/pipeline/dead-letters` (list)
- `POST /api/v1/zeebe-export/pipeline/dead-letters/{id}/replay`
- `POST /api/v1/zeebe-export/pipeline/dead-letters/replay-all`

Bỏ toàn bộ endpoint `/stats`, `/partitions`, `/resize`, `/batch` — không còn ý nghĩa. Bỏ dependency `BatchConfig`, `ResizeCoordinator`, `BatchPipelineLifecycle`, `PipelineStatsService`, `PShardStateStoreRegistry`.

### 4.17. `DeadLetterPort` + `DatabaseDeadLetterAdapter` → GIỮ, đơn giản hóa

- `DeadLetterPort` giữ.
- `DatabaseDeadLetterAdapter` giữ, nhưng bỏ dependency `ZeebeExportedRecord.walSequence()` — dùng `record.position()` thay thế. Nếu không có position, dùng `record.key()`. Schema `zeebe_export_dead_letters.wal_sequence` → đổi ý nghĩa: lưu Kafka offset. **Ghi chú**: không đổi schema (tránh migration rắc rối), chỉ đổi ngữ nghĩa. Hoặc thêm cột mới — nhưng không bắt buộc.

### 4.18. `ZeebeExportDeadLetterEntity` → GIỮ NGUYÊN

### 4.19. `application.yml` → SỬA

Bỏ toàn bộ block `platform.zeebe-export.pipeline.wal`, `.partition`, `.batch`, `.backpressure`, `.state-cache`. Bỏ `platform.zeebe-export.dedup.*`, `platform.zeebe.webhook-secret`. Bỏ `platform.zeebe-export.state.*` nếu không còn. Thay bằng:

```yaml
platform:
  zeebe-export:
    kafka:
      bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}
      topic: ${KAFKA_TOPIC_ZEEBE:zeebe-records}
      dead-letter-topic: ${KAFKA_TOPIC_ZEEBE_DLT:zeebe-records.DLT}
      consumer-group: ${KAFKA_CONSUMER_GROUP:platform-core-zeebe-consumer}
      concurrency: ${KAFKA_CONCURRENCY:4}          # = số partition
      max-poll-records: ${KAFKA_MAX_POLL_RECORDS:1000}
      max-poll-interval-ms: 300000
      session-timeout-ms: 45000
      auto-offset-reset: earliest
      batch-size-db: ${KAFKA_BATCH_DB:1000}
      listener-type: batch
    projection:
      timeline-enabled: true
```

Bỏ `spring.grpc.*` nếu chỉ dùng cho ingest cũ — nhưng nếu File 2 còn dùng gRPC cho Zeebe client thì giữ. Zeebe client dùng gRPC outbound, không cần `grpc.server` — có thể bỏ `grpc.server.*` vì không còn `IngestStreamService`.

### 4.20. `pom.xml` → SỬA

**Thêm**:

```xml
<dependency>
  <groupId>org.springframework.kafka</groupId>
  <artifactId>spring-kafka</artifactId>
</dependency>
```

**Xóa**:

```xml
<dependency><groupId>org.rocksdb</groupId><artifactId>rocksdbjni</artifactId></dependency>
<dependency><groupId>org.jctools</groupId><artifactId>jctools-core</artifactId></dependency>
<dependency><groupId>net.devh</groupId><artifactId>grpc-spring-boot-starter</artifactId></dependency>
```

**Xóa plugin** `protobuf-maven-plugin` khỏi `<build>`.

### 4.21. `PlatformCoreApplication.java` → SỬA

Bỏ `@ConfigurationPropertiesScan(basePackages = "...export.pipeline")` — không cần scan config cũ. Thêm `@EnableKafka` (nếu không có `@EnableKafka` tự động từ `spring-kafka` starter — thực tế Spring Boot auto-config đã bật).

### 4.22. Repo `zeebe-webhook-exporter` → XÓA, thay bằng cấu hình Kafka Exporter

Không cần code Core. Trong `zeebe broker application.yaml`:

```yaml
zeebe:
  broker:
    exporters:
      kafka:
        className: io.camunda.zeebe.exporter.KafkaExporter   # hoặc io.zeebe.exporter.kafka.KafkaExporter tuỳ version
        args:
          bootstrapServers: kafka:9092
          topic: zeebe-records
          producer:
            acks: all
            compression.type: lz4
            linger.ms: 5
            batch.size: 65536
          maxBatchSize: 500
          flushIntervalMs: 50
```

Kiểm tra tên class đúng với version Zeebe của bạn (8.7.5).

---

## 5. Data migration & schema

**Không cần migration mới** cho export pipeline. Các bảng read-model giữ nguyên:

- `process_instance_projection`, `element_instance_projection`, `variable_projection`, `job_projection`, `incident_projection`, `user_task_projection`, `process_instance_timeline_events`.
- `zeebe_export_dead_letters` giữ nguyên (chỉ đổi ngữ nghĩa `wal_sequence` → Kafka offset; không cần migration).
- Kafka offset lưu tại `__consumer_offsets` (Kafka internal).

**Cần chạy trước cutover**:

1. Tạo Kafka topic `zeebe-records` với số partition = số bạn muốn = `platform.zeebe-export.kafka.concurrency`.
2. Tạo topic `zeebe-records.DLT`.
3. Deploy Zeebe broker với Kafka exporter mới (tạm dừng webhook exporter).
4. Khởi động Core mới. Consumer bắt đầu từ `auto-offset-reset=earliest` → đọc toàn bộ record mà Kafka đã tích luỹ trong khi Core down.

---

## 6. Kiểm thử

| Loại        | Cách kiểm tra                                                                                                                                                           |
| ------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Unit         | `ZeebeRecordBatchListener` với mock `ProjectionWriter`; `ProcessInstanceProjector` với `ProjectionContext` in-memory.                                           |
| Integration  | Testcontainers Kafka + PostgreSQL. Produce 1000 record vào topic, assert `process_instance_projection` có 1000 row đúng.                                            |
| Idempotency  | Produce trùng 1 record 2 lần, assert UPSERT không tạo duplicate và status đúng.                                                                                    |
| Ordering     | Produce record PROCESS_INSTANCE (PROCESS) và VARIABLE cho cùng piKey vào cùng partition — assert VARIABLE được project sau (dùng `intent` và `created_at`). |
| Rebalance    | 2 consumer instance, kill 1, assert topic partition re-assigned, không mất record.                                                                                      |
| Backpressure | Producer nhanh hơn consumer — assert `consumer lag` tăng nhưng không OOM.                                                                                          |
| Dead letter  | Record malformed (thiếu key) — assert vào `zeebe-records.DLT` và bảng `zeebe_export_dead_letters`.                                                               |
| Command path | Gọi `POST /process-instances` start, assert entity + consumer không overwrite `started_by_*`.                                                                       |

---

## 7. Rollback plan

1. Giữ code cũ trong branch `legacy/webhook-export`.
2. Deploy Kafka exporter + Core mới. Nếu lỗi trong 24h → revert deploy Zeebe broker (tắt kafka exporter, bật webhook exporter) + deploy lại Core cũ.
3. WAL directory cũ giữ nguyên không xoá trong 7 ngày để có thể replay nếu cần.

---

## 8. Checklist cho agent

- [ ] Xoá toàn bộ file trong mục 2.
- [ ] Tạo file mới trong mục 3.
- [ ] Refactor các class giữ lại theo mục 4.
- [ ] Cập nhật `pom.xml` (mục 4.20).
- [ ] Cập nhật `application.yml` (mục 4.19).
- [ ] Cập nhật `PlatformCoreApplication` (mục 4.21).
- [ ] `mvn clean compile` — pass.
- [ ] Xoá `src/main/proto/`.
- [ ] Xoá repo `zeebe-webhook-exporter`.
- [ ] Không xoá `shared/realtime/coalescing/` sau khi move.
- [ ] Không xoá `application-{dev,staging,production}.yml` cũ, chỉ thêm override Kafka nếu cần.
