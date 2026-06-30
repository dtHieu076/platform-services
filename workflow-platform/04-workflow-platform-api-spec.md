'

# Workflow Platform — Đặc tả API (MVP)

> **Phiên bản:** 0.1 (Draft)
> **Tài liệu tham chiếu:** `01-workflow-platform-overview.md`, `03-usecase-spec.md`, `04-database-spec.md`
> **Phạm vi:** Các API thuộc nhóm MVP ưu tiên. API cho các nhóm nâng cao (migration, alert, webhook, rate limit...) sẽ bổ sung ở tài liệu phiên bản tiếp theo.

---

## Mục lục

- [1. Quy ước chung](#1-quy-ước-chung)
- [2. Nhóm 1 — Process Definition](#2-nhóm-1--process-definition)
  - [POST /process-definitions/deploy](#post-process-definitionsdeploy) — UC-01
  - [GET /process-definitions](#get-process-definitions) — UC-02
  - [GET /process-definitions/:id](#get-process-definitionsid) — UC-03
- [3. Nhóm 2 — Process Instance](#3-nhóm-2--process-instance)
  - [POST /process-instances](#post-process-instances) — UC-13, UC-14
  - [GET /process-instances](#get-process-instances) — UC-15
  - [GET /process-instances/:id](#get-process-instancesid) — UC-16
  - [POST /process-instances/:id/terminate](#post-process-instancesidterminate) — UC-19
  - [GET /process-instances/:id/history](#get-process-instancesidhistory) — UC-20
- [4. Nhóm 3 — Task &amp; Incident](#4-nhóm-3--task--incident)
  - [GET /incidents](#get-incidents) — UC-25
  - [GET /incidents/:id](#get-incidentsid) — UC-26
  - [POST /incidents/:id/retry](#post-incidentsidretry) — UC-27
  - [POST /incidents/bulk-retry](#post-incidentsbulk-retry) — UC-28
- [5. Nhóm 4 — Service vệ tinh (Integration)](#5-nhóm-4--service-vệ-tinh-integration)
  - [POST /services](#post-services) — UC-33
  - [POST /services/:id/credentials](#post-servicesidcredentials) — UC-34
  - [PUT /services/:id/topic-permissions](#put-servicesidtopic-permissions) — UC-35
  - [GET /services](#get-services) — UC-36
- [6. Nhóm 5 — Cấu hình hệ thống](#6-nhóm-5--cấu-hình-hệ-thống)
  - [PUT /system/configs](#put-systemconfigs) — UC-41
- [7. Nhóm 6 — User &amp; Phân quyền](#7-nhóm-6--user--phân-quyền)
  - [POST /users](#post-users) — UC-48
  - [PUT /users/:id/roles](#put-usersidoles) — UC-49
- [8. Nhóm 8 — Client SDK APIs](#8-nhóm-8--client-sdk-apis)
  - [POST /sdk/workers/register](#post-sdkworkersregister) — UC-59
  - [GET /sdk/tasks/fetch](#get-sdktasksfetch) — UC-60
  - [POST /sdk/tasks/:taskId/complete](#post-sdktaskstaskidcomplete) — UC-61
  - [POST /sdk/tasks/:taskId/fail](#post-sdktaskstaskidfail) — UC-62
  - [POST /sdk/tasks/:taskId/bpmn-error](#post-sdktaskstaskidbpmn-error) — UC-63
  - [POST /sdk/heartbeat](#post-sdkheartbeat) — UC-64

---

## 1. Quy ước chung

### 1.1 Base URL

```
https://workflow-platform.internal/api/v1
```

Mỗi môi trường có subdomain riêng:

- Dev: `https://workflow-dev.internal/api/v1`
- Staging: `https://workflow-staging.internal/api/v1`
- Production: `https://workflow.internal/api/v1`

### 1.2 Xác thực

Tất cả API đều yêu cầu xác thực. Có hai loại:

| Loại                        | Header                                | Dùng cho                                                                  |
| ---------------------------- | ------------------------------------- | -------------------------------------------------------------------------- |
| **Bearer Token** (JWT) | `Authorization: Bearer <jwt_token>` | User qua AdminUI (UC-48→52)                                               |
| **API Key**            | `X-Api-Key: <api_key>`              | Service vệ tinh qua Client SDK (UC-59→66), hệ thống ngoài (UC-67→69) |

### 1.3 Cấu trúc response chuẩn

**Thành công:**

```json
{
  "success": true,
  "data": { ... },
  "meta": {
    "request_id": "uuid",
    "timestamp": "2024-01-15T10:30:00Z"
  }
}
```

**Danh sách có phân trang:**

```json
{
  "success": true,
  "data": [ ... ],
  "pagination": {
    "page": 1,
    "page_size": 20,
    "total_items": 150,
    "total_pages": 8
  },
  "meta": {
    "request_id": "uuid",
    "timestamp": "2024-01-15T10:30:00Z"
  }
}
```

**Lỗi:**

```json
{
  "success": false,
  "error": {
    "code": "PROCESS_NOT_FOUND",
    "message": "Process definition not found",
    "details": [ ... ]
  },
  "meta": {
    "request_id": "uuid",
    "timestamp": "2024-01-15T10:30:00Z"
  }
}
```

### 1.4 HTTP Status codes

| Code | Ý nghĩa                                                             |
| ---- | --------------------------------------------------------------------- |
| 200  | Thành công (GET, PUT)                                               |
| 201  | Tạo mới thành công (POST)                                         |
| 202  | Đã nhận, xử lý bất đồng bộ                                   |
| 400  | Request không hợp lệ (validation lỗi)                             |
| 401  | Chưa xác thực                                                      |
| 403  | Không có quyền                                                     |
| 404  | Không tìm thấy tài nguyên                                        |
| 409  | Conflict (vd: trùng tên)                                            |
| 422  | Dữ liệu hợp lệ về cú pháp nhưng không thể xử lý về logic |
| 500  | Lỗi hệ thống                                                       |

### 1.5 Kiểu dữ liệu dùng trong tài liệu này

| Ký hiệu     | Ý nghĩa                                                         |
| ------------- | ----------------------------------------------------------------- |
| `string`    | Chuỗi UTF-8                                                      |
| `uuid`      | UUID v4 dạng string (`"550e8400-e29b-41d4-a716-446655440000"`) |
| `integer`   | Số nguyên 32-bit                                                |
| `long`      | Số nguyên 64-bit                                                |
| `decimal`   | Số thực (dùng string trong JSON để tránh float precision)   |
| `boolean`   | `true` / `false`                                              |
| `datetime`  | ISO 8601 UTC (`"2024-01-15T10:30:00Z"`)                         |
| `object`    | JSON object                                                       |
| `any`       | JSON bất kỳ (string/number/boolean/object/array)                |
| `T[]`       | Mảng các phần tử kiểu T                                      |
| `T?`        | Trường không bắt buộc (nullable)                             |
| `enum(...)` | Một trong các giá trị liệt kê                               |

### 1.6 Header bắt buộc cho mọi request

| Header                                | Kiểu  | Mô tả                                              |
| ------------------------------------- | ------ | ---------------------------------------------------- |
| `Authorization` hoặc `X-Api-Key` | string | Xác thực (xem 1.2)                                 |
| `X-Environment`                     | string | Môi trường:`dev` / `staging` / `production` |
| `Content-Type`                      | string | `application/json` (với POST/PUT)                 |

---

## 2. Nhóm 1 — Process Definition

---

### `POST /process-definitions/deploy`

**UC-01** — Upload và deploy file BPMN mới lên platform.

**Quyền yêu cầu:** `process.deploy` (Process Owner theo scope, hoặc Platform Admin)

**Request**

Content-Type: `multipart/form-data`

| Field                | Kiểu                            | Bắt buộc | Mô tả                                                                    |
| -------------------- | -------------------------------- | ---------- | -------------------------------------------------------------------------- |
| `file`             | file (`.bpmn`)                 | ✅         | File BPMN cần deploy                                                      |
| `name`             | string (max 255)                 | ✅         | Tên hiển thị của process                                               |
| `description`      | string?                          |            | Mô tả nghiệp vụ                                                        |
| `owner_team_id`    | uuid                             | ✅         | Team chịu trách nhiệm                                                   |
| `tags`             | string[]?                        |            | Danh sách tag phân loại (vd:`["order","payment"]`)                    |
| `migration_policy` | enum(`keep_old`, `migrate`)? |            | Chính sách với instance cũ nếu là version mới. Default:`keep_old` |
| `change_summary`   | string?                          |            | Mô tả thay đổi so với version trước                                 |
| `deploy_source`    | enum(`manual`, `cicd`)       | ✅         | Nguồn deploy                                                              |

**Response `201 Created`**

```json
{
  "success": true,
  "data": {
    "process_definition_id": "uuid",
    "camunda_process_key": "string",
    "name": "string",
    "version_number": "integer",
    "camunda_deployment_id": "string",
    "camunda_definition_id": "string",
    "status": "active",
    "owner_team_id": "uuid",
    "owner_team_name": "string",
    "tags": "string[]",
    "deployed_by": "uuid",
    "deployed_at": "datetime"
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Response lỗi thường gặp**

| HTTP | Error code                     | Tình huống                                |
| ---- | ------------------------------ | ------------------------------------------- |
| 400  | `BPMN_INVALID_SYNTAX`        | File không đúng cú pháp XML/BPMN 2.0   |
| 400  | `BPMN_MISSING_TOPIC`         | Có Service Task không gắn topic name     |
| 400  | `BPMN_VALIDATION_FAILED`     | Vi phạm rule validate riêng của platform |
| 404  | `TEAM_NOT_FOUND`             | `owner_team_id` không tồn tại          |
| 409  | `PROCESS_KEY_OWNER_CONFLICT` | Process key đã thuộc team khác          |
| 503  | `ENGINE_UNAVAILABLE`         | Mất kết nối tới Camunda Engine          |

**Các bước xử lý (Service Layer)**

```
ProcessDefinitionService.deploy(file, dto):

1. VALIDATE INPUT
   1.1. Kiểm tra file có extension .bpmn không → nếu không: throw BPMN_INVALID_SYNTAX
   1.2. Parse XML: nếu parse thất bại → throw BPMN_INVALID_SYNTAX kèm dòng lỗi
   1.3. Validate BPMN schema 2.0 (dùng BPMN.js hoặc Camunda validator lib)
   1.4. Chạy platform-specific rules:
        - Mọi ServiceTask phải có attribute camunda:topic → nếu thiếu: throw BPMN_MISSING_TOPIC
        - Mọi ExclusiveGateway phải có condition trên các sequence flow → warning (không block)
   1.5. Trích xuất processDefinitionKey từ XML (<process id="...">)

2. KIỂM TRA OWNERSHIP
   2.1. Truy vấn process_definitions WHERE camunda_process_key = key AND environment_id = env
        - Nếu tồn tại VÀ owner_team_id ≠ dto.owner_team_id → throw PROCESS_KEY_OWNER_CONFLICT
        - Nếu tồn tại VÀ owner_team_id = dto.owner_team_id → đây là deploy version mới (tiếp tục)
        - Nếu không tồn tại → đây là process mới

3. DEPLOY LÊN CAMUNDA ENGINE
   3.1. Gọi Camunda REST API: POST /engine-rest/deployment/create
        Body: multipart với file BPMN
   3.2. Nếu Camunda trả lỗi kết nối → throw ENGINE_UNAVAILABLE
   3.3. Nhận về: deploymentId, processDefinitionId, processDefinitionKey, version

4. LƯU VÀO PLATFORM DB (transaction)
   4.1. Upsert process_definitions:
        - Nếu là process mới: INSERT với status='active', latest_version=1
        - Nếu là version mới: UPDATE latest_version += 1
   4.2. INSERT process_definition_versions với:
        - version_number = (latest_version)
        - bpmn_content = raw file content
        - bpmn_hash = SHA-256(file content)
        - deploy_source = dto.deploy_source
        - deployed_by = current_user.id
   4.3. Nếu có tags: upsert process_tags (bỏ tag cũ, thêm tag mới)
   4.4. Nếu migration_policy = 'migrate': enqueue background job MigrateInstancesJob(process_definition_id)

5. GHI AUDIT LOG
   audit_logs.INSERT:
     action = 'process.deploy'
     resource_type = 'process_definition'
     resource_id = process_definition_id
     after_state = { version, camunda_deployment_id }
     actor_user_id = current_user.id

6. RETURN response DTO
```

---

### `GET /process-definitions`

**UC-02** — Liệt kê danh sách process definition.

**Quyền yêu cầu:** `process.read` (lọc tự động theo scope của user)

**Request — Query Parameters**

| Param         | Kiểu                                                            | Bắt buộc | Mô tả                                         |
| ------------- | ---------------------------------------------------------------- | ---------- | ----------------------------------------------- |
| `page`      | integer?                                                         |            | Default: 1                                      |
| `page_size` | integer?                                                         |            | Default: 20, max: 100                           |
| `status`    | enum(`active`,`suspended`,`archived`)?                     |            | Lọc theo trạng thái                          |
| `team_id`   | uuid?                                                            |            | Lọc theo team sở hữu                         |
| `search`    | string?                                                          |            | Tìm theo name hoặc camunda_process_key (LIKE) |
| `tags`      | string[]?                                                        |            | Lọc theo tag (OR logic giữa các tag)         |
| `sort_by`   | enum(`name`,`created_at`,`updated_at`,`latest_version`)? |            | Default:`created_at`                          |
| `sort_dir`  | enum(`asc`,`desc`)?                                          |            | Default:`desc`                                |

**Response `200 OK`**

```json
{
  "success": true,
  "data": [
    {
      "id": "uuid",
      "camunda_process_key": "string",
      "name": "string",
      "description": "string?",
      "status": "enum(active,suspended,archived)",
      "latest_version": "integer",
      "owner_team_id": "uuid",
      "owner_team_name": "string",
      "tags": "string[]",
      "running_instance_count": "integer",
      "open_incident_count": "integer",
      "created_at": "datetime",
      "updated_at": "datetime"
    }
  ],
  "pagination": {
    "page": "integer",
    "page_size": "integer",
    "total_items": "integer",
    "total_pages": "integer"
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
ProcessDefinitionService.list(query, currentUser):

1. XÁC ĐỊNH SCOPE
   1.1. Nếu currentUser.role = 'platform_admin' → không filter team
   1.2. Ngược lại → lấy danh sách team_ids mà user thuộc về (user_team_scopes)
        → filter process_definitions WHERE owner_team_id IN (team_ids)

2. BUILD QUERY
   2.1. Base: SELECT pd.*, t.name AS owner_team_name
              FROM process_definitions pd
              JOIN teams t ON pd.owner_team_id = t.id
              WHERE pd.environment_id = :env AND pd.deleted_at IS NULL
   2.2. Áp dụng scope filter (bước 1)
   2.3. Áp dụng filter params: status, team_id, tags (JOIN process_tags nếu có)
   2.4. Áp dụng search: WHERE pd.name ILIKE '%:search%' OR pd.camunda_process_key ILIKE '%:search%'
   2.5. ORDER BY + LIMIT/OFFSET

3. ENRICH DATA (batch query, tránh N+1)
   3.1. Lấy running_instance_count:
        SELECT process_definition_id, COUNT(*) FROM process_instances
        WHERE status='running' AND process_definition_id IN (:ids)
        GROUP BY process_definition_id
   3.2. Lấy open_incident_count:
        SELECT pd_id, COUNT(*) FROM incidents i
        JOIN process_instances pi ON i.process_instance_id = pi.id
        WHERE i.status='open' AND pi.process_definition_id IN (:ids)
        GROUP BY pd_id

4. MAP và RETURN response
```

---

### `GET /process-definitions/:id`

**UC-03** — Xem chi tiết 1 process definition.

**Quyền yêu cầu:** `process.read` theo scope

**Request — Path Parameters**

| Param  | Kiểu | Mô tả                    |
| ------ | ----- | -------------------------- |
| `id` | uuid  | ID của process definition |

**Request — Query Parameters**

| Param                | Kiểu    | Mô tả                                                         |
| -------------------- | -------- | --------------------------------------------------------------- |
| `include_bpmn`     | boolean? | Kèm nội dung BPMN XML của version mới nhất. Default: false |
| `include_versions` | boolean? | Kèm danh sách version history. Default: false                 |

**Response `200 OK`**

```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "camunda_process_key": "string",
    "name": "string",
    "description": "string?",
    "status": "enum(active,suspended,archived)",
    "latest_version": "integer",
    "owner_team_id": "uuid",
    "owner_team_name": "string",
    "tags": "string[]",
    "instance_stats": {
      "running": "integer",
      "suspended": "integer",
      "completed": "integer",
      "terminated": "integer",
      "incident": "integer"
    },
    "versions": [
      {
        "version_number": "integer",
        "camunda_deployment_id": "string",
        "camunda_definition_id": "string",
        "deploy_source": "enum(manual,cicd)",
        "deployed_by": "uuid",
        "deployed_by_name": "string",
        "deployed_at": "datetime",
        "change_summary": "string?",
        "bpmn_content": "string?"
      }
    ],
    "created_at": "datetime",
    "updated_at": "datetime",
    "archived_at": "datetime?",
    "archived_reason": "string?"
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
ProcessDefinitionService.getById(id, query, currentUser):

1. LOAD RECORD
   1.1. SELECT * FROM process_definitions WHERE id = :id AND environment_id = :env
   1.2. Nếu không tồn tại → throw 404 PROCESS_NOT_FOUND
   1.3. Kiểm tra scope: nếu user không phải admin và owner_team_id ∉ user.team_ids → throw 403

2. LOAD STATS (parallel queries)
   2.1. GROUP BY status: SELECT status, COUNT(*) FROM process_instances
        WHERE process_definition_id = :id GROUP BY status

3. LOAD VERSIONS (nếu include_versions = true)
   3.1. SELECT pdv.*, u.display_name AS deployed_by_name
        FROM process_definition_versions pdv
        LEFT JOIN users u ON pdv.deployed_by = u.id
        WHERE pdv.process_definition_id = :id
        ORDER BY version_number DESC
   3.2. Nếu include_bpmn = false → nullify bpmn_content trên tất cả version trừ latest

4. MAP và RETURN
```

---

## 3. Nhóm 2 — Process Instance

---

### `POST /process-instances`

**UC-13, UC-14** — Khởi tạo process instance mới (thủ công hoặc từ service).

**Quyền yêu cầu:**

- Bearer Token (user): role `operator` hoặc `process_owner` theo scope
- API Key (service): service phải được cấp quyền start process này

**Request Body**

| Field                | Kiểu   | Bắt buộc | Mô tả                                                      |
| -------------------- | ------- | ---------- | ------------------------------------------------------------ |
| `process_key`      | string  | ✅         | `camunda_process_key` của process cần chạy              |
| `variables`        | object? |            | Biến khởi tạo dạng key-value. Value có thể là `any` |
| `business_key`     | string? |            | Khoá nghiệp vụ tuỳ chọn (dùng để tra cứu sau)       |
| `caller_reference` | string? |            | ID tham chiếu phía caller (vd: order_id)                   |

```json
{
  "process_key": "order-fulfillment",
  "business_key": "ORDER-2024-00123",
  "variables": {
    "orderId": "ORDER-2024-00123",
    "customerId": "CUST-456",
    "totalAmount": 250000,
    "currency": "VND"
  },
  "caller_reference": "ORDER-2024-00123"
}
```

**Response `201 Created`**

```json
{
  "success": true,
  "data": {
    "instance_id": "uuid",
    "camunda_instance_id": "string",
    "process_key": "string",
    "process_definition_id": "uuid",
    "process_version": "integer",
    "business_key": "string?",
    "status": "running",
    "started_by_type": "enum(user,service,external_system)",
    "start_time": "datetime"
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Response lỗi thường gặp**

| HTTP | Error code                 | Tình huống                                              |
| ---- | -------------------------- | --------------------------------------------------------- |
| 404  | `PROCESS_NOT_FOUND`      | `process_key` không tồn tại hoặc không thuộc env  |
| 422  | `PROCESS_SUSPENDED`      | Process đang bị suspend, không thể tạo instance mới |
| 403  | `SERVICE_NOT_AUTHORIZED` | Service không được phép start process này           |

**Các bước xử lý (Service Layer)**

```
ProcessInstanceService.start(dto, caller):

1. RESOLVE PROCESS DEFINITION
   1.1. SELECT * FROM process_definitions
        WHERE camunda_process_key = :process_key
          AND environment_id = :env
          AND deleted_at IS NULL
   1.2. Nếu không tìm thấy → throw 404 PROCESS_NOT_FOUND
   1.3. Nếu status = 'suspended' → throw 422 PROCESS_SUSPENDED
   1.4. Nếu status = 'archived' → throw 422 PROCESS_SUSPENDED (dùng chung mã lỗi hoặc thêm PROCESS_ARCHIVED)

2. KIỂM TRA QUYỀN THEO LOẠI CALLER
   2.1. Nếu caller.type = 'user':
        - Kiểm tra user có role operator/process_owner trong scope team của process → nếu không: throw 403
   2.2. Nếu caller.type = 'service':
        - Kiểm tra services WHERE id = caller.service_id AND status = 'active'
        - Hiện tại không có bảng riêng cho "service được phép start process nào"
          → dùng logic: service phải có ít nhất 1 topic permission thuộc process này
          → hoặc Platform Admin cấu hình riêng (tuỳ thiết kế quyền chi tiết)

3. GỌI CAMUNDA ENGINE
   3.1. POST /engine-rest/process-definition/key/:process_key/start
        Body:
          {
            "variables": { "<key>": { "value": <val>, "type": "<camunda_type>" } },
            "businessKey": dto.business_key
          }
   3.2. Map JS types → Camunda variable types:
        string → String, number (integer) → Integer, number (float) → Double,
        boolean → Boolean, object/array → Json
   3.3. Nhận về: id (camunda_instance_id), definitionId, businessKey

4. LƯU SHADOW RECORD
   4.1. INSERT process_instances:
        - camunda_instance_id = response.id
        - process_definition_id, process_version = latest_version
        - status = 'running'
        - started_by_type = caller.type
        - started_by_user_id / started_by_service_id (tuỳ caller)
        - initial_variables = dto.variables (JSONB snapshot)
        - business_key = dto.business_key
        - start_time = NOW()

5. GHI AUDIT LOG
   audit_logs.INSERT:
     action = 'instance.start'
     resource_type = 'process_instance'
     resource_id = process_instance.id
     after_state = { process_key, business_key, started_by_type }

6. RETURN response DTO
```

---

### `GET /process-instances`

**UC-15** — Liệt kê process instance theo điều kiện lọc.

**Quyền yêu cầu:** `instance.read` theo scope

**Request — Query Parameters**

| Param                     | Kiểu                                                                        | Mô tả                                            |
| ------------------------- | ---------------------------------------------------------------------------- | -------------------------------------------------- |
| `page`                  | integer?                                                                     | Default: 1                                         |
| `page_size`             | integer?                                                                     | Default: 20, max: 100                              |
| `status`                | enum(`running`,`suspended`,`completed`,`terminated`,`incident`)[]? | Lọc theo trạng thái (multi-value)               |
| `process_definition_id` | uuid?                                                                        | Lọc theo process cụ thể                         |
| `process_key`           | string?                                                                      | Lọc theo process key                              |
| `business_key`          | string?                                                                      | Tìm theo business key (exact match)               |
| `started_by_service_id` | uuid?                                                                        | Lọc theo service khởi tạo                       |
| `started_after`         | datetime?                                                                    | Lọc instance bắt đầu sau thời điểm này     |
| `started_before`        | datetime?                                                                    | Lọc instance bắt đầu trước thời điểm này |
| `has_incident`          | boolean?                                                                     | Chỉ lấy instance đang có incident open         |
| `sort_by`               | enum(`start_time`,`end_time`,`status`)?                                | Default:`start_time`                             |
| `sort_dir`              | enum(`asc`,`desc`)?                                                      | Default:`desc`                                   |

**Response `200 OK`**

```json
{
  "success": true,
  "data": [
    {
      "id": "uuid",
      "camunda_instance_id": "string",
      "process_definition_id": "uuid",
      "process_key": "string",
      "process_name": "string",
      "process_version": "integer",
      "business_key": "string?",
      "status": "enum(running,suspended,completed,terminated,incident)",
      "started_by_type": "enum(user,service,external_system)",
      "started_by_name": "string?",
      "open_incident_count": "integer",
      "start_time": "datetime",
      "end_time": "datetime?"
    }
  ],
  "pagination": { "page": "integer", "page_size": "integer", "total_items": "integer", "total_pages": "integer" },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
ProcessInstanceService.list(query, currentUser):

1. SCOPE FILTER
   1.1. Giống UC-02: nếu không phải admin → chỉ thấy instance thuộc process của team mình

2. BUILD QUERY với JOIN:
   SELECT pi.*, pd.camunda_process_key, pd.name AS process_name,
          COALESCE(u.display_name, s.name) AS started_by_name
   FROM process_instances pi
   JOIN process_definitions pd ON pi.process_definition_id = pd.id
   LEFT JOIN users u ON pi.started_by_user_id = u.id
   LEFT JOIN services s ON pi.started_by_service_id = s.id
   WHERE pi.environment_id = :env
   [+ dynamic WHERE clauses từ query params]

3. XỬ LÝ has_incident = true:
   LEFT JOIN (
     SELECT process_instance_id, COUNT(*) AS cnt
     FROM incidents WHERE status='open' GROUP BY process_instance_id
   ) inc ON pi.id = inc.process_instance_id
   WHERE inc.cnt > 0 (nếu has_incident = true)

4. Thêm open_incident_count vào mỗi item (batch subquery)

5. RETURN paginated response
```

---

### `GET /process-instances/:id`

**UC-16** — Xem chi tiết 1 process instance.

**Quyền yêu cầu:** `instance.read` theo scope

**Request — Path Parameters**

| Param  | Kiểu | Mô tả          |
| ------ | ----- | ---------------- |
| `id` | uuid  | ID của instance |

**Request — Query Parameters**

| Param                    | Kiểu    | Mô tả                                          |
| ------------------------ | -------- | ------------------------------------------------ |
| `include_variables`    | boolean? | Kèm biến hiện tại từ Camunda. Default: true |
| `include_active_tasks` | boolean? | Kèm danh sách task đang chờ. Default: true   |

**Response `200 OK`**

```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "camunda_instance_id": "string",
    "process_definition_id": "uuid",
    "process_key": "string",
    "process_name": "string",
    "process_version": "integer",
    "business_key": "string?",
    "status": "enum(running,suspended,completed,terminated,incident)",
    "started_by_type": "enum(user,service,external_system)",
    "started_by_name": "string?",
    "start_time": "datetime",
    "end_time": "datetime?",
    "terminate_reason": "string?",
    "current_activity": {
      "activity_id": "string",
      "activity_name": "string",
      "activity_type": "string"
    },
    "variables": {
      "<key>": {
        "value": "any",
        "type": "string"
      }
    },
    "active_tasks": [
      {
        "task_id": "uuid",
        "camunda_task_id": "string",
        "topic": "string",
        "activity_id": "string",
        "activity_name": "string",
        "status": "enum(pending,locked)",
        "locked_by_service": "string?",
        "lock_expiry_time": "datetime?",
        "retry_remaining": "integer?",
        "created_at": "datetime"
      }
    ],
    "open_incidents": [
      {
        "incident_id": "uuid",
        "incident_type": "string",
        "incident_message": "string",
        "created_at": "datetime"
      }
    ]
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
ProcessInstanceService.getById(id, query, currentUser):

1. LOAD từ platform DB + kiểm tra scope (tương tự UC-03)

2. LẤY TRẠNG THÁI THỰC TẾ TỪ CAMUNDA (nếu status = 'running' hoặc 'suspended')
   2.1. GET /engine-rest/process-instance/:camunda_instance_id
   2.2. GET /engine-rest/activity-instance/:camunda_instance_id
        → lấy current_activity (activity đang active)

3. LẤY VARIABLES (nếu include_variables = true)
   3.1. GET /engine-rest/process-instance/:camunda_instance_id/variables
   3.2. Map Camunda variable type → JSON value

4. LẤY ACTIVE TASKS (nếu include_active_tasks = true)
   4.1. SELECT * FROM external_tasks
        WHERE process_instance_id = :id AND status IN ('pending','locked')
   4.2. JOIN services để lấy tên service đang lock

5. LẤY OPEN INCIDENTS
   5.1. SELECT * FROM incidents
        WHERE process_instance_id = :id AND status = 'open'

6. MERGE DATA và RETURN
   Ưu tiên dữ liệu từ Camunda cho current_activity và variables,
   dữ liệu từ platform DB cho tasks và incidents.
```

---

### `POST /process-instances/:id/terminate`

**UC-19** — Huỷ vĩnh viễn 1 process instance.

**Quyền yêu cầu:** `instance.terminate` — Operator (quyền cao), Process Owner, Platform Admin

**Request — Path Parameters**

| Param  | Kiểu | Mô tả          |
| ------ | ----- | ---------------- |
| `id` | uuid  | ID của instance |

**Request Body**

| Field                     | Kiểu             | Bắt buộc | Mô tả                                                         |
| ------------------------- | ----------------- | ---------- | --------------------------------------------------------------- |
| `reason`                | string (max 1000) | ✅         | Lý do huỷ (bắt buộc, lưu vào audit log)                   |
| `notify_active_workers` | boolean?          |            | Gửi thông báo tới service đang xử lý task. Default: true |

```json
{
  "reason": "Đơn hàng bị huỷ theo yêu cầu khách hàng (ticket #IT-1234)",
  "notify_active_workers": true
}
```

**Response `200 OK`**

```json
{
  "success": true,
  "data": {
    "instance_id": "uuid",
    "status": "terminated",
    "terminated_at": "datetime",
    "terminated_by": "uuid",
    "reason": "string"
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Response lỗi thường gặp**

| HTTP | Error code                 | Tình huống                             |
| ---- | -------------------------- | ---------------------------------------- |
| 404  | `INSTANCE_NOT_FOUND`     | Instance không tồn tại                |
| 422  | `INSTANCE_ALREADY_ENDED` | Instance đã completed hoặc terminated |

**Các bước xử lý (Service Layer)**

```
ProcessInstanceService.terminate(id, dto, currentUser):

1. LOAD và VALIDATE
   1.1. Load instance từ DB, kiểm tra scope
   1.2. Nếu status IN ('completed','terminated') → throw 422 INSTANCE_ALREADY_ENDED

2. GỌI CAMUNDA TERMINATE
   2.1. DELETE /engine-rest/process-instance/:camunda_instance_id
        Body: { "skipCustomListeners": false, "skipIoMappings": true }

3. THÔNG BÁO CHO ACTIVE WORKERS (nếu notify_active_workers = true)
   3.1. SELECT * FROM external_tasks
        WHERE process_instance_id = :id AND status = 'locked'
   3.2. Với mỗi locked task:
        - Xác định service đang giữ lock (locked_by_service_id)
        - Gửi message qua kênh giao tiếp đã cấu hình (REST callback hoặc Kafka event)
        - Event type: 'instance.terminated' kèm { instance_id, task_id }
        - Mục đích: service bỏ qua kết quả đang xử lý, tránh gọi complete() cho task đã chết

4. CẬP NHẬT PLATFORM DB (transaction)
   4.1. UPDATE process_instances SET
        status = 'terminated',
        end_time = NOW(),
        terminate_reason = dto.reason,
        terminated_by = currentUser.id
   4.2. UPDATE external_tasks SET status = 'failed'
        WHERE process_instance_id = :id AND status IN ('pending','locked')
   4.3. UPDATE incidents SET status = 'resolved', resolution_note = 'Instance terminated'
        WHERE process_instance_id = :id AND status = 'open'

5. GHI AUDIT LOG
   audit_logs.INSERT:
     action = 'instance.terminate'
     resource_type = 'process_instance'
     resource_id = id
     before_state = { status: 'running' }
     after_state = { status: 'terminated' }
     reason = dto.reason
     actor_user_id = currentUser.id

6. RETURN response DTO
```

---

### `GET /process-instances/:id/history`

**UC-20** — Xem toàn bộ lịch sử thực thi (audit trail) của 1 instance.

**Quyền yêu cầu:** `instance.read` theo scope

**Request — Path Parameters**

| Param  | Kiểu | Mô tả          |
| ------ | ----- | ---------------- |
| `id` | uuid  | ID của instance |

**Response `200 OK`**

```json
{
  "success": true,
  "data": {
    "instance_id": "uuid",
    "process_key": "string",
    "business_key": "string?",
    "start_time": "datetime",
    "end_time": "datetime?",
    "status": "string",
    "activity_history": [
      {
        "activity_id": "string",
        "activity_name": "string",
        "activity_type": "string",
        "start_time": "datetime",
        "end_time": "datetime?",
        "duration_ms": "long?",
        "assignee_service": "string?",
        "completion_type": "enum(completed,bpmn_error,cancelled)?"
      }
    ],
    "variable_history": [
      {
        "variable_name": "string",
        "old_value": "any?",
        "new_value": "any",
        "change_reason": "string",
        "changed_by": "string",
        "changed_at": "datetime"
      }
    ],
    "incident_history": [
      {
        "incident_id": "uuid",
        "incident_type": "string",
        "incident_message": "string",
        "status": "enum(open,resolved)",
        "retry_attempts": "integer",
        "resolved_at": "datetime?",
        "resolution_note": "string?"
      }
    ],
    "admin_actions": [
      {
        "action": "string",
        "description": "string",
        "performed_by": "string",
        "performed_at": "datetime",
        "reason": "string?"
      }
    ]
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
ProcessInstanceService.getHistory(id, currentUser):

1. LOAD và VALIDATE instance (kể cả instance đã kết thúc) + kiểm tra scope

2. LẤY ACTIVITY HISTORY TỪ CAMUNDA
   2.1. GET /engine-rest/history/activity-instance
        ?processInstanceId=:camunda_id&sortBy=startTime&sortOrder=asc
   2.2. Map response: lấy activityId, activityName, activityType,
        startTime, endTime, durationInMillis
   2.3. Enrich assignee_service: với mỗi activity là ServiceTask,
        JOIN external_tasks theo camunda_task_id để lấy tên service

3. LẤY VARIABLE HISTORY (thay đổi thủ công)
   3.1. SELECT ivh.*, u.display_name AS changed_by_name
        FROM instance_variables_history ivh
        JOIN users u ON ivh.changed_by = u.id
        WHERE ivh.process_instance_id = :id
        ORDER BY changed_at ASC

4. LẤY INCIDENT HISTORY
   SELECT i.*, u.display_name AS resolved_by_name
   FROM incidents i
   LEFT JOIN users u ON i.resolved_by = u.id
   WHERE i.process_instance_id = :id
   ORDER BY i.created_at ASC

5. LẤY ADMIN ACTIONS TỪ AUDIT LOG
   SELECT action, resource_type, before_state, after_state, reason,
          u.display_name AS performed_by, created_at
   FROM audit_logs al
   JOIN users u ON al.actor_user_id = u.id
   WHERE resource_type = 'process_instance' AND resource_id = :id
   ORDER BY created_at ASC

6. MERGE và RETURN — không gọi thêm Camunda nếu instance đã terminated/completed
   (dùng dữ liệu history của Camunda thay vì live data)
```

---

## 4. Nhóm 3 — Task & Incident

---

### `GET /incidents`

**UC-25** — Liệt kê incidents.

**Quyền yêu cầu:** `incident.read` theo scope

**Request — Query Parameters**

| Param                     | Kiểu                                    | Mô tả                |
| ------------------------- | ---------------------------------------- | ---------------------- |
| `page`                  | integer?                                 | Default: 1             |
| `page_size`             | integer?                                 | Default: 20, max: 100  |
| `status`                | enum(`open`,`resolved`)?             | Default:`open`       |
| `process_definition_id` | uuid?                                    |                        |
| `topic_id`              | uuid?                                    |                        |
| `incident_type`         | string?                                  |                        |
| `created_after`         | datetime?                                |                        |
| `created_before`        | datetime?                                |                        |
| `sort_by`               | enum(`created_at`,`retry_attempts`)? | Default:`created_at` |
| `sort_dir`              | enum(`asc`,`desc`)?                  | Default:`desc`       |

**Response `200 OK`**

```json
{
  "success": true,
  "data": [
    {
      "id": "uuid",
      "camunda_incident_id": "string",
      "process_instance_id": "uuid",
      "process_key": "string",
      "process_name": "string",
      "topic_name": "string?",
      "activity_name": "string?",
      "incident_type": "string",
      "incident_message": "string",
      "status": "enum(open,resolved)",
      "retry_attempts": "integer",
      "last_retry_at": "datetime?",
      "resolved_at": "datetime?",
      "resolved_by_name": "string?",
      "resolution_note": "string?",
      "created_at": "datetime"
    }
  ],
  "pagination": { "page": "integer", "page_size": "integer", "total_items": "integer", "total_pages": "integer" },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
IncidentService.list(query, currentUser):

1. SCOPE FILTER: chỉ thấy incident của process thuộc team mình

2. BUILD QUERY với JOIN:
   SELECT i.*, pd.camunda_process_key, pd.name AS process_name,
          t.name AS topic_name, et.activity_name,
          u.display_name AS resolved_by_name
   FROM incidents i
   JOIN process_instances pi ON i.process_instance_id = pi.id
   JOIN process_definitions pd ON pi.process_definition_id = pd.id
   LEFT JOIN topics t ON i.topic_id = t.id
   LEFT JOIN external_tasks et ON i.external_task_id = et.id
   LEFT JOIN users u ON i.resolved_by = u.id
   WHERE i.environment_id = :env (hoặc filter qua pd.environment_id)
   [+ scope + dynamic filters]
   ORDER BY :sort_by :sort_dir
   LIMIT :page_size OFFSET :offset

3. RETURN paginated response
```

---

### `GET /incidents/:id`

**UC-26** — Xem chi tiết 1 incident.

**Quyền yêu cầu:** `incident.read` theo scope

**Request — Path Parameters**

| Param  | Kiểu | Mô tả          |
| ------ | ----- | ---------------- |
| `id` | uuid  | ID của incident |

**Response `200 OK`**

```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "camunda_incident_id": "string",
    "process_instance_id": "uuid",
    "process_key": "string",
    "topic_name": "string?",
    "activity_id": "string",
    "activity_name": "string?",
    "incident_type": "string",
    "incident_message": "string",
    "status": "enum(open,resolved)",
    "retry_attempts": "integer",
    "last_retry_at": "datetime?",
    "resolved_at": "datetime?",
    "resolved_by_name": "string?",
    "resolution_note": "string?",
    "comments": [
      {
        "id": "uuid",
        "comment": "string",
        "commented_by": "string",
        "created_at": "datetime"
      }
    ],
    "related_task": {
      "task_id": "uuid",
      "status": "string",
      "retry_remaining": "integer?",
      "error_message": "string?",
      "error_details": "string?"
    },
    "created_at": "datetime"
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
IncidentService.getById(id, currentUser):

1. LOAD incident với JOIN (tương tự list, không phân trang)
2. Kiểm tra scope: incident thuộc process của team user
3. LOAD comments: SELECT * FROM incident_comments WHERE incident_id = :id ORDER BY created_at
4. LOAD related_task: SELECT * FROM external_tasks WHERE id = incidents.external_task_id
5. RETURN
```

---

### `POST /incidents/:id/retry`

**UC-27** — Retry thủ công 1 incident.

**Quyền yêu cầu:** `incident.retry` — Operator, Process Owner

**Request — Path Parameters**

| Param  | Kiểu | Mô tả          |
| ------ | ----- | ---------------- |
| `id` | uuid  | ID của incident |

**Request Body** _(không bắt buộc)_

| Field    | Kiểu   | Mô tả                          |
| -------- | ------- | -------------------------------- |
| `note` | string? | Ghi chú lý do retry thủ công |

**Response `200 OK`**

```json
{
  "success": true,
  "data": {
    "incident_id": "uuid",
    "retry_triggered": true,
    "retry_attempt_number": "integer",
    "note": "string?",
    "triggered_by": "uuid",
    "triggered_at": "datetime"
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Response lỗi thường gặp**

| HTTP | Error code                    | Tình huống           |
| ---- | ----------------------------- | ---------------------- |
| 404  | `INCIDENT_NOT_FOUND`        |                        |
| 422  | `INCIDENT_ALREADY_RESOLVED` | Incident đã resolved |

**Các bước xử lý (Service Layer)**

```
IncidentService.retry(id, dto, currentUser):

1. LOAD incident, kiểm tra scope
   1.1. Nếu status = 'resolved' → throw 422 INCIDENT_ALREADY_RESOLVED

2. GỌI CAMUNDA RESET RETRY
   2.1. POST /engine-rest/external-task/:camunda_task_id/retries
        Body: { "retries": 1 }
        (Set lại retries = 1 để Camunda thực hiện lại task)
   2.2. Camunda sẽ tự động xoá incident nếu task thực thi thành công lần này

3. CẬP NHẬT PLATFORM DB
   3.1. UPDATE incidents SET
        retry_attempts = retry_attempts + 1,
        last_retry_at = NOW()
   3.2. Nếu có note: INSERT incident_comments (comment = dto.note, commented_by = currentUser)

4. GHI AUDIT LOG
   action = 'incident.retry', resource_id = incident.id

5. RETURN response DTO
   Lưu ý: incident vẫn là 'open' tại thời điểm này — nó chỉ tự động
   chuyển 'resolved' khi task thực thi thành công (do Camunda Engine xử lý).
   Platform cần có background job/webhook từ Camunda để sync trạng thái.
```

---

### `POST /incidents/bulk-retry`

**UC-28** — Retry hàng loạt incident theo điều kiện lọc.

**Quyền yêu cầu:** `incident.retry` — Operator, Process Owner

**Request Body**

| Field                             | Kiểu     | Bắt buộc | Mô tả                               |
| --------------------------------- | --------- | ---------- | ------------------------------------- |
| `filters`                       | object    | ✅         | Điều kiện lọc incident cần retry |
| `filters.process_definition_id` | uuid?     |            |                                       |
| `filters.topic_id`              | uuid?     |            |                                       |
| `filters.created_after`         | datetime? |            |                                       |
| `filters.created_before`        | datetime? |            |                                       |
| `filters.incident_type`         | string?   |            |                                       |
| `note`                          | string?   |            | Ghi chú lý do                       |

```json
{
  "filters": {
    "topic_id": "uuid-của-topic",
    "created_after": "2024-01-15T00:00:00Z",
    "created_before": "2024-01-15T12:00:00Z"
  },
  "note": "Service payment bị downtime từ 00:00-12:00, retry sau khi đã phục hồi"
}
```

**Response `202 Accepted`**

```json
{
  "success": true,
  "data": {
    "job_id": "uuid",
    "status": "queued",
    "estimated_count": "integer",
    "message": "Bulk retry job đã được đưa vào hàng chờ. Kết quả sẽ được ghi vào audit log."
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
IncidentService.bulkRetry(dto, currentUser):

1. ÁP DỤNG SCOPE FILTER
   Đảm bảo filter chỉ áp dụng trên incidents thuộc process của team user

2. COUNT ESTIMATED
   SELECT COUNT(*) FROM incidents
   WHERE status = 'open' [+ filters + scope]

3. NẾU estimated_count > THRESHOLD (vd: 100):
   → Xử lý bất đồng bộ:
   3.1. INSERT background_jobs (type='bulk_retry', payload=dto, created_by=currentUser)
   3.2. BulkRetryWorker sẽ consume job:
        - Phân trang, mỗi batch 20 incidents
        - Với mỗi incident: gọi /engine-rest/external-task/:id/retries (retries=1)
        - Update DB: retry_attempts += 1, last_retry_at = NOW()
        - Ghi 1 audit log tổng kết cuối: { total, success_count, fail_count }
   3.3. Return 202 kèm job_id

4. NẾU estimated_count <= THRESHOLD:
   → Xử lý đồng bộ trong cùng request:
   4.1. Thực hiện retry từng incident (tương tự UC-27 bước 2-3)
   4.2. Tổng hợp kết quả
   4.3. Return 200 kèm { total, success_count, fail_count, failed_ids }
```

---

## 5. Nhóm 4 — Service vệ tinh (Integration)

---

### `POST /services`

**UC-33** — Đăng ký service vệ tinh mới.

**Quyền yêu cầu:** `service.register` — Platform Admin

**Request Body**

| Field                    | Kiểu                             | Bắt buộc | Mô tả                                                   |
| ------------------------ | --------------------------------- | ---------- | --------------------------------------------------------- |
| `name`                 | string (max 100, slug)            | ✅         | Tên service — chỉ chứa `a-z`, `0-9`, `-`, `_` |
| `display_name`         | string (max 255)                  | ✅         |                                                           |
| `description`          | string?                           |            |                                                           |
| `owner_team_id`        | uuid                              | ✅         |                                                           |
| `communication_mode`   | enum(`rest_polling`, `kafka`) | ✅         | Kênh giao tiếp (UC-38)                                  |
| `kafka_command_topic`  | string?                           |            | Bắt buộc nếu `communication_mode = kafka`            |
| `kafka_result_topic`   | string?                           |            | Bắt buộc nếu `communication_mode = kafka`            |
| `max_concurrent_tasks` | integer?                          |            | Giới hạn concurrency (UC-40)                            |
| `max_tasks_per_second` | decimal?                          |            | Giới hạn throughput (UC-40)                             |

**Response `201 Created`**

```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "name": "string",
    "display_name": "string",
    "status": "inactive",
    "communication_mode": "string",
    "owner_team_id": "uuid",
    "owner_team_name": "string",
    "created_at": "datetime"
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Response lỗi thường gặp**

| HTTP | Error code               | Tình huống                                       |
| ---- | ------------------------ | -------------------------------------------------- |
| 400  | `INVALID_SERVICE_NAME` | Tên chứa ký tự không hợp lệ                 |
| 409  | `SERVICE_NAME_EXISTS`  | Tên đã tồn tại trong env này                 |
| 400  | `KAFKA_TOPIC_REQUIRED` | `communication_mode = kafka` nhưng thiếu topic |

**Các bước xử lý (Service Layer)**

```
IntegrationService.registerService(dto, currentUser):

1. VALIDATE
   1.1. name regex: /^[a-z0-9_-]+$/ → nếu sai: throw INVALID_SERVICE_NAME
   1.2. Kiểm tra communication_mode = 'kafka':
        kafka_command_topic và kafka_result_topic phải có giá trị → nếu thiếu: throw KAFKA_TOPIC_REQUIRED

2. CHECK DUPLICATE
   SELECT 1 FROM services WHERE name = :name AND environment_id = :env AND deleted_at IS NULL
   Nếu tồn tại → throw 409 SERVICE_NAME_EXISTS

3. INSERT services với status = 'inactive'

4. GHI AUDIT LOG: action = 'service.register'

5. RETURN — status 'inactive' vì chưa có credential
```

---

### `POST /services/:id/credentials`

**UC-34** — Cấp credential mới cho service.

**Quyền yêu cầu:** `service.credential.manage` — Platform Admin

**Request — Path Parameters**

| Param  | Kiểu | Mô tả    |
| ------ | ----- | ---------- |
| `id` | uuid  | Service ID |

**Request Body**

| Field               | Kiểu                                | Bắt buộc | Mô tả                                                       |
| ------------------- | ------------------------------------ | ---------- | ------------------------------------------------------------- |
| `credential_type` | enum(`api_key`, `oauth2_client`) | ✅         |                                                               |
| `expires_in_days` | integer?                             |            | Số ngày credential có hiệu lực. Null = không hết hạn  |
| `revoke_existing` | boolean?                             |            | Thu hồi credential cũ trước khi cấp mới. Default: false |

**Response `201 Created`**

```json
{
  "success": true,
  "data": {
    "credential_id": "uuid",
    "credential_type": "string",
    "client_id": "string",
    "client_secret": "string",
    "expires_at": "datetime?",
    "issued_at": "datetime",
    "warning": "Lưu client_secret ngay lập tức. Đây là lần duy nhất hệ thống hiển thị giá trị này."
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
IntegrationService.issueCredential(serviceId, dto, currentUser):

1. LOAD service, kiểm tra tồn tại

2. NẾU revoke_existing = true:
   UPDATE service_credentials SET status='revoked', revoked_at=NOW(), revoked_by=currentUser.id
   WHERE service_id = :serviceId AND status = 'active'

3. SINH CREDENTIAL
   3.1. Nếu credential_type = 'api_key':
        - client_id = 'svc_' + random(16 chars alphanumeric)
        - raw_secret = random(32 chars secure random)
   3.2. Nếu credential_type = 'oauth2_client':
        - client_id = UUID v4
        - raw_secret = random(48 chars secure random)
   3.3. secret_hash = bcrypt(raw_secret, rounds=12)

4. INSERT service_credentials:
   { service_id, credential_type, client_id, client_secret_hash=secret_hash,
     status='active', issued_at=NOW(),
     expires_at = NOW() + expires_in_days (nếu có) }

5. UPDATE services SET status='active' (nếu đang là 'inactive')

6. GHI AUDIT LOG:
   action = 'service.credential_issue'
   after_state = { credential_id, client_id, expires_at }
   (KHÔNG log raw secret)

7. RETURN response kèm raw_secret — đây là lần duy nhất raw_secret được trả về
   Server không lưu raw_secret, không thể retrieve lại sau này.
```

---

### `PUT /services/:id/topic-permissions`

**UC-35** — Cập nhật danh sách topic mà service được phép xử lý.

**Quyền yêu cầu:** `service.topic.manage` — Platform Admin, Process Owner (trong scope)

**Request — Path Parameters**

| Param  | Kiểu | Mô tả    |
| ------ | ----- | ---------- |
| `id` | uuid  | Service ID |

**Request Body**

| Field         | Kiểu  | Bắt buộc | Mô tả                                               |
| ------------- | ------ | ---------- | ----------------------------------------------------- |
| `topic_ids` | uuid[] | ✅         | Danh sách topic ID được phép (replace toàn bộ) |

**Response `200 OK`**

```json
{
  "success": true,
  "data": {
    "service_id": "uuid",
    "granted_topics": [
      {
        "topic_id": "uuid",
        "topic_name": "string",
        "granted_at": "datetime"
      }
    ],
    "revoked_topic_count": "integer"
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
IntegrationService.updateTopicPermissions(serviceId, dto, currentUser):

1. LOAD service

2. VALIDATE topic_ids
   SELECT id FROM topics WHERE id IN (:topic_ids) AND environment_id = :env
   Nếu có id nào không tồn tại → throw 400 kèm danh sách id không hợp lệ

3. SCOPE CHECK (nếu caller là Process Owner, không phải Admin)
   Chỉ được grant topic thuộc process mà mình sở hữu

4. DIFF COMPUTATION (transaction)
   4.1. current_topic_ids = SELECT topic_id FROM service_topic_permissions
                             WHERE service_id = :serviceId AND revoked_at IS NULL
   4.2. to_revoke = current_topic_ids \ dto.topic_ids
   4.3. to_grant = dto.topic_ids \ current_topic_ids

5. APPLY CHANGES
   5.1. UPDATE service_topic_permissions SET revoked_at = NOW()
        WHERE service_id = :serviceId AND topic_id IN (:to_revoke) AND revoked_at IS NULL
   5.2. INSERT service_topic_permissions (service_id, topic_id, granted_by, granted_at)
        FOR EACH topic_id IN to_grant

6. GHI AUDIT LOG
   action = 'service.topic_grant' (hoặc 'service.topic_revoke')
   before_state = { topic_ids: current_topic_ids }
   after_state = { topic_ids: dto.topic_ids }

7. RETURN danh sách topic đang active sau khi update
```

---

### `GET /services`

**UC-36** — Danh sách service và trạng thái kết nối.

**Quyền yêu cầu:** `service.read` — Operator, Platform Admin

**Request — Query Parameters**

| Param                 | Kiểu                                        | Mô tả                     |
| --------------------- | -------------------------------------------- | --------------------------- |
| `page`              | integer?                                     | Default: 1                  |
| `page_size`         | integer?                                     | Default: 20                 |
| `status`            | enum(`inactive`,`active`,`suspended`)? |                             |
| `connection_status` | enum(`online`,`offline`)?                |                             |
| `team_id`           | uuid?                                        |                             |
| `search`            | string?                                      | Tìm theo name/display_name |

**Response `200 OK`**

```json
{
  "success": true,
  "data": [
    {
      "id": "uuid",
      "name": "string",
      "display_name": "string",
      "status": "enum(inactive,active,suspended)",
      "connection_status": "enum(online,offline)",
      "communication_mode": "enum(rest_polling,kafka)",
      "owner_team_name": "string",
      "last_heartbeat_at": "datetime?",
      "active_worker_count": "integer",
      "permitted_topic_count": "integer",
      "created_at": "datetime"
    }
  ],
  "pagination": { "page": "integer", "page_size": "integer", "total_items": "integer", "total_pages": "integer" },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
IntegrationService.listServices(query, currentUser):

1. BUILD QUERY:
   SELECT s.*, t.name AS owner_team_name
   FROM services s
   JOIN teams t ON s.owner_team_id = t.id
   WHERE s.environment_id = :env AND s.deleted_at IS NULL
   [+ dynamic filters]

2. ENRICH DATA (batch)
   2.1. active_worker_count: đếm worker đang kết nối (từ in-memory registry hoặc bảng riêng)
   2.2. permitted_topic_count:
        SELECT service_id, COUNT(*) FROM service_topic_permissions
        WHERE service_id IN (:ids) AND revoked_at IS NULL
        GROUP BY service_id

3. RETURN
```

---

## 6. Nhóm 5 — Cấu hình hệ thống

---

### `PUT /system/configs`

**UC-41** — Cập nhật cấu hình hạ tầng / engine / bảo mật.

**Quyền yêu cầu:** Platform Admin (role `platform_admin`)

**Request Body**

| Field                           | Kiểu                                                              | Bắt buộc | Mô tả                                                                                           |
| ------------------------------- | ------------------------------------------------------------------ | ---------- | ------------------------------------------------------------------------------------------------- |
| `group`                       | enum(`infrastructure`,`engine`,`security`,`communication`) | ✅         | Nhóm cấu hình                                                                                  |
| `configs`                     | object[]                                                           | ✅         | Danh sách key-value cần cập nhật                                                              |
| `configs[].key`               | string                                                             | ✅         | Khóa cấu hình                                                                                  |
| `configs[].value`             | string                                                             | ✅         | Giá trị (serialized string, JSON nếu cần)                                                     |
| `reason`                      | string (max 500)                                                   | ✅         | Lý do thay đổi (bắt buộc)                                                                    |
| `test_connection_before_save` | boolean?                                                           |            | Kiểm tra kết nối trước khi lưu (chỉ áp dụng cho group `infrastructure`). Default: true |

```json
{
  "group": "infrastructure",
  "configs": [
    { "key": "camunda.rest.base_url", "value": "http://camunda:8080/engine-rest" },
    { "key": "camunda.rest.auth_type", "value": "basic" }
  ],
  "reason": "Migrate Camunda sang cluster mới sau bảo trì",
  "test_connection_before_save": true
}
```

**Response `200 OK`**

```json
{
  "success": true,
  "data": {
    "updated_keys": "string[]",
    "connection_test_result": {
      "tested": "boolean",
      "success": "boolean",
      "latency_ms": "integer?",
      "error": "string?"
    },
    "updated_by": "uuid",
    "updated_at": "datetime"
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
SystemConfigService.update(dto, currentUser):

1. VALIDATE
   1.1. Kiểm tra từng key thuộc whitelist hợp lệ của group đó
        (hardcoded map: infrastructure → ['camunda.rest.base_url', 'kafka.bootstrap_servers', ...])
        → key không thuộc whitelist: throw 400 UNKNOWN_CONFIG_KEY
   1.2. Kiểm tra value không rỗng với các key bắt buộc

2. BACKUP CURRENT VALUES
   FOR EACH config_key IN dto.configs:
     current = SELECT config_value FROM system_configs WHERE config_group=:group AND config_key=:key
     → lưu current vào previous_values map (dùng ở bước 5)

3. TEST CONNECTION (nếu group = 'infrastructure' và test_connection_before_save = true)
   3.1. Build temp config bằng cách merge current config với dto
   3.2. Thử kết nối:
        - Camunda: GET <base_url>/engine với auth tương ứng
        - Kafka: producer.connect() với bootstrap_servers mới
   3.3. Nếu test thất bại → throw 422 CONNECTION_TEST_FAILED kèm chi tiết lỗi
        KHÔNG lưu config vào DB

4. LƯU VÀO DB (transaction)
   FOR EACH config IN dto.configs:
     UPSERT system_configs ON CONFLICT (environment_id, config_group, config_key):
       SET config_value = :value,
           previous_value = :current_value,
           version = version + 1,
           updated_by = currentUser.id,
           updated_at = NOW()

5. GHI AUDIT LOG
   action = 'config.update'
   resource_type = 'system_config'
   resource_id = group
   before_state = { configs: previous_values }
   after_state = { configs: dto.configs }
   reason = dto.reason

6. HOT-RELOAD (nếu có)
   Publish event nội bộ 'config.updated' → các module liên quan (CamundaClient, KafkaClient)
   reload connection với config mới mà không cần restart service

7. RETURN result
```

---

## 7. Nhóm 6 — User & Phân quyền

---

### `POST /users`

**UC-48** — Tạo tài khoản người dùng mới.

**Quyền yêu cầu:** Platform Admin

**Request Body**

| Field                | Kiểu                    | Bắt buộc | Mô tả                               |
| -------------------- | ------------------------ | ---------- | ------------------------------------- |
| `email`            | string (email format)    | ✅         |                                       |
| `display_name`     | string (max 255)         | ✅         |                                       |
| `auth_type`        | enum(`local`, `sso`) | ✅         |                                       |
| `password`         | string (min 8 chars)?    |            | Bắt buộc nếu `auth_type = local` |
| `initial_role_ids` | uuid[]?                  |            | Gán role ngay khi tạo               |
| `team_scope_ids`   | uuid[]?                  |            | Gán scope team ngay khi tạo         |

**Response `201 Created`**

```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "email": "string",
    "display_name": "string",
    "auth_type": "string",
    "status": "active",
    "roles": [
      { "role_id": "uuid", "role_name": "string" }
    ],
    "team_scopes": [
      { "team_id": "uuid", "team_name": "string" }
    ],
    "created_at": "datetime"
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
UserService.create(dto, currentUser):

1. VALIDATE
   1.1. email: định dạng hợp lệ + CHECK duplicate (SELECT 1 FROM users WHERE email=:email AND deleted_at IS NULL)
   1.2. Nếu auth_type = 'local' và không có password → throw 400 PASSWORD_REQUIRED
   1.3. Nếu auth_type = 'local': kiểm tra độ mạnh password (min 8 chars, ít nhất 1 số, 1 chữ hoa)
   1.4. Nếu initial_role_ids có giá trị: validate tất cả role_ids tồn tại trong bảng roles

2. HASH PASSWORD (nếu local)
   password_hash = bcrypt(dto.password, rounds=12)

3. INSERT users:
   { email, display_name, auth_type, password_hash, status='active', created_by=currentUser.id }

4. GRANT ROLES (nếu có initial_role_ids, trong transaction)
   FOR EACH role_id:
     INSERT user_roles (user_id, role_id, granted_by=currentUser.id, granted_at=NOW())

5. GRANT TEAM SCOPES (nếu có team_scope_ids)
   FOR EACH team_id:
     INSERT user_team_scopes (user_id, team_id, granted_by=currentUser.id, granted_at=NOW())

6. GHI AUDIT LOG:
   action = 'user.create'
   after_state = { email, roles: initial_role_ids, scopes: team_scope_ids }

7. RETURN (KHÔNG trả về password_hash)
```

---

### `PUT /users/:id/roles`

**UC-49** — Cập nhật vai trò của user.

**Quyền yêu cầu:** Platform Admin

**Request — Path Parameters**

| Param  | Kiểu | Mô tả |
| ------ | ----- | ------- |
| `id` | uuid  | User ID |

**Request Body**

| Field        | Kiểu   | Bắt buộc | Mô tả                                  |
| ------------ | ------- | ---------- | ---------------------------------------- |
| `role_ids` | uuid[]  | ✅         | Danh sách role mới (replace toàn bộ) |
| `reason`   | string? |            | Lý do thay đổi quyền                 |

**Response `200 OK`**

```json
{
  "success": true,
  "data": {
    "user_id": "uuid",
    "current_roles": [
      { "role_id": "uuid", "role_name": "string", "granted_at": "datetime" }
    ],
    "added_roles": "string[]",
    "removed_roles": "string[]"
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
UserService.updateRoles(userId, dto, currentUser):

1. LOAD user, kiểm tra tồn tại và không phải deleted

2. NGĂN CHẶN TỰ REVOKE
   Nếu userId = currentUser.id VÀ 'platform_admin' không có trong dto.role_ids
   → throw 403 CANNOT_REVOKE_OWN_ADMIN_ROLE

3. DIFF COMPUTATION
   current_role_ids = SELECT role_id FROM user_roles WHERE user_id=:id AND revoked_at IS NULL
   to_remove = current_role_ids \ dto.role_ids
   to_add = dto.role_ids \ current_role_ids

4. APPLY TRONG TRANSACTION
   4.1. UPDATE user_roles SET revoked_at=NOW() WHERE user_id=:id AND role_id IN (:to_remove)
   4.2. INSERT user_roles FOR EACH role_id IN to_add

5. GHI AUDIT LOG
   action = 'user.role_grant' / 'user.role_revoke'
   before_state = { roles: current_role_ids }
   after_state = { roles: dto.role_ids }
   reason = dto.reason

6. RETURN current state sau update
```

---

## 8. Nhóm 8 — Client SDK APIs

> Các API trong nhóm này được gọi bởi **Client SDK** phía service vệ tinh, xác thực bằng `X-Api-Key`. Không hiển thị trên AdminUI.

---

### `POST /sdk/workers/register`

**UC-59** — Đăng ký worker lắng nghe các topic.

**Xác thực:** `X-Api-Key` của service

**Request Body**

| Field                | Kiểu            | Bắt buộc | Mô tả                                                            |
| -------------------- | ---------------- | ---------- | ------------------------------------------------------------------ |
| `worker_id`        | string (max 255) | ✅         | ID định danh worker instance (vd:`payment-service-pod-abc123`) |
| `topic_names`      | string[]         | ✅         | Danh sách tên topic muốn lắng nghe                             |
| `max_jobs`         | integer?         |            | Số job tối đa worker nhận mỗi lần fetch. Default: 10         |
| `lock_duration_ms` | integer?         |            | Thời gian lock dự kiến mỗi job. Default: từ topic_configs     |

**Response `200 OK`**

```json
{
  "success": true,
  "data": {
    "worker_id": "string",
    "service_id": "uuid",
    "service_name": "string",
    "granted_topics": "string[]",
    "rejected_topics": [
      {
        "topic_name": "string",
        "reason": "string"
      }
    ],
    "registered_at": "datetime"
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
SdkWorkerService.register(dto, apiKey):

1. XÁC THỰC API KEY
   1.1. Tách client_id từ apiKey (format: "<client_id>:<raw_secret>")
   1.2. SELECT * FROM service_credentials WHERE client_id = :client_id AND status = 'active'
   1.3. Nếu không tìm thấy → throw 401 INVALID_API_KEY
   1.4. Nếu expires_at < NOW() → throw 401 CREDENTIAL_EXPIRED
   1.5. bcrypt.compare(raw_secret, stored_hash) → nếu sai → throw 401 INVALID_API_KEY
   1.6. UPDATE service_credentials SET last_used_at = NOW()
   1.7. Load service từ service_id, kiểm tra status = 'active'

2. KIỂM TRA TOPIC PERMISSIONS
   FOR EACH topic_name IN dto.topic_names:
     2.1. SELECT t.id FROM topics t
          JOIN service_topic_permissions stp ON t.id = stp.topic_id
          WHERE t.name = :topic_name AND t.environment_id = :env
            AND stp.service_id = :service_id AND stp.revoked_at IS NULL
     2.2. Nếu tìm thấy → granted_topics.add(topic_name)
     2.3. Nếu không tìm thấy → rejected_topics.add({ topic_name, reason: 'NOT_PERMITTED' })

3. ĐĂNG KÝ VÀO WORKER REGISTRY (in-memory hoặc Redis)
   worker_registry.set(key=worker_id, value={
     service_id, topic_names: granted_topics,
     max_jobs: dto.max_jobs,
     lock_duration_ms: dto.lock_duration_ms,
     registered_at: NOW()
   }, ttl=60s)  ← TTL ngắn, cần heartbeat để duy trì

4. UPDATE services SET last_heartbeat_at = NOW(), connection_status = 'online'

5. LOG (không phải audit log chính thức): 'worker.registered'

6. RETURN kèm danh sách granted/rejected topics
```

---

### `GET /sdk/tasks/fetch`

**UC-60** — Fetch task để xử lý (long-poll).

**Xác thực:** `X-Api-Key`

**Request — Query Parameters**

| Param                | Kiểu    | Bắt buộc | Mô tả                                                               |
| -------------------- | -------- | ---------- | --------------------------------------------------------------------- |
| `worker_id`        | string   | ✅         | Worker ID đã đăng ký                                             |
| `topic_names`      | string[] | ✅         | Danh sách topic cần fetch (phải là subset của granted topics)    |
| `max_jobs`         | integer? |            | Default: từ worker registration. Max: 100                            |
| `lock_duration_ms` | integer? |            | Thời gian lock (ms). Default: từ topic_config                       |
| `long_poll_ms`     | integer? |            | Thời gian chờ nếu không có task (ms). Default: 30000, Max: 60000 |

**Response `200 OK`**

```json
{
  "success": true,
  "data": {
    "tasks": [
      {
        "task_id": "string",
        "topic_name": "string",
        "process_instance_id": "uuid",
        "process_key": "string",
        "activity_id": "string",
        "activity_name": "string",
        "variables": {
          "<key>": {
            "value": "any",
            "type": "string"
          }
        },
        "lock_expiry_time": "datetime",
        "retry_count": "integer"
      }
    ],
    "fetched_count": "integer"
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
SdkTaskService.fetchAndLock(dto, service):

1. VALIDATE WORKER
   worker = worker_registry.get(dto.worker_id)
   Nếu không tồn tại hoặc đã hết TTL → throw 400 WORKER_NOT_REGISTERED (yêu cầu register lại)

2. VALIDATE TOPIC PERMISSIONS
   FOR EACH topic_name IN dto.topic_names:
     Nếu topic_name ∉ worker.granted_topics → loại bỏ khỏi danh sách request (hoặc throw 403 tuỳ policy)

3. CHECK RATE LIMIT (nếu cấu hình max_tasks_per_second cho service)
   Dùng token bucket hoặc sliding window (Redis) để kiểm tra service chưa vượt ngưỡng

4. GỌI CAMUNDA FETCH AND LOCK
   POST /engine-rest/external-task/fetchAndLock
   Body:
   {
     "workerId": dto.worker_id,
     "maxTasks": dto.max_jobs,
     "usePriority": false,
     "asyncResponseTimeout": dto.long_poll_ms,
     "topics": [
       {
         "topicName": topic_name,
         "lockDuration": lock_duration_ms,
         "variables": ["*"]  // fetch tất cả variables
       }
       FOR EACH topic_name IN validated_topics
     ]
   }
   → Camunda sẽ long-poll nếu không có task ngay

5. ĐỒNG BỘ external_tasks (UPSERT — KHÔNG chỉ UPDATE)
   FOR EACH camunda_task IN response:
     UPSERT external_tasks ON CONFLICT (camunda_task_id) DO UPDATE SET
       status='locked', locked_by_service_id=service.id,
       lock_expiry_time=NOW()+lock_duration, worker_instance_id=dto.worker_id,
       updated_at=NOW()
     VALUES (
       camunda_task_id=camunda_task.id,
       process_instance_id=(SELECT id FROM process_instances WHERE camunda_instance_id=camunda_task.processInstanceId),
       topic_id=(SELECT id FROM topics WHERE name=camunda_task.topicName AND environment_id=:env),
       activity_id=camunda_task.activityId, activity_name=camunda_task.activityName,
       status='locked', locked_by_service_id=service.id,
       lock_expiry_time=NOW()+lock_duration, retry_count=0,
       created_at=NOW(), updated_at=NOW()
     )

6. TRANSFORM VÀ ENRICH RESPONSE
   FOR EACH camunda_task IN response:
     5.1. Map camunda variable types → JSON values
     5.2. Lookup process_instance_id từ platform DB:
          SELECT id FROM process_instances WHERE camunda_instance_id = task.processInstanceId
     5.3. Update external_tasks (nếu cần sync):
          UPDATE external_tasks SET status='locked', locked_by_service_id=service.id,
          lock_expiry_time=NOW()+lock_duration, worker_instance_id=dto.worker_id
          WHERE camunda_task_id = task.id

6. RETURN task list
```

---

### `POST /sdk/tasks/:taskId/complete`

**UC-61** — Báo hoàn thành task.

**Xác thực:** `X-Api-Key`

**Request — Path Parameters**

| Param      | Kiểu  | Mô tả                                        |
| ---------- | ------ | ---------------------------------------------- |
| `taskId` | string | Camunda External Task ID (từ kết quả fetch) |

**Request Body**

| Field         | Kiểu   | Bắt buộc | Mô tả                                                               |
| ------------- | ------- | ---------- | --------------------------------------------------------------------- |
| `worker_id` | string  | ✅         | Worker ID đang giữ lock task này                                   |
| `variables` | object? |            | Biến đầu ra cần trả về engine. Key-value với value là `any` |

```json
{
  "worker_id": "payment-service-pod-abc123",
  "variables": {
    "paymentResult": "SUCCESS",
    "transactionId": "TXN-20240115-999",
    "chargedAmount": 250000
  }
}
```

**Response `200 OK`**

```json
{
  "success": true,
  "data": {
    "task_id": "string",
    "status": "completed",
    "completed_at": "datetime"
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Response lỗi thường gặp**

| HTTP | Error code               | Tình huống                                                   |
| ---- | ------------------------ | -------------------------------------------------------------- |
| 404  | `TASK_NOT_FOUND`       | Task ID không tồn tại                                       |
| 409  | `TASK_LOCK_EXPIRED`    | Lock đã hết hạn, task đã được nhận bởi worker khác |
| 403  | `TASK_LOCKED_BY_OTHER` | Worker khác đang giữ lock                                   |

**Các bước xử lý (Service Layer)**

```
SdkTaskService.complete(taskId, dto, service):

1. GỌI CAMUNDA COMPLETE
   POST /engine-rest/external-task/:taskId/complete
   Body:
   {
     "workerId": dto.worker_id,
     "variables": {
       "<key>": { "value": <val>, "type": "<camunda_type>" }
       FOR EACH key-value IN dto.variables
     }
   }
   Xử lý lỗi Camunda:
     - 404 → throw TASK_NOT_FOUND
     - 400 (workerId mismatch) → throw TASK_LOCKED_BY_OTHER
     - 400 (lock expired) → throw TASK_LOCK_EXPIRED

2. CẬP NHẬT PLATFORM DB
   UPDATE external_tasks SET
     status = 'completed',
     completed_at = NOW(),
     processing_duration_ms = EXTRACT(EPOCH FROM (NOW() - created_at)) * 1000
   WHERE camunda_task_id = :taskId

3. RETURN response
   Lưu ý: Engine Camunda tự động tiến hành bước tiếp theo trong BPMN.
   Platform DB sẽ nhận cập nhật trạng thái instance qua background sync.
```

---

### `POST /sdk/tasks/:taskId/fail`

**UC-62** — Báo lỗi kỹ thuật khi xử lý task.

**Xác thực:** `X-Api-Key`

**Request — Path Parameters**

| Param      | Kiểu  | Mô tả                  |
| ---------- | ------ | ------------------------ |
| `taskId` | string | Camunda External Task ID |

**Request Body**

| Field                | Kiểu            | Bắt buộc | Mô tả                                                                                         |
| -------------------- | ---------------- | ---------- | ----------------------------------------------------------------------------------------------- |
| `worker_id`        | string           | ✅         |                                                                                                 |
| `error_message`    | string (max 500) | ✅         | Thông báo lỗi ngắn gọn                                                                     |
| `error_details`    | string?          |            | Stack trace hoặc chi tiết kỹ thuật (max 4000 chars)                                         |
| `retry_timeout_ms` | long?            |            | Thời gian chờ trước lần retry tiếp theo (ms). Nếu không truyền, dùng cấu hình topic |

```json
{
  "worker_id": "payment-service-pod-abc123",
  "error_message": "Payment gateway timeout after 30s",
  "error_details": "java.net.SocketTimeoutException: Read timed out\n  at ...",
  "retry_timeout_ms": 30000
}
```

**Response `200 OK`**

```json
{
  "success": true,
  "data": {
    "task_id": "string",
    "status": "failed",
    "retry_remaining": "integer",
    "next_retry_at": "datetime?",
    "incident_created": "boolean",
    "incident_id": "uuid?"
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
SdkTaskService.fail(taskId, dto, service):

1. LOAD TASK INFO (để biết retries còn lại)
   external_task = SELECT * FROM external_tasks WHERE camunda_task_id = :taskId
   topic_config = SELECT * FROM topic_configs WHERE topic_id = external_task.topic_id

2. TÍNH RETRY REMAINING
   retries_remaining = (external_task.retry_remaining ?? topic_config.retry_max_count) - 1
   Nếu retry_remaining < 0 → set về 0

3. TÍNH RETRY TIMEOUT
   retry_timeout = dto.retry_timeout_ms ?? tính từ topic_config:
     Nếu backoff_strategy = 'fixed': topic_config.retry_initial_interval_ms
     Nếu backoff_strategy = 'exponential':
       interval = initial * (multiplier ^ attempt_number)
       interval = MIN(interval, retry_max_interval_ms)

4. GỌI CAMUNDA FAIL
   POST /engine-rest/external-task/:taskId/failure
   Body:
   {
     "workerId": dto.worker_id,
     "errorMessage": dto.error_message,
     "errorDetails": dto.error_details,
     "retries": retries_remaining,
     "retryTimeout": retry_timeout
   }

5. CẬP NHẬT PLATFORM DB
   5.1. UPDATE external_tasks SET
        status = IF(retries_remaining > 0, 'pending', 'failed'),
        retry_count = retry_count + 1,
        retry_remaining = retries_remaining,
        error_message = dto.error_message,
        error_details = dto.error_details
   5.2. Nếu retries_remaining = 0:
        → Camunda sẽ tự tạo Incident
        → Platform cần sync Incident từ Camunda (background job hoặc webhook)
        → Tạm thời: INSERT incidents với status='open' (sẽ được enrich bởi sync job)

6. RETURN response kèm incident_id nếu vừa tạo
```

---

### `POST /sdk/tasks/:taskId/bpmn-error`

**UC-63** — Ném lỗi nghiệp vụ có chủ đích (BPMN Error).

**Xác thực:** `X-Api-Key`

**Request — Path Parameters**

| Param      | Kiểu  | Mô tả                  |
| ---------- | ------ | ------------------------ |
| `taskId` | string | Camunda External Task ID |

**Request Body**

| Field             | Kiểu            | Bắt buộc | Mô tả                                                                 |
| ----------------- | ---------------- | ---------- | ----------------------------------------------------------------------- |
| `worker_id`     | string           | ✅         |                                                                         |
| `error_code`    | string           | ✅         | Mã lỗi nghiệp vụ (phải khớp với Error Boundary Event trong BPMN) |
| `error_message` | string (max 500) | ✅         | Mô tả lỗi                                                            |
| `variables`     | object?          |            | Biến muốn truyền vào nhánh xử lý lỗi                            |

```json
{
  "worker_id": "payment-service-pod-abc123",
  "error_code": "PAYMENT_DECLINED",
  "error_message": "Thẻ bị từ chối: không đủ số dư",
  "variables": {
    "declineReason": "INSUFFICIENT_FUNDS",
    "declineCode": "51"
  }
}
```

**Response `200 OK`**

```json
{
  "success": true,
  "data": {
    "task_id": "string",
    "status": "bpmn_error_thrown",
    "error_code": "string",
    "thrown_at": "datetime"
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
SdkTaskService.throwBpmnError(taskId, dto, service):

1. GỌI CAMUNDA BPMN ERROR
   POST /engine-rest/external-task/:taskId/bpmnError
   Body:
   {
     "workerId": dto.worker_id,
     "errorCode": dto.error_code,
     "errorMessage": dto.error_message,
     "variables": {
       "<key>": { "value": <val>, "type": <type> }
       FOR EACH key-value IN dto.variables
     }
   }
   Xử lý lỗi Camunda:
     - 404 → throw TASK_NOT_FOUND
     - 400 (workerId mismatch) → throw TASK_LOCKED_BY_OTHER

2. CẬP NHẬT PLATFORM DB
   UPDATE external_tasks SET
     status = 'completed',
     completed_at = NOW()
   WHERE camunda_task_id = :taskId
   (BPMN Error được coi là "hoàn tất" ở phía task — engine tự rẽ nhánh)

3. RETURN response
   Lưu ý: KHÔNG tạo Incident — đây là lỗi nghiệp vụ có chủ đích.
   Engine Camunda bắt Error Event và điều phối sang nhánh xử lý lỗi trong BPMN.
```

---

### `POST /sdk/heartbeat`

**UC-64** — Gửi tín hiệu "còn sống" từ worker.

**Xác thực:** `X-Api-Key`

**Request Body**

| Field               | Kiểu     | Bắt buộc | Mô tả                                                      |
| ------------------- | --------- | ---------- | ------------------------------------------------------------ |
| `worker_id`       | string    | ✅         |                                                              |
| `active_task_ids` | string[]? |            | Danh sách task đang xử lý (để gia hạn lock nếu cần) |
| `metadata`        | object?   |            | Thông tin tuỳ chọn: version, hostname, memory...          |

```json
{
  "worker_id": "payment-service-pod-abc123",
  "active_task_ids": ["camunda-task-id-001", "camunda-task-id-002"],
  "metadata": {
    "version": "1.2.3",
    "hostname": "payment-pod-abc123",
    "memory_mb": 512
  }
}
```

**Response `200 OK`**

```json
{
  "success": true,
  "data": {
    "acknowledged": true,
    "extended_locks_count": "integer",
    "server_timestamp": "datetime"
  },
  "meta": { "request_id": "uuid", "timestamp": "datetime" }
}
```

**Các bước xử lý (Service Layer)**

```
SdkWorkerService.heartbeat(dto, service):

1. UPDATE WORKER REGISTRY (in-memory / Redis)
   worker_registry.refresh(dto.worker_id, ttl=60s)
   Nếu worker không tìm thấy trong registry → trả về 200 nhưng thêm field
   "requires_reregister": true để SDK biết cần gọi register lại

2. UPDATE SERVICE HEARTBEAT
   UPDATE services SET
     last_heartbeat_at = NOW(),
     connection_status = 'online'
   WHERE id = service.id

3. GIA HẠN LOCK CHO ACTIVE TASKS (nếu có active_task_ids)
   FOR EACH task_id IN dto.active_task_ids:
     3.1. Load external_task, kiểm tra còn trong thời hạn lock không
     3.2. Nếu lock sắp hết (còn < 20% thời gian):
          POST /engine-rest/external-task/:task_id/extendLock
          Body: { "workerId": dto.worker_id, "newDuration": lock_duration_ms }
          → Update lock_expiry_time trong external_tasks
     3.3. Count số task đã được extend → trả về extended_locks_count

4. RETURN response
```

---

## 9. Phụ lục

### 9.1 Bảng Error Codes

| Code                             | HTTP | Mô tả                                             |
| -------------------------------- | ---- | --------------------------------------------------- |
| `BPMN_INVALID_SYNTAX`          | 400  | File BPMN không hợp lệ về cú pháp             |
| `BPMN_MISSING_TOPIC`           | 400  | Service Task thiếu topic name                      |
| `BPMN_VALIDATION_FAILED`       | 400  | Vi phạm rule platform                              |
| `PROCESS_NOT_FOUND`            | 404  | Process definition không tồn tại                 |
| `PROCESS_SUSPENDED`            | 422  | Process đang bị tạm dừng                        |
| `PROCESS_KEY_OWNER_CONFLICT`   | 409  | Process key đã thuộc team khác                  |
| `INSTANCE_NOT_FOUND`           | 404  | Process instance không tồn tại                   |
| `INSTANCE_ALREADY_ENDED`       | 422  | Instance đã kết thúc                            |
| `INCIDENT_NOT_FOUND`           | 404  | Incident không tồn tại                           |
| `INCIDENT_ALREADY_RESOLVED`    | 422  | Incident đã được giải quyết                  |
| `SERVICE_NAME_EXISTS`          | 409  | Tên service đã tồn tại                         |
| `INVALID_SERVICE_NAME`         | 400  | Tên service chứa ký tự không hợp lệ          |
| `KAFKA_TOPIC_REQUIRED`         | 400  | Thiếu Kafka topic config                           |
| `SERVICE_NOT_AUTHORIZED`       | 403  | Service không có quyền start process             |
| `TEAM_NOT_FOUND`               | 404  | Team không tồn tại                               |
| `PASSWORD_REQUIRED`            | 400  | Thiếu password cho local auth                      |
| `CANNOT_REVOKE_OWN_ADMIN_ROLE` | 403  | Không thể tự xoá quyền admin của chính mình |
| `WORKER_NOT_REGISTERED`        | 400  | Worker chưa đăng ký hoặc đã hết TTL         |
| `TASK_NOT_FOUND`               | 404  | Task không tồn tại                               |
| `TASK_LOCK_EXPIRED`            | 409  | Lock task đã hết hạn                            |
| `TASK_LOCKED_BY_OTHER`         | 403  | Task đang được giữ bởi worker khác           |
| `INVALID_API_KEY`              | 401  | API Key không hợp lệ                             |
| `CREDENTIAL_EXPIRED`           | 401  | Credential đã hết hạn                           |
| `CONNECTION_TEST_FAILED`       | 422  | Kiểm tra kết nối hạ tầng thất bại            |
| `UNKNOWN_CONFIG_KEY`           | 400  | Config key không nằm trong whitelist              |
| `ENGINE_UNAVAILABLE`           | 503  | Không thể kết nối tới Camunda Engine           |

### 9.2 Quy tắc phân quyền tổng hợp

| API                                       | platform_admin | process_owner | operator        | service (SDK) |
| ----------------------------------------- | -------------- | ------------- | --------------- | ------------- |
| `POST /process-definitions/deploy`      | ✅             | ✅ (scope)    | ❌              | ❌            |
| `GET /process-definitions`              | ✅             | ✅ (scope)    | ✅ (scope)      | ❌            |
| `GET /process-definitions/:id`          | ✅             | ✅ (scope)    | ✅ (scope)      | ❌            |
| `POST /process-instances`               | ✅             | ✅ (scope)    | ✅ (scope)      | ✅ (UC-66)    |
| `GET /process-instances`                | ✅             | ✅ (scope)    | ✅ (scope)      | ❌            |
| `GET /process-instances/:id`            | ✅             | ✅ (scope)    | ✅ (scope)      | ✅ read-only  |
| `POST /process-instances/:id/terminate` | ✅             | ✅ (scope)    | ✅ (quyền cao) | ❌            |
| `GET /process-instances/:id/history`    | ✅             | ✅ (scope)    | ✅ (scope)      | ❌            |
| `GET /incidents`                        | ✅             | ✅ (scope)    | ✅ (scope)      | ❌            |
| `GET /incidents/:id`                    | ✅             | ✅ (scope)    | ✅ (scope)      | ❌            |
| `POST /incidents/:id/retry`             | ✅             | ✅ (scope)    | ✅              | ❌            |
| `POST /incidents/bulk-retry`            | ✅             | ✅ (scope)    | ✅              | ❌            |
| `POST /services`                        | ✅             | ❌            | ❌              | ❌            |
| `POST /services/:id/credentials`        | ✅             | ❌            | ❌              | ❌            |
| `PUT /services/:id/topic-permissions`   | ✅             | ✅ (scope)    | ❌              | ❌            |
| `GET /services`                         | ✅             | ❌            | ✅              | ❌            |
| `PUT /system/configs`                   | ✅             | ❌            | ❌              | ❌            |
| `POST /users`                           | ✅             | ❌            | ❌              | ❌            |
| `PUT /users/:id/roles`                  | ✅             | ❌            | ❌              | ❌            |
| `POST /sdk/workers/register`            | ❌             | ❌            | ❌              | ✅            |
| `GET /sdk/tasks/fetch`                  | ❌             | ❌            | ❌              | ✅            |
| `POST /sdk/tasks/:taskId/complete`      | ❌             | ❌            | ❌              | ✅            |
| `POST /sdk/tasks/:taskId/fail`          | ❌             | ❌            | ❌              | ✅            |
| `POST /sdk/tasks/:taskId/bpmn-error`    | ❌             | ❌            | ❌              | ✅            |
| `POST /sdk/heartbeat`                   | ❌             | ❌            | ❌              | ✅            |

### 9.3 Camunda Engine REST endpoints được dùng

| Platform API       | Camunda Endpoint                            |
| ------------------ | ------------------------------------------- |
| Deploy BPMN        | `POST /deployment/create`                 |
| Start instance     | `POST /process-definition/key/:key/start` |
| Terminate instance | `DELETE /process-instance/:id`            |
| Activity history   | `GET /history/activity-instance`          |
| Instance variables | `GET /process-instance/:id/variables`     |
| Reset retry        | `POST /external-task/:id/retries`         |
| Fetch and lock     | `POST /external-task/fetchAndLock`        |
| Complete task      | `POST /external-task/:id/complete`        |
| Fail task          | `POST /external-task/:id/failure`         |
| BPMN error         | `POST /external-task/:id/bpmnError`       |
| Extend lock        | `POST /external-task/:id/extendLock`      |
| Modify instance    | `POST /process-instance/:id/modification` |
