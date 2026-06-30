# Workflow Platform — Đặc tả API (Phần 2 — Bổ sung đầy đủ Use Case)

> **Phiên bản:** 0.2 (Draft)
> **Tài liệu tham chiếu:** `01-workflow-platform-overview.md`, `02-usecase-spec.md`, `03-database-spec.md`, `Workflow-Platform-API-Spec.md` (Phần 1 — MVP)
> **Phạm vi:** Toàn bộ API còn lại cho các use case **chưa** thuộc tập MVP Phần 1 (UC-04→12 trừ UC-01, UC-17/18/21/22/23, UC-24, UC-29→32, UC-37→40, UC-42→47, UC-50→58, UC-68; UC-65→69 được note lại để xác nhận tái sử dụng).
> **Quy ước chung:** Áp dụng nguyên trạng mục 1 (Base URL, Auth, response envelope, HTTP status, error envelope, header bắt buộc) của tài liệu Phần 1 — không lặp lại ở đây.

---

## 0. Bổ sung Database cần thiết trước khi dùng các API ở tài liệu này

---

## Mục lục

- [1. Nhóm 1 — Process Definition (bổ sung)](#1-nhóm-1--process-definition-bổ-sung)
- [2. Nhóm 2 — Process Instance (bổ sung)](#2-nhóm-2--process-instance-bổ-sung)
- [3. Nhóm 3 — Task, Topic &amp; Incident (bổ sung)](#3-nhóm-3--task-topic--incident-bổ-sung)
- [4. Nhóm 4 — Service vệ tinh (bổ sung)](#4-nhóm-4--service-vệ-tinh-bổ-sung)
- [5. Nhóm 5 — Cấu hình hệ thống &amp; Môi trường (bổ sung)](#5-nhóm-5--cấu-hình-hệ-thống--môi-trường-bổ-sung)
- [6. Nhóm 6 — User &amp; Phân quyền (bổ sung)](#6-nhóm-6--user--phân-quyền-bổ-sung)
- [7. Nhóm 7 — Giám sát &amp; Báo cáo (mới)](#7-nhóm-7--giám-sát--báo-cáo-mới)
- [8. Nhóm 9 — Tích hợp hệ thống ngoài (bổ sung)](#8-nhóm-9--tích-hợp-hệ-thống-ngoài-bổ-sung)
- [9. Bảng tổng hợp UC → API (đầy đủ 69 UC)](#9-bảng-tổng-hợp-uc--api-đầy-đủ-69-uc)
- [10. Phụ lục bổ sung](#10-phụ-lục-bổ-sung)

---

## 1. Nhóm 1 — Process Definition (bổ sung)

---

### `POST /process-definitions/:id/suspend`

**UC-05** — Vô hiệu hoá tạm thời process definition.

**Quyền yêu cầu:** `process.suspend` — Process Owner (scope), Platform Admin

**Request Body**

| Field                         | Kiểu    | Bắt buộc | Mô tả                                                        |
| ----------------------------- | -------- | ---------- | -------------------------------------------------------------- |
| `suspend_running_instances` | boolean? |            | Có suspend luôn các instance đang chạy. Default:`false` |
| `reason`                    | string?  |            | Lý do (khuyến nghị nhập)                                   |

**Response `200 OK`**

```json
{
  "success": true,
  "data": { "id": "uuid", "status": "suspended", "suspended_instance_count": "integer", "updated_at": "datetime" },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý**

```
ProcessDefinitionService.suspend(id, dto, currentUser):
1. LOAD + kiểm tra scope; nếu status != 'active' → throw 422 PROCESS_ALREADY_SUSPENDED
2. GỌI CAMUNDA: PUT /engine-rest/process-definition/key/:key/suspended
   Body: { suspended: true, includeProcessInstances: dto.suspend_running_instances }
3. UPDATE process_definitions SET status='suspended'
4. Nếu suspend_running_instances=true: UPDATE process_instances SET status='suspended'
   WHERE process_definition_id=:id AND status='running'
5. GHI AUDIT LOG action='process.suspend', reason=dto.reason
6. RETURN
```

---

### `POST /process-definitions/:id/activate`

**UC-06** — Kích hoạt lại process definition đã suspend.

**Quyền yêu cầu:** `process.activate` — Process Owner (scope), Platform Admin

**Response `200 OK`**

```json
{ "success": true, "data": { "id": "uuid", "status": "active", "updated_at": "datetime" }, "meta": {} }
```

**Các bước xử lý**

```
ProcessDefinitionService.activate(id, currentUser):
1. LOAD + kiểm tra scope; nếu status != 'suspended' → throw 422
2. GỌI CAMUNDA: PUT /engine-rest/process-definition/key/:key/suspended { suspended: false }
3. UPDATE process_definitions SET status='active'
4. GHI AUDIT LOG action='process.activate'
```

---

### `POST /process-definitions/:id/archive`

**UC-07** — Archive process definition không còn dùng.

**Quyền yêu cầu:** `process.archive` — Process Owner (scope), Platform Admin

**Request Body**

| Field      | Kiểu            | Bắt buộc | Mô tả                                                                                |
| ---------- | ---------------- | ---------- | -------------------------------------------------------------------------------------- |
| `reason` | string (max 500) | ✅         | Lý do archive                                                                         |
| `force`  | boolean?         |            | Bắt buộc archive dù còn instance running (sẽ chặn nếu false). Default:`false` |

**Response lỗi**

| HTTP | Error code                 | Tình huống                              |
| ---- | -------------------------- | ----------------------------------------- |
| 409  | `INSTANCE_STILL_RUNNING` | Còn instance running và `force=false` |

**Các bước xử lý**

```
ProcessDefinitionService.archive(id, dto, currentUser):
1. LOAD + kiểm tra scope
2. COUNT process_instances WHERE process_definition_id=:id AND status='running'
   Nếu > 0 và dto.force = false → throw 409 INSTANCE_STILL_RUNNING (trả kèm count)
3. UPDATE process_definitions SET status='archived', archived_at=NOW(),
   archived_by=currentUser.id, archived_reason=dto.reason
4. (Không gọi Camunda xoá gì cả — chỉ ẩn khỏi danh sách active phía platform;
   Camunda definition vẫn tồn tại để phục vụ instance lịch sử)
5. GHI AUDIT LOG action='process.archive', reason=dto.reason
```

---

### `PUT /process-definitions/:id/owner`

**UC-08** — Gán/đổi team sở hữu process definition.

**Quyền yêu cầu:** Platform Admin

**Request Body**: `{ "owner_team_id": "uuid" }`

**Các bước xử lý**

```
ProcessDefinitionService.changeOwner(id, dto, currentUser):
1. LOAD process; LOAD team đích, nếu không tồn tại → throw 404 TEAM_NOT_FOUND
2. UPDATE process_definitions SET owner_team_id = dto.owner_team_id
3. GHI AUDIT LOG action='process.owner_change',
   before_state={owner_team_id: old}, after_state={owner_team_id: new}
4. RETURN { id, owner_team_id, owner_team_name }
```

---

### `GET /process-definitions/:id/versions/diff`

**UC-09** — So sánh diff giữa 2 version BPMN.

**Quyền yêu cầu:** `process.read` theo scope

**Query Parameters**: `from_version` (integer, ✅), `to_version` (integer, ✅)

**Response `200 OK`**

```json
{
  "success": true,
  "data": {
    "from_version": "integer", "to_version": "integer",
    "added_activities": [{ "activity_id": "string", "name": "string", "type": "string" }],
    "removed_activities": [{ "activity_id": "string", "name": "string", "type": "string" }],
    "modified_activities": [{ "activity_id": "string", "field": "string", "old_value": "any", "new_value": "any" }],
    "sequence_flow_changes": [{ "change_type": "enum(added,removed)", "from": "string", "to": "string", "condition": "string?" }]
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý**

```
ProcessDefinitionService.diffVersions(id, fromV, toV, currentUser):
1. LOAD bpmn_content của 2 version từ process_definition_versions
   Nếu version nào không tồn tại → throw 404 VERSION_NOT_FOUND
2. Parse cả 2 XML thành cây activity/sequenceFlow (dùng BPMN parser lib)
3. Diff theo activity id: added = inB\inA, removed = inA\inB,
   modified = activity có cùng id nhưng khác name/type/condition
4. Diff sequence flow tương tự theo cặp (sourceRef, targetRef)
5. RETURN kết quả diff (không lưu DB — tính on-the-fly mỗi lần gọi)
```

---

### `POST /process-definitions/:id/migrate`

**UC-10** — Migrate instance đang chạy sang version mới.

**Quyền yêu cầu:** `process.migrate` — Process Owner (scope), Platform Admin

**Request Body**

| Field                | Kiểu     | Bắt buộc | Mô tả                                                                                                           |
| -------------------- | --------- | ---------- | ----------------------------------------------------------------------------------------------------------------- |
| `target_version`   | integer   | ✅         | Version đích                                                                                                    |
| `activity_mapping` | object[]? |            | Mapping thủ công `[{from_activity_id, to_activity_id}]`. Nếu bỏ trống, dùng auto-mapping theo tên trùng |
| `instance_filter`  | object?   |            | `{ instance_ids: uuid[]? }` — null = tất cả instance đang ở version nguồn                                 |

**Response `202 Accepted`**

```json
{
  "success": true,
  "data": { "job_id": "uuid", "status": "queued", "estimated_instance_count": "integer" },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Response lỗi**

| HTTP | Error code                       | Tình huống                                              |
| ---- | -------------------------------- | --------------------------------------------------------- |
| 422  | `MIGRATION_MAPPING_INCOMPLETE` | Có activity đang active không có mapping tương ứng |

**Các bước xử lý**

```
ProcessDefinitionService.migrate(id, dto, currentUser):
1. LOAD process + version nguồn (latest_version hiện tại của các instance running)
   và version đích (dto.target_version); nếu không tồn tại → throw 404

2. SINH/VALIDATE MAPPING
   2.1. Nếu activity_mapping rỗng: tự generate bằng cách so khớp activity id trùng tên
        giữa 2 version (dùng kết quả tương tự UC-09 diff)
   2.2. Lấy danh sách activity hiện đang có token active (distinct trong các instance
        thuộc instance_filter) → nếu activity nào không có trong mapping → throw 422
        MIGRATION_MAPPING_INCOMPLETE kèm danh sách activity thiếu

3. ENQUEUE BACKGROUND JOB
   INSERT background_jobs (job_type='instance_migrate', status='queued',
     payload={ process_definition_id, from_version, to_version, mapping, instance_filter },
     created_by=currentUser.id)

4. WORKER xử lý (bất đồng bộ):
   FOR EACH instance IN scope:
     POST /engine-rest/migration/execute
     Body: { migrationPlan: { sourceProcessDefinitionId, targetProcessDefinitionId,
       instructions: mapping }, processInstanceIds: [instance.camunda_instance_id] }
     - Thành công: UPDATE process_instances SET process_version=target_version
     - Thất bại (activity không mapping được tại runtime): giữ nguyên version cũ,
       ghi vào result.failed_instances[]
   Khi xong: UPDATE background_jobs SET status='completed', result={...}
   GHI 1 AUDIT LOG tổng kết: action='instance.migrate'

5. RETURN 202 kèm job_id để client poll trạng thái (GET /background-jobs/:id — xem mục 10.2)
```

---

### `POST /process-definitions/validate`

**UC-11** — Validate BPMN trước khi deploy (dry-run, không lưu gì).

**Quyền yêu cầu:** `process.deploy` (cùng quyền với deploy thật)

**Request**: Content-Type `multipart/form-data`, field `file` (.bpmn, ✅)

**Response `200 OK`**

```json
{
  "success": true,
  "data": {
    "valid": "boolean",
    "process_key": "string?",
    "errors": [{ "code": "string", "message": "string", "line": "integer?", "element_id": "string?" }],
    "warnings": [{ "code": "string", "message": "string", "element_id": "string?" }]
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý**

```
ProcessDefinitionService.validateOnly(file):
1. Thực hiện đúng bước 1 (VALIDATE INPUT) của ProcessDefinitionService.deploy
   ở Phần 1 — KHÔNG thực hiện bước 2 (ownership check), 3 (deploy Camunda),
   4 (lưu DB), 5 (audit log)
2. Gom toàn bộ lỗi/warning thành mảng thay vì throw ngay ở lỗi đầu tiên
   (khác với deploy thật — ở đây user cần thấy hết lỗi 1 lần để sửa)
3. RETURN { valid: errors.length === 0, process_key, errors, warnings }
```

---

### `PUT /process-definitions/:id/metadata`

**UC-12** — Cập nhật mô tả & tag.

**Quyền yêu cầu:** `process.update` — Process Owner (scope)

**Request Body**: `{ "description": "string?", "tags": "string[]?" }`

**Các bước xử lý**

```
ProcessDefinitionService.updateMetadata(id, dto, currentUser):
1. LOAD + kiểm tra scope
2. UPDATE process_definitions SET description = dto.description (nếu có)
3. Nếu có dto.tags: DELETE process_tags WHERE process_definition_id=:id
   rồi INSERT lại từng tag mới
4. GHI AUDIT LOG action='process.tag_update'
5. RETURN bản ghi đã cập nhật
```

---

## 2. Nhóm 2 — Process Instance (bổ sung)

---

### `POST /process-instances/:id/suspend`

**UC-17** | `POST /process-instances/:id/resume` **UC-18**

Hai endpoint đối xứng, gộp chung mô tả.

**Quyền yêu cầu:** `instance.suspend` — Operator, Process Owner

**Response `200 OK`**: `{ "id": "uuid", "status": "suspended|running", "updated_at": "datetime" }`

**Các bước xử lý (suspend)**

```
ProcessInstanceService.suspend(id, currentUser):
1. LOAD + scope; nếu status != 'running' → throw 422 INSTANCE_NOT_RUNNING
2. PUT /engine-rest/process-instance/:camunda_instance_id/suspended { suspended: true }
3. UPDATE process_instances SET status='suspended'
4. GHI AUDIT LOG action='instance.suspend'
```

**Các bước xử lý (resume)** — tương tự, đảo ngược điều kiện (`status != 'suspended'` → lỗi) và gọi `{ suspended: false }`, action=`instance.resume`.

---

### `PUT /process-instances/:id/variables`

**UC-21** — Sửa biến của instance đang chạy (operational override).

**Quyền yêu cầu:** `instance.variable.override` — Operator **quyền cao** (role riêng `operator_privileged` hoặc cờ permission riêng), Platform Admin
**Xác nhận 2 bước:** client bắt buộc gửi `confirm: true` sau khi đã hiển thị cảnh báo rủi ro cho user; nếu thiếu `confirm`, server trả 422 yêu cầu xác nhận lại.

**Request Body**

| Field             | Kiểu                                                        | Bắt buộc | Mô tả                    |
| ----------------- | ------------------------------------------------------------ | ---------- | -------------------------- |
| `variable_name` | string                                                       | ✅         |                            |
| `new_value`     | any                                                          | ✅         |                            |
| `value_type`    | enum(`String`,`Integer`,`Double`,`Boolean`,`Json`) | ✅         | Kiểu Camunda tương ứng |
| `reason`        | string (max 1000)                                            | ✅         | Bắt buộc                 |
| `confirm`       | boolean                                                      | ✅         | Phải =`true`            |

**Response lỗi**

| HTTP | Error code                 | Tình huống                                         |
| ---- | -------------------------- | ---------------------------------------------------- |
| 422  | `CONFIRMATION_REQUIRED`  | `confirm` không phải `true`                    |
| 400  | `VARIABLE_TYPE_MISMATCH` | Giá trị mới không khớp `value_type` khai báo |

**Các bước xử lý**

```
ProcessInstanceService.updateVariable(id, dto, currentUser):
1. LOAD instance + scope; nếu status NOT IN ('running','suspended') → throw 422
2. Nếu dto.confirm != true → throw 422 CONFIRMATION_REQUIRED
3. VALIDATE kiểu dữ liệu: thử cast dto.new_value theo dto.value_type
   → thất bại: throw 400 VARIABLE_TYPE_MISMATCH
4. LẤY GIÁ TRỊ CŨ: GET /engine-rest/process-instance/:camunda_id/variables/:variable_name
   (nếu biến chưa tồn tại, old_value = null)
5. GỌI CAMUNDA: PUT /engine-rest/process-instance/:camunda_id/variables/:variable_name
   Body: { value: dto.new_value, type: dto.value_type }
6. GHI LỊCH SỬ (transaction):
   INSERT instance_variables_history (process_instance_id, variable_name,
     old_value, new_value, change_reason=dto.reason, changed_by=currentUser.id, changed_at=NOW())
7. GHI AUDIT LOG (đầy đủ, rủi ro cao):
   action='instance.variable_update', before_state={value: old}, after_state={value: new},
   reason=dto.reason, actor_user_id=currentUser.id
8. RETURN { variable_name, old_value, new_value, changed_at }
```

---

### `POST /process-instances/:id/move-token`

**UC-22** — Di chuyển token thủ công. **Use case rủi ro cao nhất hệ thống.**

**Quyền yêu cầu:** `instance.token.move` — role riêng biệt, KHÔNG nằm trong `operator` mặc định, chỉ gán thủ công cho cá nhân được uỷ quyền + Platform Admin. Khuyến nghị bổ sung approval workflow (ngoài phạm vi MVP, ghi nhận như nợ kỹ thuật).
**Xác nhận 2 bước:** bắt buộc `confirm: true`, tương tự UC-21.

**Request Body**

| Field                    | Kiểu             | Bắt buộc | Mô tả                                                                   |
| ------------------------ | ----------------- | ---------- | ------------------------------------------------------------------------- |
| `from_activity_id`     | string            | ✅         |                                                                           |
| `to_activity_id`       | string            | ✅         |                                                                           |
| `cancel_current_token` | boolean?          |            | Huỷ token tại activity nguồn sau khi tạo token mới. Default:`true` |
| `reason`               | string (max 1000) | ✅         |                                                                           |
| `confirm`              | boolean           | ✅         |                                                                           |

**Response lỗi**

| HTTP | Error code                  | Tình huống                                                                    |
| ---- | --------------------------- | ------------------------------------------------------------------------------- |
| 422  | `CONFIRMATION_REQUIRED`   | Thiếu xác nhận                                                               |
| 422  | `INVALID_TARGET_ACTIVITY` | Activity đích nằm trong nhánh song song chưa kích hoạt / không hợp lệ |

**Các bước xử lý**

```
ProcessInstanceService.moveToken(id, dto, currentUser):
1. LOAD instance + scope; status phải IN ('running','suspended','incident')
2. Nếu dto.confirm != true → throw 422 CONFIRMATION_REQUIRED
3. VALIDATE activity đích:
   3.1. GET /engine-rest/process-instance/:camunda_id/activity-instances
        → kiểm tra to_activity_id tồn tại trong định nghĩa BPMN hiện hành
   3.2. Kiểm tra to_activity_id không nằm trong nhánh song song (parallel gateway)
        chưa được kích hoạt từ activity nguồn → nếu vi phạm: throw 422 INVALID_TARGET_ACTIVITY
4. GỌI CAMUNDA MODIFICATION API:
   POST /engine-rest/process-instance/:camunda_id/modification
   Body:
   {
     "skipCustomListeners": false,
     "instructions": [
       { "type": "startBeforeActivity", "activityId": dto.to_activity_id },
       IF dto.cancel_current_token:
         { "type": "cancel", "activityId": dto.from_activity_id }
     ]
   }
   Nhận về camunda_operation_id (Modification Operation ID nếu Camunda trả về)
5. GHI LỊCH SỬ (transaction):
   INSERT instance_token_moves (process_instance_id, from_activity_id, to_activity_id,
     move_reason=dto.reason, moved_by=currentUser.id, moved_at=NOW(), camunda_operation_id)
6. GHI AUDIT LOG action='instance.token_move' (đầy đủ before/after activity, reason)
7. RETURN { instance_id, from_activity_id, to_activity_id, moved_at }
```

---

## 3. Nhóm 3 — Task, Topic & Incident (bổ sung)

---

### `GET /tasks`

**UC-24 + UC-32** — Liệt kê External Task (pending/locked) **và** lịch sử job đã hoàn tất/thất bại — gộp 2 UC vì cùng nguồn dữ liệu `external_tasks`, chỉ khác bộ lọc `status`.

**Quyền yêu cầu:** `task.read` theo scope

**Query Parameters**

| Param                                 | Kiểu                                                                 | Mô tả                                                                                   |
| ------------------------------------- | --------------------------------------------------------------------- | ----------------------------------------------------------------------------------------- |
| `page`, `page_size`               | integer?                                                              | Mặc định 1 / 20                                                                        |
| `status`                            | enum(`pending`,`locked`,`completed`,`failed`)[]?              | Mặc định `pending,locked` (UC-24). Truyền `completed,failed` để dùng cho UC-32 |
| `topic_id` / `topic_name`         | uuid? / string?                                                       |                                                                                           |
| `process_definition_id`             | uuid?                                                                 |                                                                                           |
| `process_instance_id`               | uuid?                                                                 |                                                                                           |
| `locked_by_service_id`              | uuid?                                                                 |                                                                                           |
| `created_after`, `created_before` | datetime?                                                             |                                                                                           |
| `sort_by`                           | enum(`created_at`,`lock_expiry_time`,`processing_duration_ms`)? | Default `created_at`                                                                    |
| `sort_dir`                          | enum(`asc`,`desc`)?                                               | Default `desc`                                                                          |

**Response `200 OK`**

```json
{
  "success": true,
  "data": [
    {
      "id": "uuid", "camunda_task_id": "string", "topic_name": "string",
      "process_instance_id": "uuid", "process_key": "string", "business_key": "string?",
      "activity_id": "string", "activity_name": "string?",
      "status": "enum(pending,locked,completed,failed)",
      "locked_by_service_name": "string?", "lock_expiry_time": "datetime?",
      "retry_count": "integer", "retry_remaining": "integer?",
      "processing_duration_ms": "integer?", "error_message": "string?",
      "created_at": "datetime", "completed_at": "datetime?"
    }
  ],
  "pagination": { "page": "integer", "page_size": "integer", "total_items": "integer", "total_pages": "integer" },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý**

```
TaskService.list(query, currentUser):
1. SCOPE FILTER: theo team sở hữu process (qua JOIN process_instances → process_definitions)
2. BUILD QUERY:
   SELECT et.*, t.name AS topic_name, pi.business_key, pd.camunda_process_key,
          s.display_name AS locked_by_service_name
   FROM external_tasks et
   JOIN process_instances pi ON et.process_instance_id = pi.id
   JOIN process_definitions pd ON pi.process_definition_id = pd.id
   LEFT JOIN topics t ON et.topic_id = t.id
   LEFT JOIN services s ON et.locked_by_service_id = s.id
   WHERE et.status IN (:status) [+ scope + dynamic filters]
   ORDER BY :sort_by :sort_dir LIMIT/OFFSET
3. RETURN paginated response
```

---

### `GET /topics`

Endpoint hỗ trợ (không gắn UC cụ thể, nhưng cần thiết để UI chọn topic ở UC-30/31/35). Topic được tự sinh khi BPMN deploy phát hiện `camunda:topic` mới (xem bước bổ sung ở `ProcessDefinitionService.deploy`, Phần 1, mục 1.4 — cần thêm bước upsert vào bảng `topics` khi gặp topic chưa tồn tại).

**Quyền yêu cầu:** `topic.read` theo scope

**Query Parameters**: `page`, `page_size`, `search`, `owner_team_id`

**Response `200 OK`** (rút gọn): danh sách `{ id, name, description, owner_team_name, lock_timeout_ms, retry_max_count, used_by_process_count }`

---

### `PUT /topics/:id/config`

**UC-30 + UC-31** — Cấu hình retry và timeout cho 1 topic (gộp vì cùng 1 bảng `topic_configs`).

**Quyền yêu cầu:** `topic.config.manage` — Process Owner (scope), Platform Admin

**Request Body**

| Field                         | Kiểu                           | Bắt buộc | Mô tả                         |
| ----------------------------- | ------------------------------- | ---------- | ------------------------------- |
| `lock_timeout_ms`           | integer                         | ✅         | UC-31                           |
| `retry_max_count`           | integer                         | ✅         | UC-30                           |
| `retry_backoff_strategy`    | enum(`fixed`,`exponential`) | ✅         |                                 |
| `retry_initial_interval_ms` | integer                         | ✅         |                                 |
| `retry_backoff_multiplier`  | decimal?                        |            | Bắt buộc nếu `exponential` |
| `retry_max_interval_ms`     | integer?                        |            |                                 |

**Các bước xử lý**

```
TopicService.updateConfig(topicId, dto, currentUser):
1. LOAD topic + kiểm tra scope (owner_team_id)
2. VALIDATE: nếu strategy='exponential' và thiếu retry_backoff_multiplier → throw 400
3. UPSERT topic_configs (topic_id, ...dto, updated_by=currentUser.id, updated_at=NOW())
4. GHI AUDIT LOG action='topic.config_update'
5. RETURN config đã lưu
   Lưu ý: chỉ áp dụng cho task phát sinh SAU thời điểm lưu — task đang pending/locked
   giữ nguyên policy cũ (đã set khi fetchAndLock).
```

---

### `POST /incidents/:id/resolve`

**UC-29** — Đánh dấu incident đã xử lý thủ công ngoài hệ thống.

**Quyền yêu cầu:** `incident.resolve` — Operator, Process Owner

**Request Body**: `{ "resolution_note": "string (✅, max 1000)" }`

**Response lỗi**: `422 INCIDENT_ALREADY_RESOLVED`

**Các bước xử lý**

```
IncidentService.resolve(id, dto, currentUser):
1. LOAD incident + scope; nếu status='resolved' → throw 422
2. UPDATE incidents SET status='resolved', resolved_at=NOW(),
   resolved_by=currentUser.id, resolution_note=dto.resolution_note
3. GHI AUDIT LOG action='incident.resolve', reason=dto.resolution_note
4. RETURN incident đã cập nhật
   Lưu ý: KHÔNG gọi Camunda — Camunda Incident vẫn tồn tại trên engine cho tới khi
   task được retry thành công hoặc instance kết thúc. Trường resolved ở đây chỉ
   phản ánh "đã xử lý ở tầng nghiệp vụ/thủ công", phục vụ tracking phía platform.
```

---

## 4. Nhóm 4 — Service vệ tinh (bổ sung)

---

### `GET /services/:id`

**UC-37** — Chi tiết & thống kê hiệu suất 1 service.

**Quyền yêu cầu:** `service.read` theo scope

**Query Parameters**: `stats_from`, `stats_to` (datetime?, default 7 ngày gần nhất)

**Response `200 OK`** (rút gọn)

```json
{
  "success": true,
  "data": {
    "id": "uuid", "name": "string", "status": "string", "connection_status": "string",
    "communication_mode": "string", "permitted_topics": [{ "topic_id": "uuid", "topic_name": "string" }],
    "stats": {
      "total_tasks_processed": "integer", "success_count": "integer", "failure_count": "integer",
      "success_rate": "decimal", "avg_processing_duration_ms": "decimal",
      "p95_processing_duration_ms": "decimal", "current_open_incident_count": "integer"
    }
  },
  "meta": {}
}
```

**Các bước xử lý**

```
IntegrationService.getById(id, query, currentUser):
1. LOAD service + scope
2. LOAD permitted_topics: SELECT ... FROM service_topic_permissions JOIN topics WHERE revoked_at IS NULL
3. TÍNH STATS từ external_tasks WHERE locked_by_service_id=:id
   AND completed_at BETWEEN :stats_from AND :stats_to:
   - total/success/failure: COUNT theo status
   - avg/p95 duration: AGGREGATE(processing_duration_ms)
4. open_incident_count: COUNT incidents WHERE topic_id IN (permitted_topics) AND status='open'
5. RETURN
```

---

### `PUT /services/:id`

**UC-38 + UC-40** — Cập nhật kênh giao tiếp và giới hạn rate/throughput (gộp vì cùng thao tác trên bảng `services`).

**Quyền yêu cầu:** Platform Admin

**Request Body** (mọi field optional, chỉ field nào gửi mới được cập nhật)

| Field                    | Kiểu                             | Mô tả                              |
| ------------------------ | --------------------------------- | ------------------------------------ |
| `communication_mode`   | enum(`rest_polling`,`kafka`)? | UC-38                                |
| `kafka_command_topic`  | string?                           | Bắt buộc nếu đổi sang `kafka` |
| `kafka_result_topic`   | string?                           |                                      |
| `max_concurrent_tasks` | integer?                          | UC-40                                |
| `max_tasks_per_second` | decimal?                          | UC-40                                |

**Các bước xử lý**

```
IntegrationService.updateConfig(id, dto, currentUser):
1. LOAD service
2. Nếu dto.communication_mode = 'kafka' và thiếu kafka_command_topic/result_topic
   → throw 400 KAFKA_TOPIC_REQUIRED
3. UPDATE services SET <các field có trong dto>
4. GHI AUDIT LOG action='service.config_update' (before/after các field thay đổi)
5. RETURN service đã cập nhật
   Lưu ý: SDK đọc lại cấu hình này ở lần heartbeat/register tiếp theo (không push real-time)
```

---

### `POST /services/:id/health-check`

**UC-39** — Kiểm tra kết nối tới 1 service.

**Quyền yêu cầu:** `service.read` — Operator, Platform Admin

**Response `200 OK`**

```json
{
  "success": true,
  "data": {
    "service_id": "uuid", "checked_at": "datetime",
    "connection_status": "enum(online,offline)",
    "last_heartbeat_seconds_ago": "integer?",
    "probe_result": { "method": "enum(heartbeat_check,rest_ping)", "success": "boolean", "latency_ms": "integer?", "detail": "string?" }
  },
  "meta": {}
}
```

**Các bước xử lý**

```
IntegrationService.healthCheck(id, currentUser):
1. LOAD service
2. NẾU communication_mode = 'rest_polling':
   → Service vệ tinh dùng mô hình pull (long-poll), platform KHÔNG có endpoint
     để chủ động ping ngược lại. Trả về kết quả dựa trên last_heartbeat_at:
     online nếu (NOW() - last_heartbeat_at) < heartbeat_timeout_threshold (cấu hình hệ thống)
3. NẾU communication_mode = 'kafka':
   → Publish 1 message probe vào kafka_command_topic với type='health_check_probe',
     chờ phản hồi trên kafka_result_topic tối đa 5s (qua correlation_id)
   → Timeout: probe_result.success = false
4. RETURN kết quả, KHÔNG ghi audit log (thao tác đọc, tần suất cao)
```

---

## 5. Nhóm 5 — Cấu hình hệ thống & Môi trường (bổ sung)

> **UC-42 (tham số engine) và UC-43 (chính sách bảo mật)** đã được phủ bởi `PUT /system/configs` ở Phần 1 — chỉ cần bổ sung `engine` và `security` vào whitelist key hợp lệ (mục `SystemConfigService.update`, bước 1.1), không cần endpoint mới.

---

### `POST /environments` · `GET /environments`

**UC-44** — Quản lý môi trường.

**Quyền yêu cầu:** Platform Admin

**POST Request Body**: `{ "name": "string(✅)", "display_name": "string(✅)", "description": "string?", "is_production": "boolean? default false" }`

**GET Response**: danh sách `{ id, name, display_name, is_production, service_count, process_count }`

**Các bước xử lý (POST)**

```
EnvironmentService.create(dto, currentUser):
1. VALIDATE name unique (SELECT 1 FROM environments WHERE name=:name)
2. INSERT environments
3. GHI AUDIT LOG action='environment.create'
4. RETURN
   Lưu ý cô lập dữ liệu: mọi entity chính (process_definitions, services, topics,
   process_instances, system_configs...) đều có cột environment_id — tầng API ở
   mọi endpoint khác PHẢI luôn lọc theo header X-Environment tương ứng với
   environment.name, không cho phép truy cập chéo môi trường kể cả Platform Admin
   trừ khi đổi header tường minh.
```

---

### `POST /system/configs/export`

**UC-45** — Backup/export cấu hình hệ thống.

**Quyền yêu cầu:** Platform Admin

**Request Body**: `{ "include_secrets": "boolean? default false" }`

**Response `200 OK`**

```json
{ "success": true, "data": { "export_format": "json", "exported_at": "datetime", "config": { "services": [], "topics": [], "topic_configs": [], "system_configs": [], "roles": [], "alert_rules": [], "notification_channels": [] } }, "meta": {} }
```

**Các bước xử lý**

```
SystemConfigService.export(dto, currentUser):
1. SELECT toàn bộ bản ghi cấu hình (KHÔNG bao gồm dữ liệu vận hành như
   process_instances/incidents) thuộc environment hiện tại, theo từng bảng liệt kê trên
2. Nếu include_secrets = false: mask mọi config_value WHERE is_secret=true
   thành "***MASKED***"; KHÔNG bao giờ export service_credentials.client_secret_hash
   dưới dạng có thể dùng lại để restore credential (restore credential phải làm
   lại qua UC-34, không nằm trong phạm vi backup này)
3. GHI AUDIT LOG action='config.export' (không log nội dung, chỉ log ai export khi nào)
4. RETURN JSON trực tiếp trong response (không lưu file phía server)
```

---

### `POST /system/configs/restore`

**UC-46** — Restore cấu hình từ file backup.

**Quyền yêu cầu:** Platform Admin

**Request Body**: `{ "config": "object (✅, theo đúng cấu trúc của export)", "dry_run": "boolean? default true", "reason": "string(✅)" }`

**Response `200 OK` (dry_run=true)**

```json
{ "success": true, "data": { "preview": true, "changes": { "to_create": "integer", "to_update": "integer", "conflicts": [{ "entity": "string", "id": "string", "issue": "string" }] } }, "meta": {} }
```

**Response `202 Accepted` (dry_run=false)**: `{ "job_id": "uuid", "status": "queued" }`

**Các bước xử lý**

```
SystemConfigService.restore(dto, currentUser):
1. VALIDATE cấu trúc file đúng schema export hiện tại
   → Sai cấu trúc / version không tương thích → throw 422 RESTORE_FORMAT_INCOMPATIBLE
2. SO SÁNH với dữ liệu hiện tại (theo unique key của từng bảng) → tính
   to_create / to_update / conflicts (vd: topic trùng tên nhưng khác owner_team)
3. NẾU dry_run = true → RETURN preview, KHÔNG áp dụng gì
4. NẾU dry_run = false:
   4.1. INSERT background_jobs (job_type='config_restore', payload=dto.config)
   4.2. Worker áp dụng từng bảng trong 1 transaction lớn; nếu lỗi giữa chừng → ROLLBACK toàn bộ
   4.3. GHI AUDIT LOG action='config.restore', reason=dto.reason,
        after_state={ summary của thay đổi }
   4.4. RETURN 202 kèm job_id
```

---

### `GET /system/logs`

**UC-47** — Tra cứu log vận hành của platform.

**Quyền yêu cầu:** Platform Admin, Operator (chỉ xem)

**Query Parameters**: `level` (enum `info,warning,error`?), `module` (enum `engine,api,sdk_gateway`?), `from`, `to` (datetime), `search` (string?), `page`, `page_size`

**Các bước xử lý**

```
SystemLogService.query(params, currentUser):
1. Platform Core KHÔNG lưu log vận hành trong Platform DB (tách biệt khỏi dữ liệu
   nghiệp vụ theo nguyên tắc thiết kế DB, mục 1 - 03-database-spec.md)
2. Endpoint này đóng vai trò PROXY tới hệ thống logging tập trung chung của công ty
   (ví dụ ELK/Loki/CloudWatch — xác định cụ thể ở tài liệu Observability riêng,
   xem mục 6 của 01-workflow-platform-overview.md)
3. Build query tương ứng theo API của log backend, forward params, map response
   về cùng format chuẩn { level, module, message, timestamp, trace_id }
4. RETURN — KHÔNG cache, KHÔNG ghi audit log (thao tác đọc log)
```

---

## 6. Nhóm 6 — User & Phân quyền (bổ sung)

---

### `GET /users` · `GET /users/:id` · `PUT /users/:id` · `DELETE /users/:id`

**UC-48 (phần còn lại: xem/sửa/xoá, ngoài tạo mới đã có ở Phần 1)**

**Quyền yêu cầu:** Platform Admin

| Endpoint              | Mô tả                                                                     |
| --------------------- | --------------------------------------------------------------------------- |
| `GET /users`        | Danh sách, filter `status`, `role_id`, `search` (email/display_name) |
| `GET /users/:id`    | Chi tiết kèm `roles[]`, `team_scopes[]`                               |
| `PUT /users/:id`    | Cập nhật `display_name`, `status` (`active`/`disabled`)           |
| `DELETE /users/:id` | Soft delete (`deleted_at`)                                                |

**Các bước xử lý (`PUT`/`DELETE`)**

```
UserService.update(id, dto, currentUser) / softDelete(id, currentUser):
1. LOAD user
2. NẾU đang disable/xoá chính currentUser → throw 403 (tương tự CANNOT_REVOKE_OWN_ADMIN_ROLE)
3. NẾU xoá: kiểm tra user có đang là owner_team_id duy nhất quản lý của process nào không
   thông qua kiểm tra liệu user có phải thành viên duy nhất còn active trong team đó
   → nếu có rủi ro "mồ côi" team: trả 409 OWNER_TEAM_ORPHAN_RISK, yêu cầu chuyển giao trước
4. UPDATE users SET status=... (PUT) hoặc SET deleted_at=NOW() (DELETE)
5. GHI AUDIT LOG action='user.disable' / 'user.delete'
6. RETURN
```

---

### `PUT /users/:id/team-scopes`

**UC-50** — Cập nhật phạm vi team của user.

**Quyền yêu cầu:** Platform Admin

**Request Body**: `{ "team_ids": "uuid[] (✅, replace toàn bộ)" }`

**Các bước xử lý**: giống hệt pattern diff-and-replace của `PUT /users/:id/roles` (Phần 1) nhưng trên bảng `user_team_scopes`; `action='user.scope_grant'`/`'user.scope_revoke'`.

---

### `GET /audit-logs`

**UC-51** — Tra cứu nhật ký thao tác quản trị.

**Quyền yêu cầu:** Platform Admin

**Query Parameters**: `actor_user_id`, `action`, `resource_type`, `resource_id`, `from`, `to`, `page`, `page_size`

**Response `200 OK`**: danh sách bản ghi `audit_logs` (đầy đủ `before_state`/`after_state`/`reason`), kèm `actor_name` (JOIN `users`/`services`).

**Các bước xử lý**

```
AuditLogService.query(params, currentUser):
1. BUILD QUERY trên bảng audit_logs với index (resource_type,resource_id) /
   (actor_user_id,created_at) / (action,created_at) tuỳ filter được truyền
2. JOIN users / services theo actor_type để lấy tên hiển thị
3. RETURN paginated — bảng append-only nên không cần xử lý đặc biệt nào khác
```

---

### `POST /auth/sso/config` · `POST /auth/sso/test-connection`

**UC-52** — Cấu hình SSO.

**Quyền yêu cầu:** Platform Admin

**Các bước xử lý**

```
1. POST /auth/sso/config: lưu issuer_url, client_id, client_secret (mã hoá),
   thực chất là UPSERT vào system_configs (group='security', key='sso.*', is_secret=true
   cho client_secret) — tái dùng PUT /system/configs nội bộ, endpoint riêng này chỉ
   để gom UI/validate input chuyên biệt cho SSO (vd format issuer_url).
2. POST /auth/sso/test-connection: gọi thử discovery endpoint của issuer_url
   (GET <issuer_url>/.well-known/openid-configuration) → trả success/error,
   KHÔNG lưu gì, dùng để user xác nhận trước khi activate.
3. Bắt buộc giữ tài khoản local cho ít nhất 1 Platform Admin (ràng buộc nghiệp vụ,
   kiểm tra ở bước save: nếu sau khi activate SSO mà không còn user nào auth_type='local'
   với role platform_admin → cảnh báo, yêu cầu xác nhận rủi ro).
```

---

## 7. Nhóm 7 — Giám sát & Báo cáo (mới)

---

### `GET /dashboard/overview`

**UC-53** — Dashboard tổng quan thời gian thực.

**Quyền yêu cầu:** tất cả role đã đăng nhập (kết quả tự lọc theo scope)

**Response `200 OK`** (rút gọn)

```json
{
  "success": true,
  "data": {
    "running_instance_count": "integer", "open_incident_count": "integer",
    "task_throughput_per_minute": "decimal",
    "top_failing_processes": [{ "process_definition_id": "uuid", "process_name": "string", "open_incident_count": "integer" }],
    "service_online_count": "integer", "service_offline_count": "integer"
  },
  "meta": {}
}
```

**Ghi chú:** số liệu tính gần-thời-gian-thực bằng truy vấn trực tiếp DB (không yêu cầu stream/socket ở MVP); cân nhắc cache ngắn hạn (5-10s) ở tầng API để tránh quét bảng `external_tasks`/`process_instances` quá thường xuyên khi nhiều user mở dashboard cùng lúc.

---

### `GET /reports/process-performance`

**UC-54** — Thống kê hiệu suất theo process.

**Query Parameters**: `process_definition_id` (✅), `from`, `to`, `granularity` (enum `day,week,month`? default `day`)

**Response**: chuỗi thời gian `[{ period, avg_duration_ms, median_duration_ms, success_count, failure_count, success_rate }]`, tính từ JOIN `process_instances` (start_time/end_time) + `incidents`.

---

### `GET /reports/service-performance`

**UC-55** — So sánh hiệu suất nhiều service.

**Query Parameters**: `service_ids` (uuid[]?, mặc định tất cả), `from`, `to`

**Response**: danh sách `{ service_id, service_name, throughput, error_rate, avg_response_ms }`, tính từ `external_tasks` GROUP BY `locked_by_service_id`.

---

### `POST /alert-rules` · `GET /alert-rules` · `PUT /alert-rules/:id` · `DELETE /alert-rules/:id`

**UC-56** — CRUD chuẩn trên bảng `alert_rules`.

**Quyền yêu cầu:** Process Owner (scope), Platform Admin

**POST Request Body**: ánh xạ trực tiếp các cột `alert_rules` (Phần 1 đã định nghĩa: `metric_type`, `condition_operator`, `threshold_value`, `evaluation_window_minutes`, `scope_*`, `notification_channel_id`, `cooldown_minutes`).

**Các bước xử lý (tóm tắt)**

```
1. VALIDATE notification_channel_id tồn tại (FK)
2. INSERT/UPDATE/soft-disable alert_rules
3. GHI AUDIT LOG action='alert_rule.create'/'update'/'delete'
4. Engine đánh giá rule: chạy bằng scheduled job (mỗi 1 phút, ngoài phạm vi REST API
   — xem thiết kế worker riêng), so khớp metric hiện tại với threshold, nếu thoả và
   ngoài cooldown thì gửi qua notification_channel rồi INSERT alert_notifications
```

---

### `POST /notification-channels` · `GET /notification-channels` · `POST /notification-channels/:id/test`

**UC-57** — CRUD bảng `notification_channels` + endpoint test gửi thử.

**Quyền yêu cầu:** Platform Admin

**Các bước xử lý (test)**

```
NotificationChannelService.test(id, currentUser):
1. LOAD channel; gửi 1 message mẫu theo channel_type (email/slack/webhook/pagerduty)
2. RETURN { success: boolean, error: string? } — KHÔNG ghi vào alert_notifications
   (bảng đó chỉ dành cho alert thật, test dùng log riêng hoặc không lưu)
```

---

### `POST /reports/export`

**UC-58** — Xuất báo cáo lịch sử ra file.

**Quyền yêu cầu:** Process Owner (scope), Operator

**Request Body**: `{ "scope": "enum(instances,incidents,tasks)", "filters": "object", "format": "enum(csv,xlsx)", "process_definition_id": "uuid?" }`

**Response `202 Accepted`**: `{ "job_id": "uuid", "status": "queued" }` — luôn xử lý bất đồng bộ (dữ liệu lịch sử có thể rất lớn).

**Các bước xử lý**

```
ReportService.export(dto, currentUser):
1. ÁP SCOPE FILTER theo team user
2. INSERT background_jobs (job_type='report_export', payload=dto)
3. Worker: query dữ liệu theo batch (cursor pagination, tránh OOM), ghi ra file
   CSV/XLSX tại object storage tạm (TTL 7 ngày), cập nhật background_jobs.result =
   { download_url, expires_at, row_count }
4. (Tuỳ chọn) gửi email link tải khi xong, dùng notification_channels nếu user đã cấu hình
5. GHI AUDIT LOG action='report.export' khi job hoàn tất
```

---

## 8. Nhóm 9 — Tích hợp hệ thống ngoài (bổ sung)

---

### `POST /webhooks` · `GET /webhooks` · `DELETE /webhooks/:id`

**UC-68** — CRUD bảng `webhook_subscriptions`.

**Quyền yêu cầu:** Platform Admin, Process Owner (scope, chỉ với webhook giới hạn theo `scope_process_ids` thuộc team mình)

**POST Request Body**: ánh xạ trực tiếp cột bảng (`target_url`, `subscribed_events[]`, `scope_process_ids[]?`, `retry_max_attempts?`, `retry_backoff_ms?`) + field riêng `secret` (plaintext, server tự hash lưu vào `secret_hash`, trả về 1 lần duy nhất giống pattern UC-34).

**Các bước xử lý (tóm tắt cơ chế gửi — chạy nền, không phải REST API)**

```
WebhookDispatcher (background, không phải HTTP endpoint):
1. Lắng nghe các domain event nội bộ (instance.completed, instance.terminated,
   incident.opened...) phát sinh từ chính các service layer ở Phần 1 (vd cuối bước
   terminate() nên publish event nội bộ thay vì chỉ update DB)
2. Với mỗi webhook_subscriptions có subscribed_events chứa event đó và
   scope_process_ids khớp (hoặc null = tất cả):
   - POST tới target_url, ký payload bằng HMAC-SHA256(secret_hash gốc... thực ra
     cần lưu secret dạng có thể dùng để ký, KHÁC với service_credentials chỉ lưu hash
     một chiều — cân nhắc dùng mã hoá đối xứng (encrypt at rest) thay vì hash cho
     trường này, ghi chú lại như điểm cần chốt thêm)
   - Ghi kết quả vào webhook_delivery_logs; lỗi → retry theo retry_max_attempts/backoff
3. KHÔNG có endpoint REST tương ứng — đây là tiến trình nền, đã có đủ bảng ở DB spec
```

> **Lưu ý quan trọng:** cột `webhook_subscriptions.secret_hash` trong `03-database-spec.md` đặt tên gợi ý one-way hash (giống `service_credentials`), nhưng để **ký HMAC** payload thì server cần đọc lại được giá trị gốc (one-way hash sẽ không dùng được để ký). Cần đổi tên cột thành `secret_encrypted` và dùng mã hoá 2 chiều (vd AES-GCM với key quản lý ở KMS) thay vì bcrypt. Đây là một điểm cần sửa ở `03-database-spec.md`.

### `UC-67` và `UC-69` — không có endpoint mới

Đã được phục vụ bởi chính `POST /process-instances` và `GET /process-instances/:id` ở Phần 1 (header `X-Api-Key` của hệ thống ngoài dùng chung cơ chế xác thực với service, chỉ khác ở phạm vi quyền — service thường có quyền cả start lẫn xử lý task, hệ thống ngoài (UC-67/69) thường chỉ có quyền start + read-only). Khuyến nghị: phân biệt rõ 2 loại caller này bằng cột `services.caller_kind` (`satellite_service` / `external_system`) thay vì gộp chung — hiện bảng `services` (Phần 1) không phân biệt, dẫn đến bảng phân quyền 9.2 (Phần 1) không thể hiện đúng UC-67/69 là một nhóm quyền hẹp hơn UC-14/65/66.

---

## 9. Bảng tổng hợp UC → API (đầy đủ 69 UC)

| UC           | API                                                                                                     | Tài liệu                   |
| ------------ | ------------------------------------------------------------------------------------------------------- | ---------------------------- |
| UC-01        | `POST /process-definitions/deploy`                                                                    | Phần 1                      |
| UC-02        | `GET /process-definitions`                                                                            | Phần 1                      |
| UC-03        | `GET /process-definitions/:id`                                                                        | Phần 1                      |
| UC-04        | `POST /process-definitions/deploy` (tái sử dụng — cùng process key)                              | Phần 1                      |
| UC-05        | `POST /process-definitions/:id/suspend`                                                               | Phần 2                      |
| UC-06        | `POST /process-definitions/:id/activate`                                                              | Phần 2                      |
| UC-07        | `POST /process-definitions/:id/archive`                                                               | Phần 2                      |
| UC-08        | `PUT /process-definitions/:id/owner`                                                                  | Phần 2                      |
| UC-09        | `GET /process-definitions/:id/versions/diff`                                                          | Phần 2                      |
| UC-10        | `POST /process-definitions/:id/migrate`                                                               | Phần 2                      |
| UC-11        | `POST /process-definitions/validate` (+ bước con của UC-01)                                        | Phần 2                      |
| UC-12        | `PUT /process-definitions/:id/metadata`                                                               | Phần 2                      |
| UC-13, UC-14 | `POST /process-instances`                                                                             | Phần 1                      |
| UC-15        | `GET /process-instances`                                                                              | Phần 1                      |
| UC-16        | `GET /process-instances/:id`                                                                          | Phần 1                      |
| UC-17        | `POST /process-instances/:id/suspend`                                                                 | Phần 2                      |
| UC-18        | `POST /process-instances/:id/resume`                                                                  | Phần 2                      |
| UC-19        | `POST /process-instances/:id/terminate`                                                               | Phần 1                      |
| UC-20        | `GET /process-instances/:id/history`                                                                  | Phần 1                      |
| UC-21        | `PUT /process-instances/:id/variables`                                                                | Phần 2                      |
| UC-22        | `POST /process-instances/:id/move-token`                                                              | Phần 2                      |
| UC-23        | Phục vụ qua `GET /process-instances/:id` (field `current_activity`) — không có endpoint riêng | Phần 1                      |
| UC-24        | `GET /tasks?status=pending,locked`                                                                    | Phần 2                      |
| UC-25        | `GET /incidents`                                                                                      | Phần 1                      |
| UC-26        | `GET /incidents/:id`                                                                                  | Phần 1                      |
| UC-27        | `POST /incidents/:id/retry`                                                                           | Phần 1                      |
| UC-28        | `POST /incidents/bulk-retry`                                                                          | Phần 1                      |
| UC-29        | `POST /incidents/:id/resolve`                                                                         | Phần 2                      |
| UC-30, UC-31 | `PUT /topics/:id/config`                                                                              | Phần 2                      |
| UC-32        | `GET /tasks?status=completed,failed`                                                                  | Phần 2                      |
| UC-33        | `POST /services`                                                                                      | Phần 1                      |
| UC-34        | `POST /services/:id/credentials`                                                                      | Phần 1                      |
| UC-35        | `PUT /services/:id/topic-permissions`                                                                 | Phần 1                      |
| UC-36        | `GET /services`                                                                                       | Phần 1                      |
| UC-37        | `GET /services/:id`                                                                                   | Phần 2                      |
| UC-38        | `PUT /services/:id`                                                                                   | Phần 2                      |
| UC-39        | `POST /services/:id/health-check`                                                                     | Phần 2                      |
| UC-40        | `PUT /services/:id`                                                                                   | Phần 2                      |
| UC-41        | `PUT /system/configs` (group=infrastructure)                                                          | Phần 1                      |
| UC-42        | `PUT /system/configs` (group=engine)                                                                  | Phần 1 (whitelist bổ sung) |
| UC-43        | `PUT /system/configs` (group=security)                                                                | Phần 1 (whitelist bổ sung) |
| UC-44        | `POST /environments`, `GET /environments`                                                           | Phần 2                      |
| UC-45        | `POST /system/configs/export`                                                                         | Phần 2                      |
| UC-46        | `POST /system/configs/restore`                                                                        | Phần 2                      |
| UC-47        | `GET /system/logs`                                                                                    | Phần 2                      |
| UC-48        | `POST /users` (Phần 1) + `GET/PUT/DELETE /users[/:id]` (Phần 2)                                   | Cả 2                        |
| UC-49        | `PUT /users/:id/roles`                                                                                | Phần 1                      |
| UC-50        | `PUT /users/:id/team-scopes`                                                                          | Phần 2                      |
| UC-51        | `GET /audit-logs`                                                                                     | Phần 2                      |
| UC-52        | `POST /auth/sso/config`, `POST /auth/sso/test-connection`                                           | Phần 2                      |
| UC-53        | `GET /dashboard/overview`                                                                             | Phần 2                      |
| UC-54        | `GET /reports/process-performance`                                                                    | Phần 2                      |
| UC-55        | `GET /reports/service-performance`                                                                    | Phần 2                      |
| UC-56        | `POST/GET/PUT/DELETE /alert-rules[/:id]`                                                              | Phần 2                      |
| UC-57        | `POST/GET /notification-channels`, `POST /notification-channels/:id/test`                           | Phần 2                      |
| UC-58        | `POST /reports/export`                                                                                | Phần 2                      |
| UC-59        | `POST /sdk/workers/register`                                                                          | Phần 1                      |
| UC-60        | `GET /sdk/tasks/fetch`                                                                                | Phần 1                      |
| UC-61        | `POST /sdk/tasks/:taskId/complete`                                                                    | Phần 1                      |
| UC-62        | `POST /sdk/tasks/:taskId/fail`                                                                        | Phần 1                      |
| UC-63        | `POST /sdk/tasks/:taskId/bpmn-error`                                                                  | Phần 1                      |
| UC-64        | `POST /sdk/heartbeat`                                                                                 | Phần 1                      |
| UC-65        | `GET /process-instances/:id` (qua API Key)                                                            | Phần 1                      |
| UC-66        | `POST /process-instances` (qua API Key)                                                               | Phần 1                      |
| UC-67        | `POST /process-instances` (qua API Key hệ thống ngoài)                                             | Phần 1                      |
| UC-68        | `POST/GET/DELETE /webhooks[/:id]` + WebhookDispatcher nền                                            | Phần 2                      |
| UC-69        | `GET /process-instances/:id` (qua API Key hệ thống ngoài, read-only)                               | Phần 1                      |

---

## 10. Phụ lục bổ sung

### 10.1 Error codes bổ sung

| Code                             | HTTP | Mô tả                                                       |
| -------------------------------- | ---- | ------------------------------------------------------------- |
| `PROCESS_ALREADY_SUSPENDED`    | 422  | Process không ở trạng thái `active` khi gọi suspend    |
| `INSTANCE_STILL_RUNNING`       | 409  | Còn instance running khi archive process mà `force=false` |
| `MIGRATION_MAPPING_INCOMPLETE` | 422  | Thiếu mapping activity khi migrate                           |
| `INSTANCE_NOT_RUNNING`         | 422  | Instance không ở trạng thái cho phép suspend/resume      |
| `CONFIRMATION_REQUIRED`        | 422  | Thao tác rủi ro cao thiếu `confirm: true`                |
| `VARIABLE_TYPE_MISMATCH`       | 400  | Giá trị biến không khớp kiểu khai báo                  |
| `INVALID_TARGET_ACTIVITY`      | 422  | Activity đích không hợp lệ khi move token                |
| `VERSION_NOT_FOUND`            | 404  | Version BPMN không tồn tại                                 |
| `INCIDENT_NOT_FOUND`           | 404  | (đã có ở Phần 1, dùng lại cho `/resolve`)            |
| `RESTORE_FORMAT_INCOMPATIBLE`  | 422  | File backup không tương thích schema hiện tại           |
| `OWNER_TEAM_ORPHAN_RISK`       | 409  | Xoá/disable user khiến team không còn ai quản lý        |
| `ENVIRONMENT_NAME_EXISTS`      | 409  | Tên môi trường đã tồn tại                             |

### 10.2 Endpoint phụ trợ cho job bất đồng bộ

Mọi API trả `202 Accepted` kèm `job_id` (UC-10, UC-28, UC-46, UC-58) dùng chung 1 endpoint tra cứu trạng thái:

**`GET /background-jobs/:id`**

```json
{
  "success": true,
  "data": { "id": "uuid", "job_type": "string", "status": "enum(queued,running,completed,failed)", "result": "object?", "error_message": "string?", "created_at": "datetime", "completed_at": "datetime?" },
  "meta": {}
}
```

### 10.3 Cập nhật bảng phân quyền (chỉ liệt kê API mới)

| API                                                                                | platform_admin            | process_owner                | operator                          | service (SDK) |
| ---------------------------------------------------------------------------------- | ------------------------- | ---------------------------- | --------------------------------- | ------------- |
| `POST/PUT /process-definitions/:id/{suspend,activate,archive,owner,metadata}`    | ✅                        | ✅ (scope)                   | ❌                                | ❌            |
| `GET .../versions/diff`, `POST .../migrate`, `POST .../validate`             | ✅                        | ✅ (scope)                   | ❌ (chỉ xem diff)                | ❌            |
| `POST /process-instances/:id/{suspend,resume}`                                   | ✅                        | ✅ (scope)                   | ✅                                | ❌            |
| `PUT /process-instances/:id/variables`                                           | ✅                        | ❌                           | ✅ (quyền cao riêng)            | ❌            |
| `POST /process-instances/:id/move-token`                                         | ✅                        | ❌                           | ✅ (quyền cao riêng, hạn chế) | ❌            |
| `GET /tasks`                                                                     | ✅                        | ✅ (scope)                   | ✅ (scope)                        | ❌            |
| `PUT /topics/:id/config`                                                         | ✅                        | ✅ (scope)                   | ❌                                | ❌            |
| `POST /incidents/:id/resolve`                                                    | ✅                        | ✅ (scope)                   | ✅                                | ❌            |
| `GET/PUT /services/:id`, `POST .../health-check`                               | ✅                        | ❌ (chỉ GET nếu scope)     | ✅ (chỉ GET)                     | ❌            |
| `POST /environments`, `/system/configs/{export,restore}`, `GET /system/logs` | ✅ (logs: + operator xem) | ❌                           | ❌ (trừ logs)                    | ❌            |
| `GET/PUT/DELETE /users[/:id]`, `.../team-scopes`                               | ✅                        | ❌                           | ❌                                | ❌            |
| `GET /audit-logs`                                                                | ✅                        | ❌                           | ❌                                | ❌            |
| `GET /dashboard/overview`, `/reports/*`                                        | ✅                        | ✅ (scope)                   | ✅ (scope)                        | ❌            |
| `/alert-rules`, `/notification-channels`                                       | ✅                        | ✅ (scope, alert-rules only) | ❌                                | ❌            |
| `/webhooks`                                                                      | ✅                        | ✅ (scope)                   | ❌                                | ❌            |
