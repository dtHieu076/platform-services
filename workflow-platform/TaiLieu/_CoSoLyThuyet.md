# Giải thích về các loại record trong Zeebe

Để hiểu luồng đồng bộ, bạn cần nắm rõ **record là gì** và **tại sao Core lại bỏ một số loại**. Tôi sẽ giải thích từ gốc.

---

## 1. Record là gì?

Khi có bất kỳ thay đổi nào trong Zeebe (start instance, job activated, variable updated, incident created, ...), **Zeebe Exporter** sẽ phát ra một **record** — một gói dữ liệu JSON mô tả sự kiện đó.

Mỗi record có **2 nhãn quan trọng nhất**:

| Nhãn                    | Ý nghĩa                                                   | Ví dụ                                        |
| ------------------------ | ----------------------------------------------------------- | ---------------------------------------------- |
| **`recordType`** | Loại record — trả lời "**đây là gì?**"        | `COMMAND`, `EVENT`, `COMMAND_REJECTION`  |
| **`valueType`**  | Đối tượng record — trả lời "**về cái gì?**" | `JOB`, `PROCESS_INSTANCE`, `VARIABLE`    |
| **`intent`**     | Hành động cụ thể                                       | `CREATED`, `ACTIVATED`, `COMPLETED`, ... |

Ví dụ 1 record thực tế:

```json
{
  "key": 2251799813685249,
  "position": 12345,
  "partitionId": 1,
  "recordType": "EVENT",
  "valueType": "JOB",
  "intent": "ACTIVATED",
  "timestamp": "2024-01-15T10:30:00Z",
  "value": {
    "jobKey": 2251799813685249,
    "type": "payment-service",
    "processInstanceKey": 2251799813685000,
    "elementId": "Task_Payment",
    "worker": "default",
    "retries": 3,
    "deadline": 1705316400000
  }
}
```

→ Đọc record này: "**Một EVENT liên quan đến JOB vừa được ACTIVATED**".

---

## 2. `recordType` — Có bao nhiêu loại?

Zeebe có **3 loại `recordType` chính**:

### 2.1. `COMMAND` — Yêu cầu / Lệnh

**Bản chất:** Đây là **yêu cầu** gửi tới Zeebe, **chưa chắc** được thực hiện. Nó chỉ nói "tôi muốn làm điều này".

**Ví dụ:**

- Client gọi API `startProcessInstance` → Zeebe phát ra `COMMAND / PROCESS_INSTANCE / CREATE`.
- SDK worker gọi `completeJob` → Zeebe phát ra `COMMAND / JOB / COMPLETE`.

**Đặc điểm:**

- Có thể bị **từ chối** (rejected) nếu không hợp lệ.
- Có thể **không bao giờ** trở thành `EVENT` (nếu fail validation).
- Chỉ là **ý định**, không phải **sự thật**.

### 2.2. `EVENT` — Sự kiện / Sự thật

**Bản chất:** Đây là **kết quả cuối cùng** đã xảy ra trong Zeebe. Nó là **sự thật** không thể phủ nhận.

**Ví dụ:**

- `EVENT / PROCESS_INSTANCE / ELEMENT_ACTIVATED` → instance đã được kích hoạt.
- `EVENT / JOB / COMPLETED` → job đã hoàn thành.
- `EVENT / VARIABLE / UPDATED` → biến đã được cập nhật.

**Đặc điểm:**

- Đã được **commit** vào state của Zeebe.
- Là **nguồn sự thật** về trạng thái hệ thống.
- **Đây là thứ Core cần** để đồng bộ DB.

### 2.3. `COMMAND_REJECTION` — Yêu cầu bị từ chối

**Bản chất:** Khi một `COMMAND` không hợp lệ (sai state, fail validation...), Zeebe phát ra record này để báo "tao không làm được".

**Ví dụ:**

- Client gọi `completeJob` cho một job đã completed → `COMMAND_REJECTION`.
- Client start instance với process key không tồn tại → `COMMAND_REJECTION`.

**Đặc điểm:**

- Đây là **thông báo lỗi**, không phải sự kiện state.
- Core **không cần** xử lý — vì không có gì thay đổi trong DB.

---

## 3. `valueType` — Có bao nhiêu loại?

`valueType` phong phú hơn nhiều. Zeebe có **hơn 20 loại**, nhưng Core chỉ quan tâm 5 loại. Đây là danh sách đầy đủ các loại phổ biến:

| `valueType`             | Ý nghĩa                                        | Core có xử lý? |
| ------------------------- | ------------------------------------------------ | ----------------- |
| `PROCESS_INSTANCE`      | Vòng đời process instance, element activation | ✅                |
| `JOB`                   | Job được tạo, activated, completed, failed   | ✅                |
| `VARIABLE`              | Biến được tạo/cập nhật                    | ✅                |
| `INCIDENT`              | Incident được tạo/giải quyết               | ✅                |
| `USER_TASK`             | User task được tạo/claim/complete            | ✅                |
| `DEPLOYMENT`            | Process definition được deploy                | ❌                |
| `PROCESS`               | Metadata của process definition                 | ❌                |
| `MESSAGE`               | Message được publish/correlate                | ❌                |
| `MESSAGE_SUBSCRIPTION`  | Subscription cho message                         | ❌                |
| `TIMER`                 | Timer được tạo/trigger                       | ❌                |
| `SIGNAL`                | Signal được broadcast                         | ❌                |
| `ERROR`                 | Error được throw                              | ❌                |
| `ESCALATION`            | Escalation                                       | ❌                |
| `DECISION`              | DMN decision                                     | ❌                |
| `DECISION_REQUIREMENTS` | DMN requirements                                 | ❌                |
| `RESOURCE_DEPLOYMENT`   | Resource deploy (BPMN file)                      | ❌                |
| `PROCESS_EVENT`         | Process-level event                              | ❌                |
| `COMMAND_DISTRIBUTION`  | Command được phân phối giữa các partition | ❌                |
| `CLOCK`                 | Clock tick                                       | ❌                |
| `SBE_UNKNOWN`           | Unknown/extension                                | ❌                |

→ Core chỉ lấy **5 loại** đầu tiên. Còn lại **bị filter bỏ**.

---

## 4. Tại sao Core bỏ `COMMAND` / `COMMAND_REJECTION`?

Đây là **quyết định thiết kế quan trọng nhất**. Hãy hiểu 4 lý do:

### Lý do 1: `COMMAND` chưa chắc thành công

Khi client gọi `startProcessInstance`, Zeebe phát ra `COMMAND`. Nhưng:

- Nếu process key không tồn tại → command bị reject.
- Nếu process đang suspended → command bị reject.
- Nếu client bị timeout → command có thể không được xử lý.

→ **Không thể tin `COMMAND` là sự thật.** Chỉ tin `EVENT`.

### Lý do 2: `COMMAND` có thể sinh ra 0, 1, hoặc nhiều `EVENT`

- Start instance: 1 `COMMAND` → nhiều `EVENT` (activate process, activate start event, activate task, ...).
- Complete job: 1 `COMMAND` → 1 `EVENT` (job completed) + nhiều `EVENT` khác (element completed, sequence flow taken, ...).

→ Nếu Core lưu cả `COMMAND` và `EVENT`, dữ liệu sẽ **trùng lặp**.

### Lý do 3: `COMMAND` không mang đủ thông tin

Ví dụ `COMMAND / PROCESS_INSTANCE / CREATE` chỉ chứa:

```json
{
  "bpmnProcessId": "order-process",
  "variables": {...}
}
```

Nhưng `EVENT / PROCESS_INSTANCE / ELEMENT_ACTIVATED` mới chứa:

```json
{
  "processInstanceKey": 2251...,
  "processDefinitionKey": 2251...,
  "version": 3,
  "bpmnProcessId": "order-process",
  "elementId": "StartEvent_1",
  "elementType": "START_EVENT",
  ...
}
```

→ Chỉ `EVENT` mới có `processInstanceKey` (khóa chính), `elementId`, `version`... để Core lưu DB.

### Lý do 4: Hiệu năng

Nếu Core lưu cả `COMMAND`:

- Số record tăng **~2x** (vì hầu hết sự kiện có cả COMMAND và EVENT).
- DB phình to gấp đôi.
- Logic dedup phức tạp hơn (phải phân biệt 2 loại).

→ Bỏ `COMMAND` giúp **giảm tải 50%** cho toàn hệ thống.

---

## 5. Tại sao Core bỏ `DEPLOYMENT`, `MESSAGE`, `TIMER`, ...?

Core là **workflow runtime monitor** — nó tập trung vào **trạng thái runtime của process instance**, không phải tất cả mọi thứ Zeebe làm.

### 5.1. `DEPLOYMENT` — Core không cần

Deployment đã được Core **chủ động quản lý** qua API riêng:

- `ProcessDefinitionDeploymentService.deploy()` gọi Zeebe SDK trực tiếp.
- Core đã có bảng `process_definitions`, `process_definition_versions`.

→ Không cần đồng bộ lại `DEPLOYMENT` record từ Exporter.

### 5.2. `MESSAGE` / `SIGNAL` — Core không cần

Message và signal là **cơ chế trigger**, không phải **state**. Khi message được correlate, nó sẽ sinh ra `PROCESS_INSTANCE`/`JOB` event → Core bắt qua đó là đủ.

### 5.3. `TIMER` — Core không cần

Timer chạy **hoàn toàn trong Zeebe**. Khi timer trigger, nó sinh ra `PROCESS_INSTANCE` element event → Core bắt được.

### 5.4. `DECISION` / `ESCALATION` / `ERROR` — Core không cần

Đây là các **cơ chế BPMN nâng cao**. Core quan tâm tới **kết quả cuối cùng** (job, incident, variable) thay vì cơ chế sinh ra nó.

### Nguyên tắc chung

> Core chỉ lưu những gì **người dùng cuối cần xem** trên UI: process instance, job, variable, incident, user task.
> Mọi thứ khác là **chi tiết nội bộ của Zeebe** — không cần đồng bộ.

---
