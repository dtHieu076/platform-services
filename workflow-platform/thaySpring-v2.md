
# Tái cấu trúc module `processinstance`

Đây là bản tổng hợp các việc nên làm. Giữ nguyên kiến trúc port/adapter, chỉ bỏ phần thừa và dùng công cụ của Spring Boot thay cho code viết tay.

> **Lưu ý về số liệu**
>
> - Mọi con số "không ai dùng" được đếm theo tham chiếu trong riêng module này. Hãy kiểm tra lại bằng *Find Usages* trong IDE vì module khác có thể đang dùng.
> - Số dòng tiết kiệm là ước lượng thô (±15%).
> - Mình đã đếm lại một số liệu so với tin nhắn trước: handler chỉ chuyển tiếp là **6** (gồm `GetById`), không phải 7.

## 1. Hiện trạng

**Tổng:** 203 file, khoảng 5.560 dòng.

| Tầng / thư mục                                                    | File | Dòng |
| -------------------------------------------------------------------- | ---: | ----: |
| `application/usecase` (handler)                                    |   19 | 1.101 |
| `infrastructure/persistence/adapter`                               |    8 |   805 |
| `infrastructure/zeebeexport`                                       |    1 |   628 |
| `infrastructure/persistence/entity`                                |    5 |   296 |
| `infrastructure/integration`                                       |   11 |   292 |
| `interfaces/rest` (controller)                                     |    1 |   283 |
| `interfaces/rest/mapper`                                           |    5 |   256 |
| `domain/valueobject`                                               |   21 |   249 |
| `application/view`                                                 |   22 |   228 |
| `application/port/out`                                             |   23 |   213 |
| `infrastructure/persistence/mapper`                                |    4 |   172 |
| `application/command`                                              |   12 |   166 |
| `application/port/in`                                              |   19 |   150 |
| `application/query`                                                |   11 |   132 |
| `domain/policy`                                                    |   10 |   118 |
| `domain/event`                                                     |   10 |    32 |
| Còn lại (model, repository, specification, request, zeebe, bpmn…) |   21 |  ~440 |

## 2. Kết quả dự kiến

| Chỉ số  | Trước | Sau (ước tính) |      Thay đổi |
| --------- | ------: | ----------------: | --------------: |
| Số file  |     203 |              ~126 |    −77 (−38%) |
| Số dòng |  ~5.560 |            ~4.150 | −1.400 (−25%) |

## 3. Các bước, theo thứ tự nên làm

| # | Hạng mục           |           File |              Dòng | Rủi ro     |
| - | -------------------- | -------------: | -----------------: | ----------- |
| 1 | Xoá code chết      |           −36 |             ~−300 | Thấp       |
| 2 | Controller và REST  |            −3 |             ~−175 | Thấp–TB   |
| 3 | Mapping và domain   |           −14 |             ~−335 | Trung bình |
| 4 | Tầng application    |           −24 |             ~−330 | Trung bình |
| 5 | Zeebe export adapter |              0 |             ~−200 | Trung bình |
| 6 | Query adapter        |              0 |              ~−60 | Thấp       |
|   | **Tổng**      | **−77** | **~−1.400** |             |

## 4. Chi tiết từng bước

### Bước 1: Xoá code chết (−36 file)

- [ ] **10 domain event**: `domain/event/*`. Không có tham chiếu, không có chỗ publish.
- [ ] **5 policy không ai gọi**: `ProcessInstanceHistoryPolicy`, `ProcessInstanceScopePolicy`, `ProcessInstanceStateTransitionPolicy`, `ResumeProcessInstancePolicy`, `SuspendProcessInstancePolicy`.
- [ ] **3 value object**: `BulkOperationMode`, `ConfirmationFlag`, `ProcessInstanceVariableValue`.
- [ ] **5 port out không có consumer**: `CurrentServicePrincipalPort`, `EnvironmentResolverPort`, `ScopeAuthorizationPort`, `InstanceTokenMoveRepositoryPort`, `ProcessInstanceExportPort`.
- [ ] **4 adapter của các port trên**: `CurrentServicePrincipalAdapter`, `EnvironmentResolverAdapter`, `ScopeAuthorizationAdapter`, `JpaInstanceTokenMoveRepositoryAdapter`.
- [ ] **Luồng GetById** (controller không gọi): `GetProcessInstanceByIdUseCase`, `GetProcessInstanceByIdHandler`, `GetProcessInstanceByIdQuery`, kèm method `get()` trong `ProcessInstanceQueryPort`.
- [ ] **3 query chưa dùng**: `ListProcessInstanceElementsQuery`, `ListProcessInstanceVariablesQuery`, `LookupProcessInstancesQuery`, kèm method `lookup()` trong `ProcessInstanceQueryPort`.
- [ ] **3 file `InstanceTokenMove`** (model, entity, repository): *chưa kiểm chứng*, nhiều khả năng chỉ phục vụ adapter đã xoá.

### Bước 2: Controller và REST (−3 file)

- [ ] Viết `HandlerMethodArgumentResolver` cho `@Env UUID environmentId` và `ActorPrincipal`. Gỡ 2–3 dòng resolve lặp ở mỗi method và thống nhất 2 header `X-Environment` / `X-Environment-Id`.
- [ ] Thay `new UUID(0L, 0L)` (8 chỗ) bằng `actor.id()`.
- [ ] Chuyển validate `page`, `pageSize`, `sortBy`, `sortDir`, `status` từ `ProcessInstanceRestMapper` sang Bean Validation (`@Min`, `@Max`, `@Pattern`) hoặc `Pageable`. File còn khoảng 30 dòng, giảm từ 141.
- [ ] Xoá 3 mapper giống hệt nhau: `ProcessInstanceDetailRestMapper`, `ProcessInstanceSummaryRestMapper`, `ProcessInstanceHistoryRestMapper`. Cho Query nhận thẳng `ActorPrincipal`.
- [ ] Controller trả `View` trực tiếp thay vì `ResponseEntity<?>`, và dùng `ResponseBodyAdvice` để bọc `ApiResponse` một lần.

### Bước 3: Mapping và domain (−14 file)

- [ ] **MapStruct** thay mapper viết tay: `ProcessInstanceJpaMapper`, `ProcessInstanceElementJpaMapper`, `ProcessInstanceVariableJpaMapper`, `ProcessInstanceTimelineEventJpaMapper`, `ProcessInstanceViewMapper`. File giữ nguyên nhưng còn là interface vài dòng.
- [ ] Xoá mapping `new ProcessInstanceView(...)` lặp ở `SyncProcessInstanceRecordHandler.toView` và 2 chỗ trong `JpaProcessInstanceQueryAdapter` (`get`, `lookup`). Dùng chung một mapper.
- [ ] **Bỏ ~12 value object bọc mỏng**, thay bằng `UUID`/`String`/`int`/`long`: `ProcessInstanceId`, `EnvironmentId`, `ProcessKey`, `ProcessDefinitionId`, `ProcessDefinitionVersion`, `ZeebeProcessInstanceKey`, `BusinessKey`, `ElementId`, `ElementName`, `ElementType`, `ElementInstanceKey`, `ProcessInstanceVariableName`. Riêng `BusinessKey` và `ElementName` (giới hạn 255 ký tự) chuyển thành `@Size` trên request. Xem lại `ElementType` trước khi xoá.
- [ ] **Giữ** các value object có luật thật: `ProcessInstanceStatus`, `ProcessInstanceStartedByType`, `TerminationReason`, `ManualOperationReason`, `TimelineEventSource`, `TimelineEventType`.
- [ ] Gộp `TerminateProcessInstancePolicy`, `TokenMovePolicy`, `VariableOverridePolicy` (logic giống hệt: ended + confirmed + reason ≥ 10 ký tự) thành một. Bỏ `@Component` để `domain/` không phụ thuộc Spring, hoặc đưa vào method của aggregate.
- [ ] `ProcessInstance`: chuyển sang record + `@With`/`toBuilder`, bỏ `transition()` copy tay 15 field.
- [ ] Lưu ý khi dùng MapStruct: entity lưu `status` và `startedByType` dạng chữ thường (`name().toLowerCase()`), nên cần `@Converter` hoặc custom mapping.

### Bước 4: Tầng application (−24 file, +1 file mới)

- [ ] **Bỏ 18 interface `*UseCase`** còn lại (`port/in`), inject thẳng handler vào controller. Mỗi interface chỉ có 1 impl và 1 người gọi.
- [ ] **Bỏ 5 handler chỉ chuyển tiếp** (`GetProcessInstanceDetail`, `GetProcessInstanceHistory`, `GetProcessInstanceSummary`, `GetProcessInstanceTimeline`, `ListProcessInstances`). Controller gọi thẳng `ProcessInstanceQueries`. Command vẫn đi qua handler.
- [ ] **Bỏ `CurrentActorPort` + `CurrentActorAdapter`**, vì chỉ chuyển tiếp sang `ActorContextPort` cùng signature.
- [ ] **Chọn một loại clock**: `StartProcessInstanceHandler` dùng `java.time.Clock`, các handler khác dùng `ClockPort`.
- [ ] **Thêm 1 helper** (`InstanceAuditTrail`) gói cặp `audit.record(...)` + `timeline.append(...)`. Cặp này lặp ở 6–7 handler, mỗi chỗ ~15 dòng. Phương án khác: handler publish event qua `ApplicationEventPublisher`, một listener `BEFORE_COMMIT` ghi audit + timeline.

### Bước 5: Zeebe export adapter (628 → ~400 dòng)

- [ ] Rút 3 khối log lớn trong `handle()` (started/finished/failed, 10+ tham số) thành 1 dòng debug, hoặc dùng `@Timed`.
- [ ] Bỏ `elapsedMillis`, `fieldLong`, `fieldText`, `parseVariableValue`. Dùng `objectMapper.treeToValue(...)` với record nhỏ có `@JsonIgnoreProperties(ignoreUnknown = true)`.
- [ ] Thay vòng retry bằng `Thread.sleep` bằng `@Retryable` (spring-retry).
- [ ] Kiểm tra adapter có dùng giá trị trả về của 3 `Sync*Handler` không. Nếu không, đổi thành `void` và xoá 3 hàm `toView` riêng.
- [ ] Bỏ interface `Sync*UseCase` (đã tính ở bước 4).

### Bước 6: Query adapter

- [ ] Chuyển điều kiện scope vào `Specification` (`findOne(byId.and(visibleTo(actor)))`) thay cho `enforceScope` lặp ở `JpaProcessInstanceQueryAdapter`, `JpaProcessInstanceHistoryQueryAdapter` và `StreamProcessInstanceBpmnHandler`.
- [ ] Gộp 2 phiên bản `resolveStartedByName` (đơn lẻ và batch).
- [ ] Sửa N+1 trong `list()`: `incidents.countOpenIncidents` đang gọi cho từng dòng. Gộp thành 1 query `GROUP BY`.

## 5. Giữ nguyên

| Thành phần                                                                                                                                                                                                                                 | Lý do                                            |
| -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------- |
| Port out:`ZeebeProcessInstanceCommandPort`, `ZeebeProcessInstanceModificationPort`, `AuditLogPort`, `ProcessDefinitionLookupPort`, `ServiceProcessPermissionPort`, `ProcessInstanceTimelineAppendPort`, các `*RepositoryPort` | Ranh giới thật (công nghệ hoặc module khác) |
| Cấu trúc`domain` / `application` / `infrastructure` / `interfaces`                                                                                                                                                                 | Hướng dependency không đổi                   |
| Command / Query / View dạng record                                                                                                                                                                                                          | Gọn, rõ ý nghĩa                               |
| `ProcessInstanceJpaSpecification`, Spring Data repository                                                                                                                                                                                  | Đã đúng cách của Spring                     |

## 6. Lỗi phát hiện kèm theo (sửa trong lúc tái cấu trúc)

| Vấn đề                                                                                                                                                        | Vị trí                                                                            | Sửa ở bước                                                |
| ---------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------- | ------------------------------------------------------------- |
| Suspend/Resume không validate trạng thái, instance đã kết thúc vẫn suspend được                                                                       | `SuspendProcessInstanceHandler`, `ResumeProcessInstanceHandler`                 | 3 (đưa luật vào`suspend()`/`resume()` của aggregate) |
| Actor hardcode`new UUID(0L, 0L)`, audit log ghi actor toàn số 0                                                                                              | `ProcessInstanceController` (8 chỗ)                                              | 2                                                             |
| Kiểm tra scope BPMN yếu hơn nơi khác: chỉ xét`scopeTeamIds` không rỗng, không so owner team                                                          | `StreamProcessInstanceBpmnHandler`                                                | 6                                                             |
| Truyền`processInstanceId` vào chỗ cần `processDefinitionId`, hardcode version `1`                                                                      | `ListBpmnTargetElementsHandler`                                                   | Riêng                                                        |
| `cancel`, `setVariable`, `moveToken` rỗng: terminate, update variable, move token chỉ đổi DB, không tác động Zeebe                                 | `ZeebeProcessInstanceCommandAdapter`, `ZeebeProcessInstanceModificationAdapter` | Riêng (có thể là stub tạm)                               |
| `BpmnTargetElementParserAdapter` luôn trả `List.of()`, `PreviewBulkTerminate` luôn trả `(0, false)`, `BackgroundJobAdapter` trả UUID ngẫu nhiên | Các adapter/handler tương ứng                                                   | Riêng (stub)                                                 |
| N+1 query khi list                                                                                                                                               | `JpaProcessInstanceQueryAdapter.list`                                             | 6                                                             |

## 7. Điểm cần kiểm tra trước khi làm từng bước

| Bước | Cần kiểm tra                                                                                             |
| ------ | ---------------------------------------------------------------------------------------------------------- |
| 1      | Find Usages toàn project cho event, policy, port, value object sắp xoá                                  |
| 2      | Client đang gửi header`X-Environment` hay `X-Environment-Id`. Hợp nhất sẽ ảnh hưởng client cũ |
| 3      | Thứ tự annotation processor (Lombok trước MapStruct), và mapping`status` chữ thường              |
| 4      | Nếu dùng event: audit phải ghi cùng transaction với thao tác chính (`BEFORE_COMMIT`)              |
| 5      | Retry của exporter vẫn phải chịu được độ trễ khi instance chưa được insert (~3s hiện tại)  |
| 6      | Trả 404 thay vì 403 là thay đổi hành vi API, cần báo cho client                                    |

## 8. Phương án mở rộng (tuỳ chọn)

Với aggregate đơn giản, dùng luôn JPA entity làm domain model, bỏ thêm entity riêng, mapper và repository adapter. Mức giảm ước tính khoảng 400–500 dòng nữa, đổi lại domain không còn thuần (lẫn annotation JPA). Chỉ nên cân nhắc sau khi 6 bước trên đã xong.
