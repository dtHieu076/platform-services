```markdown
# Quy tắc code — Self-Healing Module

> Mục tiêu tối thượng: **code không bị phân tán nhiều file gây khó hiểu**. Mỗi file phải có lý do tồn tại rõ ràng, mỗi class phải đại diện cho một khái niệm nghiệp vụ có thật.

---

## 1. Nền tảng

**Framework:** Spring Boot (Spring 6+, Jakarta EE).

**Ngôn ngữ:** Java 17+ (record, sealed, pattern matching, switch expression).

**Định hướng:** ưu tiên **đọc code dễ hiểu** hơn **tuân thủ pattern thuần lý thuyết**. Nếu một pattern làm code phân tán mà không mang lại giá trị thực, không dùng.

---

## 2. Quy tắc cốt lõi — khi nào tách class, khi nào gộp

### 2.1 Nguyên tắc "một nghiệp vụ — một class"

Nếu nhiều hành vi **cùng phục vụ một nghiệp vụ duy nhất** và **chỉ được gọi từ một nơi**, đặt chung một class.

**Ví dụ đúng:**
- 7 action executor (`RetryActionExecutor`, `CancelInstanceActionExecutor`, ...) đều thực hiện "execute remediation action" cho `RemediationOrchestrator` → gộp thành `ActionExecutors`.
- `LlmBudgetGuard` + `LlmCallLogger` đều phục vụ "guard lời gọi LLM" cho `LlmDiagnoser` → gộp thành private methods.

**Ví dụ sai:**
- Tách `RedactionAuditRecorder` chỉ để log 1 dòng trong `ContextPackOrchestrator`.
- Tách `ActionAllowlist` chỉ để chứa 1 `EnumMap` mà `PolicyGate` là nơi duy nhất dùng.

### 2.2 Nguyên tắc "2 nơi trở lên mới tách"

Chỉ tách class riêng khi:
- Có **≥ 2 nơi dùng thực sự** (không tính test), **hoặc**
- Là **contract** đi qua nhiều layer (VO, DTO, interface).

**Ví dụ đúng:**
- `PolicyGate` — dùng ở `RemediationOrchestrator` **và** `RemediationController` → tách.
- `DiagnosisSchema` — contract LLM, đi qua `LlmDiagnoser` → `DiagnosisResult` → `FailureLifecycleService` → `FailureLifecycleServiceImpl` (4 tầng) → tách.
- `DiagnosisResult` — DTO đi qua service interface → tách.

**Ví dụ sai:**
- `DiagnosisSchemaParser` — chỉ `LlmDiagnoser` dùng → gộp.
- `ContextBudget` — chỉ là parameter của `ContextPackOrchestrator` → gộp thành nested record.

### 2.3 Bảng quyết định nhanh

| Tình huống | Hành động |
|---|---|
| Class A chỉ được inject ở class B | Gộp thành private method/field trong B |
| Class A được inject ở ≥ 2 class | Tách riêng |
| Class A là VO/DTO/contract đi qua ≥ 2 layer | Tách riêng |
| Class A là Strategy có registry dispatch | Tách riêng (registry cần polymorphism) |
| Class A là Port/Adapter cho external system | Tách riêng (test/mock + future-proof) |
| Class A chỉ là wrapper 1 dòng quanh class khác | Gộp |
| Class A là enum/constant dùng 1 nơi | Nested vào class dùng nó |
| Class A là enum/constant dùng ≥ 2 nơi | Tách thành file riêng |

---

## 3. Quy tắc đặt logic vào đúng chỗ

### 3.1 Domain logic → Entity

Nếu logic **mô tả hành vi hoặc invariant của một entity**, đặt trong entity đó — bất kể có bao nhiêu nơi dùng.

**Ví dụ đúng:**
```java
// RemediationRunEntity.java
public static String computeIdempotencyKey(
    UUID failureId, RemediationActionType actionType, Map<String, Object> params) {
  // hash từ (failureId, actionType, params) — domain invariant của run
}
```

Không đặt ở utility lơ lửng `IdempotencyKeys`.

**Ví dụ đúng khác:**

```java
// FailureEntity.java
public void triage(ClassificationSource source, Map<String, Object> diagnosis, Instant now) {
  requireStatus(FailureStatus.DETECTED);
  this.classificationSource = source;
  this.diagnosis = diagnosis;
  this.status = FailureStatus.TRIAGED;
  this.triagedAt = now;
  this.updatedAt = now;
}
```

Logic chuyển trạng thái thuộc về entity, không thuộc service.

### 3.2 Application logic → Service

Nếu logic **điều phối nhiều entity/repository/port**, đặt ở `@Service`.

**Ví dụ:**

- `FailureLifecycleServiceImpl.applyLlmDiagnosis()` — orchestrate: load entity → build diagnosis map → gọi `entity.triage()` → lưu transition → save.

### 3.3 Cross-cutting logic → Component riêng (khi có ≥ 2 nơi)

Nếu logic **áp dụng cho nhiều loại đối tượng độc lập** (policy, validation, rate limit), tách component.

**Ví dụ:**

- `PolicyGate.evaluate(failure, actionType)` — chính sách chung, dùng ở orchestrator và controller.

### 3.4 Helper 1 nơi → private method

Nếu logic chỉ phục vụ 1 class, đặt private trong class đó — **kể cả khi > 20 dòng**.

**Ví dụ đúng:**

```java
// ContextPackOrchestrator
private void recordRedactionAudit(...) { log.info(...); }
private PackBudget budget() { ... }
private record PackBudget(...) { ... }
```

### 3.5 Static utility — chỉ khi thực sự stateless

Chỉ dùng `static` khi:

- Không cần Spring inject gì.
- Không phụ thuộc state/config.
- Không có side effect (hoặc side effect rất rõ ràng).

**Ví dụ:** `FindingIdGenerator.from(group, content)` — chỉ hash SHA-256, không inject gì.

**Không dùng static cho:**

- Bất cứ thứ gì cần `ClockPort`, `CachePort`, repository, hoặc config.
- Utility mà sau này có thể cần mock trong test.

---

## 4. Pattern bắt buộc tách class — không gộp

Các trường hợp sau **luôn tách**, dù chỉ 1 nơi dùng:

### 4.1 Strategy Pattern có registry

Khi có **≥ 3 biến thể** của cùng interface và cần dispatch động.

```java
// 7 EvidenceExtractor implement cùng interface, dispatch qua registry
public interface EvidenceExtractor { ... }
public class EvidenceExtractorRegistry { ... }
```

Lý do: registry cần polymorphic injection, gộp sẽ mất tính mở rộng.

### 4.2 Port / Adapter cho external system

Khi code chạm vào system bên ngoài (HTTP, DB external, message queue).

```java
public interface WorkflowActionPort { ... }
public class WorkflowActionAdapter implements WorkflowActionPort { ... }
```

Lý do: cần mock trong test, cần thay thế implementation.

### 4.3 Contract / VO đi qua ≥ 2 layer

Khi object đi qua Controller ↔ Service ↔ Domain.

```java
// domain/vo/PolicyDecision.java — đi qua Pipeline, Service, Controller
public record PolicyDecision(Outcome outcome, String reason) { ... }
```

Lý do: đặt trong layer nào cũng tạo coupling sai chiều.

### 4.4 JPA Entity / Repository / Controller / DTO

Theo convention Spring — luôn tách riêng.

---

## 5. Anti-pattern cần tránh

### 5.1 God Class

**Triệu chứng:** constructor > 10 dependencies, file > 500 dòng, nhiều trách nhiệm không liên quan.

**Ví dụ hiện tại cần cải thiện:** `ContextPackOrchestrator` có 18 deps — có thể giảm bằng cách nhóm thành record `FailureContextSources`.

**Cách xử lý:** nhóm dependency theo domain, dùng `record` để bundle — **không tách class mới**.

```java
public record FailureContextSources(
    JobLifecycleSourcePort jobs,
    ChangeEventSourcePort changes,
    // ...
) {}
// Constructor giảm từ 18 → 10 deps, vẫn 1 class
```

### 5.2 Utility rải rác

**Triệu chứng:** nhiều class `*Helper`, `*Util`, `*Service` mà mỗi class chỉ có 1–2 method, được gọi 1 nơi.

**Cách xử lý:** xác định logic thuộc entity nào (→ gộp vào entity), thuộc service nào (→ private method), hay cross-cutting thực sự (→ mới tách).

### 5.3 Wrapper vô nghĩa

**Triệu chứng:** class chỉ delegate 100% sang class khác, không thêm logic.

**Cách xử lý:** gộp — hoặc xóa, gọi trực tiếp class thật.

### 5.4 Tách theo "concern" giả tạo

**Triệu chứng:** tách `XxxParser`, `XxxValidator`, `XxxLogger` khỏi `XxxService` dù chỉ `XxxService` dùng.

**Cách xử lý:** gộp thành private methods — `parseDiagnosis`, `validateDiagnosis`, `logCall` trong `LlmDiagnoser`.

---

## 6. Checklist khi viết code mới

Trước khi tạo file/class mới, trả lời các câu hỏi:

1. **Có ≥ 2 nơi dùng không?** → Không: cân nhắc gộp private.
2. **Là domain logic của entity nào?** → Có: đặt trong entity.
3. **Là contract/VO/DTO đi qua ≥ 2 layer?** → Có: tách riêng.
4. **Là Strategy/Port/Adapter?** → Có: tách riêng.
5. **Là JPA Entity / Repository / Controller?** → Tách theo convention.
6. **Là cross-cutting (policy, rate limit, validation)?** → Tách nếu dùng ≥ 2 nơi, gộp nếu 1 nơi.
7. **Có thể đặt private trong class đang dùng không?** → Nếu có, luôn ưu tiên private.

Nếu tất cả đều "không" → **đừng tạo file mới**, đặt private trong class đang dùng.

---

## 7. Quy ước đặt tên

| Loại              | Hậu tố            | Ví dụ                                     |
| ------------------ | ------------------- | ------------------------------------------- |
| Domain entity      | `Entity`          | `FailureEntity`, `RemediationRunEntity` |
| Repository         | `Repository`      | `FailureRepository`                       |
| Service interface  | `Service`         | `FailureQueryService`                     |
| Service impl       | `ServiceImpl`     | `FailureQueryServiceImpl`                 |
| Controller         | `Controller`      | `FailureController`                       |
| Port (outbound)    | `Port`            | `WorkflowActionPort`                      |
| Adapter (outbound) | `Adapter`         | `WorkflowActionAdapter`                   |
| Strategy           | mô tả hành vi    | `EvidenceExtractor`, `SignalDetector`   |
| VO/DTO             | danh từ            | `ContextPack`, `PolicyDecision`         |
| Utility stateless  | danh từ số nhiều | `FindingIdGenerator`, `IdempotencyKeys` |
| Worker (scheduled) | `Worker`          | `RemediationPollWorker`                   |

**Không dùng:** `Helper`, `Util`, `Manager`, `Handler` khi không rõ nghĩa. Nếu buộc phải dùng, chứng tỏ class chưa rõ trách nhiệm — cần đặt lại.

---

## 8. Quy ước package

```
com.workflowplatform.core.selfhealing/
├── controller/         # REST endpoints
├── service/            # application logic (interface + impl/)
├── domain/
│   ├── entity/         # JPA entities + domain logic
│   ├── enums/          # enum dùng ≥ 2 nơi
│   └── vo/             # value objects / DTO domain
├── repository/         # Spring Data JPA
├── integration/        # Port + Adapter cho external systems
├── pipeline/           # pipeline stages (context, detection, triage, remediation, verification)
├── config/             # @Configuration + @ConfigurationProperties
├── dto/                # request/response cho controller
└── common/             # utility stateless thật sự dùng ≥ 2 nơi
```

**Quy tắc:** mỗi package con phải có **≥ 2 file** hoặc **≥ 1 file được dùng ≥ 2 nơi**. Package rỗng sau khi gộp → xóa.

---

## 9. Checklist khi refactor (rút gọn)

Khi rà một thư mục:

1. Liệt kê mọi file → đếm số nơi dùng từng file (grep import/field).
2. File chỉ dùng 1 nơi + không phải Strategy/Port/Contract/Entity → **gộp**.
3. File là domain logic (thao tác trên entity) → **chuyển vào entity**.
4. File là utility stateless (hash, format, convert) → **giữ static, đổi tên thành danh từ**.
5. File là cross-cutting (policy, rate limit) + dùng ≥ 2 nơi → **giữ tách**.
6. File là god class → **nhóm dependency bằng record**, không tách class.

Sau refactor:

- `grep` các class đã xóa → phải không còn match.
- Chạy integration test cho flow chính (create → update → resolve).
- Kiểm tra Spring context load (constructor injection phải OK).

---

## 10. Ví dụ minh họa — Case Study `pipeline/remediation/`

### Trước (14 file)

```
IdempotencyService.java
RemediationOrchestrator.java
RemediationPollWorker.java
action/
  ActionExecutor.java
  ActionExecutorRegistry.java
  CancelInstanceActionExecutor.java
  CompensationActionExecutor.java
  CustomWebhookActionExecutor.java
  EscalateActionExecutor.java
  ModifyTokenActionExecutor.java
  ResolveWithVariableActionExecutor.java
  RetryActionExecutor.java
policy/
  ActionAllowlist.java
  PolicyGate.java
```

### Sau (4 file)

```
RemediationOrchestrator.java        # giữ
RemediationPollWorker.java          # giữ
action/
  ActionExecutors.java              # gộp 9 file
policy/
  PolicyGate.java                   # gộp ActionAllowlist
```

`IdempotencyService` → chuyển thành `RemediationRunEntity.computeIdempotencyKey()` (domain logic về đúng entity).

### Phân tích quyết định

| File gốc                      | Số nơi dùng                         | Loại               | Quyết định                |
| ------------------------------ | -------------------------------------- | ------------------- | ---------------------------- |
| `ActionExecutor` (interface) | 1 (registry inject `List`)           | Strategy            | Gộp → switch               |
| `ActionExecutorRegistry`     | 1 (`Orchestrator`)                   | Dispatch            | Gộp → switch               |
| 7 `*ActionExecutor`          | mỗi cái 1 (qua registry)             | Strategy impl       | Gộp → 7 private methods    |
| `ActionAllowlist`            | 1 (`PolicyGate`)                     | Constant map        | Gộp → nested enum `Risk` |
| `PolicyGate`                 | 2 (`Orchestrator` + `Controller`)  | Cross-cutting       | **Giữ tách**         |
| `IdempotencyService`         | 2 (`Orchestrator` + `ServiceImpl`) | Domain logic        | Chuyển vào entity          |
| `RemediationOrchestrator`    | 3                                      | Application service | **Giữ tách**         |
| `RemediationPollWorker`      | 1 (scheduler)                          | Entry point         | **Giữ tách**         |

### Kết quả định lượng

- File: 14 → 4 (−71%).
- Injection `WorkflowActionPort`: 5 → 1.
- Switch exhaustiveness: thêm action mới → compile error (không còn lỗi runtime).

---

## 11. Tóm tắt 3 giây

> **Một nghiệp vụ → một class.**
> **Một nơi dùng → private.**
> **Hai nơi dùng → tách.**
> **Domain logic → entity.**
> **Cross-cutting + 2 nơi → component riêng.**
> **Contract/VO đa layer → luôn tách.**

---

*File này là nguồn tham chiếu chính khi review code trong module `self-healing`. Mọi PR vi phạm quy tắc cần có comment giải thích lý do ngoại lệ.*

```

```
