# Workflow Platform — Đặc tả Database

> **Phiên bản:** 0.1 (Draft)
> **Tài liệu tham chiếu:** `01-workflow-platform-overview.md`, `02-usecase-spec.md`
> **Mục đích:** Định nghĩa schema database của Workflow Platform (lớp platform, không bao gồm DB nghiệp vụ của service vệ tinh). Tài liệu này là cơ sở cho thiết kế API, AdminUI, và tích hợp Client SDK ở các bước sau.

---

## 1. Nguyên tắc thiết kế database

- **Phạm vi:** Chỉ mô tả database của **Workflow Platform Core**. Camunda Engine có schema nội bộ riêng (quản lý bởi Camunda, không mô tả ở đây). Platform DB lưu trữ dữ liệu bổ sung mà Camunda không quản lý: metadata process, thông tin service, phân quyền, audit log, cấu hình, v.v.
- **Tách bạch rõ ràng:** Dữ liệu nghiệp vụ (business data) của từng service vệ tinh **không** lưu trong DB này. Platform chỉ lưu dữ liệu liên quan đến điều phối, quản trị và quan sát.
- **Soft delete:** Hầu hết các thực thể quan trọng (process definition, service, user) được đánh dấu xoá mềm (`deleted_at`) thay vì xoá cứng — để đảm bảo toàn vẹn lịch sử audit.
- **Audit trail:** Mọi thay đổi có tính rủi ro cao (sửa biến instance, di chuyển token, thay đổi cấu hình) đều ghi vào bảng `audit_logs` trước khi áp dụng.
- **Timestamp chuẩn:** Tất cả bảng có `created_at` và `updated_at` kiểu `TIMESTAMPTZ` (có timezone).
- **UUID làm primary key:** Dùng `UUID v4` cho các bảng chính để tránh lộ thông tin tuần tự và dễ tích hợp đa môi trường.

---

## 2. Sơ đồ quan hệ tổng quan (ERD — mức logic)

```
environments
    │
    ├──< process_definitions >──< process_definition_versions
    │           │
    │           └──< process_tags
    │
    ├──< services >──< service_credentials
    │       ├──< service_topic_permissions
    │       └──< service_process_permissions
    │
    ├──< topics >──< topic_configs
    │
    ├──< users >──< user_roles >── roles
    │       └──< user_team_scopes
    │
    ├──< teams
    │
    └── system_configs

process_instances (shadow record, mirror từ Camunda)
    ├──< instance_variables_history
    └──< instance_token_moves

incidents (shadow record)
    └──< incident_comments

external_tasks (shadow record)

audit_logs (append-only)

webhook_subscriptions
    └──< webhook_delivery_logs

alert_rules
    └──< alert_notifications

notification_channels
```

> **Ghi chú sơ đồ:** Các bảng có nhãn "shadow record" là bản ghi ánh xạ từ Camunda Engine sang Platform DB, dùng để bổ sung metadata, phân quyền, và audit mà Camunda không cung cấp sẵn.

---

## 3. Chi tiết từng bảng

### 3.1 Nhóm: Môi trường & Cấu hình hệ thống

---

#### `environments`

Quản lý các môi trường vận hành (UC-44). Đảm bảo cô lập dữ liệu giữa dev/staging/production.

| Cột              | Kiểu        | Ràng buộc             | Mô tả                                                                      |
| ----------------- | ------------ | ----------------------- | ---------------------------------------------------------------------------- |
| `id`            | UUID         | PK                      | Định danh môi trường                                                    |
| `name`          | VARCHAR(100) | NOT NULL, UNIQUE        | Tên môi trường (`dev`, `staging`, `production`)                    |
| `display_name`  | VARCHAR(255) | NOT NULL                | Tên hiển thị                                                              |
| `description`   | TEXT         |                         | Mô tả                                                                      |
| `is_production` | BOOLEAN      | NOT NULL, DEFAULT false | Đánh dấu là môi trường production (áp dụng cơ chế bảo vệ thêm) |
| `created_at`    | TIMESTAMPTZ  | NOT NULL                |                                                                              |
| `updated_at`    | TIMESTAMPTZ  | NOT NULL                |                                                                              |

---

#### `system_configs`

Lưu cấu hình hệ thống do Platform Admin thiết lập qua AdminUI (UC-41, UC-42, UC-43). Thiết kế dạng key-value có phân nhóm, hỗ trợ lịch sử version cấu hình.

| Cột               | Kiểu        | Ràng buộc             | Mô tả                                                                            |
| ------------------ | ------------ | ----------------------- | ---------------------------------------------------------------------------------- |
| `id`             | UUID         | PK                      |                                                                                    |
| `environment_id` | UUID         | FK → environments      | Cấu hình thuộc môi trường nào (NULL = toàn cục)                           |
| `config_group`   | VARCHAR(100) | NOT NULL                | Nhóm cấu hình (`infrastructure`, `engine`, `security`, `communication`) |
| `config_key`     | VARCHAR(255) | NOT NULL                | Khóa cấu hình                                                                   |
| `config_value`   | TEXT         | NOT NULL                | Giá trị (JSON string nếu cấu trúc phức tạp)                                 |
| `is_secret`      | BOOLEAN      | NOT NULL, DEFAULT false | Giá trị là bí mật (không log, mask trên UI)                                 |
| `version`        | INTEGER      | NOT NULL, DEFAULT 1     | Phiên bản, tăng dần mỗi lần cập nhật                                       |
| `previous_value` | TEXT         |                         | Giá trị trước đó (phục vụ rollback — UC-46)                               |
| `updated_by`     | UUID         | FK → users             | Admin thực hiện thay đổi                                                       |
| `created_at`     | TIMESTAMPTZ  | NOT NULL                |                                                                                    |
| `updated_at`     | TIMESTAMPTZ  | NOT NULL                |                                                                                    |

**Index:** `(environment_id, config_group, config_key)` — UNIQUE

---

### 3.2 Nhóm: Quản lý Process Definition

---

#### `teams`

Đại diện cho team/service đội nghiệp vụ, là đơn vị phân quyền cơ bản (UC-08, UC-50).

| Cột             | Kiểu        | Ràng buộc      | Mô tả                                         |
| ---------------- | ------------ | ---------------- | ----------------------------------------------- |
| `id`           | UUID         | PK               |                                                 |
| `name`         | VARCHAR(100) | NOT NULL, UNIQUE | Tên team (slug, dùng trong naming convention) |
| `display_name` | VARCHAR(255) | NOT NULL         |                                                 |
| `description`  | TEXT         |                  |                                                 |
| `created_at`   | TIMESTAMPTZ  | NOT NULL         |                                                 |
| `updated_at`   | TIMESTAMPTZ  | NOT NULL         |                                                 |
| `deleted_at`   | TIMESTAMPTZ  |                  | Soft delete                                     |

---

#### `process_definitions`

Metadata bổ sung cho mỗi process definition (UC-01 → UC-08, UC-12). Camunda lưu file BPMN và trạng thái engine; bảng này lưu thêm ownership, trạng thái platform, và metadata tìm kiếm.

| Cột                    | Kiểu        | Ràng buộc                  | Mô tả                                                                |
| ----------------------- | ------------ | ---------------------------- | ---------------------------------------------------------------------- |
| `id`                  | UUID         | PK                           |                                                                        |
| `environment_id`      | UUID         | FK → environments, NOT NULL | Thuộc môi trường nào                                              |
| `camunda_process_key` | VARCHAR(255) | NOT NULL                     | Process Key trên Camunda Engine (khớp với `processDefinitionKey`) |
| `name`                | VARCHAR(255) | NOT NULL                     | Tên hiển thị của process                                           |
| `description`         | TEXT         |                              | Mô tả nghiệp vụ                                                    |
| `owner_team_id`       | UUID         | FK → teams                  | Team chịu trách nhiệm chính (UC-08)                                |
| `status`              | VARCHAR(50)  | NOT NULL                     | `active` / `suspended` / `archived`                              |
| `latest_version`      | INTEGER      | NOT NULL, DEFAULT 1          | Version mới nhất đang active                                        |
| `created_by`          | UUID         | FK → users                  | Người deploy đầu tiên                                             |
| `created_at`          | TIMESTAMPTZ  | NOT NULL                     |                                                                        |
| `updated_at`          | TIMESTAMPTZ  | NOT NULL                     |                                                                        |
| `archived_at`         | TIMESTAMPTZ  |                              | Thời điểm archive (UC-07)                                           |
| `archived_by`         | UUID         | FK → users                  |                                                                        |
| `archived_reason`     | TEXT         |                              | Lý do archive                                                         |

**Index:** `(environment_id, camunda_process_key)` — UNIQUE (khi `archived_at` IS NULL)

---

#### `process_definition_versions`

Lịch sử từng version BPMN được deploy (UC-04, UC-09). Mỗi hàng tương ứng 1 lần deploy thành công.

| Cột                      | Kiểu        | Ràng buộc                         | Mô tả                                                                                      |
| ------------------------- | ------------ | ----------------------------------- | -------------------------------------------------------------------------------------------- |
| `id`                    | UUID         | PK                                  |                                                                                              |
| `process_definition_id` | UUID         | FK → process_definitions, NOT NULL |                                                                                              |
| `version_number`        | INTEGER      | NOT NULL                            | Số thứ tự version (1, 2, 3...)                                                            |
| `camunda_deployment_id` | VARCHAR(255) | NOT NULL                            | Deployment ID trên Camunda                                                                  |
| `camunda_definition_id` | VARCHAR(255) | NOT NULL                            | Definition ID cụ thể của version này trên Camunda                                       |
| `bpmn_content`          | TEXT         | NOT NULL                            | Nội dung file BPMN (lưu toàn văn để xem diff — UC-09)                                 |
| `bpmn_hash`             | VARCHAR(64)  | NOT NULL                            | SHA-256 của nội dung BPMN (phát hiện trùng lặp)                                        |
| `deploy_source`         | VARCHAR(50)  | NOT NULL                            | `manual` (AdminUI) / `cicd` (pipeline tự động)                                        |
| `migration_policy`      | VARCHAR(50)  |                                     | `keep_old` / `migrate` — chính sách với instance cũ khi deploy version mới (UC-04) |
| `deployed_by`           | UUID         | FK → users                         | Người/hệ thống thực hiện deploy                                                        |
| `deployed_at`           | TIMESTAMPTZ  | NOT NULL                            |                                                                                              |
| `change_summary`        | TEXT         |                                     | Mô tả tóm tắt thay đổi so với version trước                                         |

**Index:** `(process_definition_id, version_number)` — UNIQUE

---

#### `process_tags`

Tag phân loại cho process definition (UC-12), hỗ trợ tìm kiếm và lọc (UC-02).

| Cột                      | Kiểu        | Ràng buộc                         | Mô tả                                                     |
| ------------------------- | ------------ | ----------------------------------- | ----------------------------------------------------------- |
| `id`                    | UUID         | PK                                  |                                                             |
| `process_definition_id` | UUID         | FK → process_definitions, NOT NULL |                                                             |
| `tag`                   | VARCHAR(100) | NOT NULL                            | Giá trị tag (vd:`order`, `payment`, `notification`) |
| `created_by`            | UUID         | FK → users                         |                                                             |
| `created_at`            | TIMESTAMPTZ  | NOT NULL                            |                                                             |

**Index:** `(process_definition_id, tag)` — UNIQUE

---

### 3.3 Nhóm: Process Instance (Shadow Records)

---

#### `process_instances`

Bản ghi ánh xạ từ Camunda Engine, bổ sung thêm metadata platform không có trong engine: người tạo, service tạo, lý do huỷ, phạm vi quyền truy cập (UC-13 → UC-23).

| Cột                        | Kiểu        | Ràng buộc                         | Mô tả                                                                        |
| --------------------------- | ------------ | ----------------------------------- | ------------------------------------------------------------------------------ |
| `id`                      | UUID         | PK                                  |                                                                                |
| `environment_id`          | UUID         | FK → environments, NOT NULL        |                                                                                |
| `camunda_instance_id`     | VARCHAR(255) | NOT NULL, UNIQUE                    | Instance ID trên Camunda Engine                                               |
| `process_definition_id`   | UUID         | FK → process_definitions, NOT NULL |                                                                                |
| `process_version`         | INTEGER      | NOT NULL                            | Version BPMN đang chạy                                                       |
| `status`                  | VARCHAR(50)  | NOT NULL                            | `running` / `suspended` / `completed` / `terminated` / `incident`    |
| `started_by_type`         | VARCHAR(50)  | NOT NULL                            | `user` / `service` / `external_system`                                   |
| `started_by_user_id`      | UUID         | FK → users                         | Nếu khởi tạo thủ công qua AdminUI                                         |
| `started_by_service_id`   | UUID         | FK → services                      | Nếu khởi tạo từ service vệ tinh (UC-14)                                   |
| `started_by_external_key` | VARCHAR(255) |                                     | Nếu khởi tạo từ hệ thống ngoài (UC-67), lưu API key reference          |
| `business_key`            | VARCHAR(255) |                                     | Khoá nghiệp vụ do caller cung cấp (dùng để tra cứu, không bắt buộc) |
| `initial_variables`       | JSONB        |                                     | Snapshot biến khởi tạo (phục vụ audit)                                    |
| `start_time`              | TIMESTAMPTZ  | NOT NULL                            |                                                                                |
| `end_time`                | TIMESTAMPTZ  |                                     | Thời điểm kết thúc (completed/terminated)                                 |
| `terminate_reason`        | TEXT         |                                     | Lý do huỷ (bắt buộc nhập khi UC-19)                                       |
| `terminated_by`           | UUID         | FK → users                         |                                                                                |
| `created_at`              | TIMESTAMPTZ  | NOT NULL                            |                                                                                |
| `updated_at`              | TIMESTAMPTZ  | NOT NULL                            |                                                                                |

**Index:** `(environment_id, status)`, `(process_definition_id, status)`, `(business_key)`, `(started_by_service_id)`

---

#### `instance_variables_history`

Lịch sử thay đổi biến của instance khi bị can thiệp thủ công (UC-21). Camunda lưu biến hiện tại; bảng này lưu lịch sử thay đổi thủ công để audit.

| Cột                    | Kiểu        | Ràng buộc                       | Mô tả                                 |
| ----------------------- | ------------ | --------------------------------- | --------------------------------------- |
| `id`                  | UUID         | PK                                |                                         |
| `process_instance_id` | UUID         | FK → process_instances, NOT NULL |                                         |
| `variable_name`       | VARCHAR(255) | NOT NULL                          | Tên biến được thay đổi           |
| `old_value`           | JSONB        |                                   | Giá trị trước khi thay đổi        |
| `new_value`           | JSONB        | NOT NULL                          | Giá trị mới                          |
| `change_reason`       | TEXT         | NOT NULL                          | Lý do thay đổi (bắt buộc — UC-21) |
| `changed_by`          | UUID         | FK → users, NOT NULL             |                                         |
| `changed_at`          | TIMESTAMPTZ  | NOT NULL                          |                                         |

---

#### `instance_token_moves`

Lịch sử di chuyển token thủ công (UC-22) — use case rủi ro cao nhất, cần audit đầy đủ.

| Cột                     | Kiểu        | Ràng buộc                       | Mô tả                                                                |
| ------------------------ | ------------ | --------------------------------- | ---------------------------------------------------------------------- |
| `id`                   | UUID         | PK                                |                                                                        |
| `process_instance_id`  | UUID         | FK → process_instances, NOT NULL |                                                                        |
| `from_activity_id`     | VARCHAR(255) | NOT NULL                          | Activity ID nguồn (trong BPMN)                                        |
| `from_activity_name`   | VARCHAR(255) |                                   | Tên activity nguồn                                                   |
| `to_activity_id`       | VARCHAR(255) | NOT NULL                          | Activity ID đích                                                     |
| `to_activity_name`     | VARCHAR(255) |                                   |                                                                        |
| `move_reason`          | TEXT         | NOT NULL                          | Lý do bắt buộc nhập                                                |
| `moved_by`             | UUID         | FK → users, NOT NULL             |                                                                        |
| `moved_at`             | TIMESTAMPTZ  | NOT NULL                          |                                                                        |
| `camunda_operation_id` | VARCHAR(255) |                                   | ID của Modification Operation trên Camunda (để tra lại nếu cần) |

---

### 3.4 Nhóm: Task & Incident

---

#### `external_tasks`

Shadow record cho External Task/Job của Camunda (UC-24, UC-32). Bổ sung thêm thông tin phân quyền và thống kê mà Camunda history không tổng hợp sẵn.

| Cột                       | Kiểu        | Ràng buộc             | Mô tả                                                                        |
| -------------------------- | ------------ | ----------------------- | ------------------------------------------------------------------------------ |
| `id`                     | UUID         | PK                      |                                                                                |
| `camunda_task_id`        | VARCHAR(255) | NOT NULL, UNIQUE        | External Task ID trên Camunda                                                 |
| `process_instance_id`    | UUID         | FK → process_instances |                                                                                |
| `topic_id`               | UUID         | FK → topics            |                                                                                |
| `activity_id`            | VARCHAR(255) | NOT NULL                | Activity ID trong BPMN                                                         |
| `activity_name`          | VARCHAR(255) |                         |                                                                                |
| `status`                 | VARCHAR(50)  | NOT NULL                | `pending` / `locked` / `completed` / `failed`                          |
| `locked_by_service_id`   | UUID         | FK → services          | Service đang giữ lock                                                        |
| `lock_expiry_time`       | TIMESTAMPTZ  |                         | Thời điểm lock hết hạn (UC-31)                                            |
| `worker_instance_id`     | VARCHAR(255) |                         | ID của worker instance cụ thể đang xử lý                                 |
| `retry_count`            | INTEGER      | NOT NULL, DEFAULT 0     | Số lần đã thử                                                             |
| `retry_remaining`        | INTEGER      |                         | Số lần retry còn lại                                                       |
| `error_message`          | TEXT         |                         | Thông báo lỗi gần nhất (nếu failed)                                      |
| `error_details`          | TEXT         |                         | Stack trace hoặc chi tiết lỗi                                               |
| `completed_at`           | TIMESTAMPTZ  |                         |                                                                                |
| `processing_duration_ms` | INTEGER      |                         | Thời gian xử lý thực tế (ms)                                              |
| `created_at`             | TIMESTAMPTZ  | NOT NULL                |                                                                                |
| `updated_at`             | TIMESTAMPTZ  | NOT NULL                |                                                                                |
| status                     | VARCHAR(50)  | NOT NULL                | `pending` / `locked` / `completed` / `failed` / `bpmn_error_thrown`  |
| error_code                 | VARCHAR(100) |                         | Mã lỗi nghiệp vụ (BPMN Error) khi service gọi `throwBpmnError` — UC-63 |

**Index:** `(topic_id, status)`, `(process_instance_id)`, `(locked_by_service_id, status)`

---

#### `incidents`

Shadow record cho Incident của Camunda (UC-25 → UC-29), bổ sung thêm ghi chú xử lý, lịch sử retry, và người phụ trách.

| Cột                    | Kiểu        | Ràng buộc             | Mô tả                                                     |
| ----------------------- | ------------ | ----------------------- | ----------------------------------------------------------- |
| `id`                  | UUID         | PK                      |                                                             |
| `camunda_incident_id` | VARCHAR(255) | NOT NULL, UNIQUE        | Incident ID trên Camunda                                   |
| `process_instance_id` | UUID         | FK → process_instances |                                                             |
| `external_task_id`    | UUID         | FK → external_tasks    |                                                             |
| `topic_id`            | UUID         | FK → topics            |                                                             |
| `incident_type`       | VARCHAR(100) | NOT NULL                | Loại incident (`failedExternalTask`, `failedJob`, ...) |
| `incident_message`    | TEXT         |                         | Thông báo lỗi                                            |
| `status`              | VARCHAR(50)  | NOT NULL                | `open` / `resolved`                                     |
| `retry_attempts`      | INTEGER      | NOT NULL, DEFAULT 0     | Số lần đã retry thủ công (UC-27, UC-28)               |
| `last_retry_at`       | TIMESTAMPTZ  |                         |                                                             |
| `resolved_at`         | TIMESTAMPTZ  |                         |                                                             |
| `resolved_by`         | UUID         | FK → users             |                                                             |
| `resolution_note`     | TEXT         |                         | Ghi chú khi resolve thủ công (UC-29)                     |
| `created_at`          | TIMESTAMPTZ  | NOT NULL                |                                                             |
| `updated_at`          | TIMESTAMPTZ  | NOT NULL                |                                                             |

**Index:** `(process_instance_id, status)`, `(topic_id, status)`, `(status, created_at)`

---

#### `incident_comments`

Ghi chú trao đổi trong quá trình xử lý incident (UC-26, UC-29).

| Cột             | Kiểu       | Ràng buộc               | Mô tả            |
| ---------------- | ----------- | ------------------------- | ------------------ |
| `id`           | UUID        | PK                        |                    |
| `incident_id`  | UUID        | FK → incidents, NOT NULL |                    |
| `comment`      | TEXT        | NOT NULL                  | Nội dung ghi chú |
| `commented_by` | UUID        | FK → users, NOT NULL     |                    |
| `created_at`   | TIMESTAMPTZ | NOT NULL                  |                    |

---

### 3.5 Nhóm: Quản lý Topic

---

#### `topics`

Định nghĩa các External Task Topic đã được khai báo trên platform (UC-30, UC-31, UC-35).

| Cột               | Kiểu        | Ràng buộc                  | Mô tả                                   |
| ------------------ | ------------ | ---------------------------- | ----------------------------------------- |
| `id`             | UUID         | PK                           |                                           |
| `environment_id` | UUID         | FK → environments, NOT NULL |                                           |
| `name`           | VARCHAR(255) | NOT NULL                     | Tên topic (vd:`payment.charge`)        |
| `description`    | TEXT         |                              | Mô tả mục đích của topic            |
| `owner_team_id`  | UUID         | FK → teams                  | Team sở hữu, chịu trách nhiệm chính |
| `created_at`     | TIMESTAMPTZ  | NOT NULL                     |                                           |
| `updated_at`     | TIMESTAMPTZ  | NOT NULL                     |                                           |

**Index:** `(environment_id, name)` — UNIQUE

---

#### `topic_configs`

Cấu hình retry và timeout cho từng topic (UC-30, UC-31).

| Cột                          | Kiểu        | Ràng buộc                    | Mô tả                                            |
| ----------------------------- | ------------ | ------------------------------ | -------------------------------------------------- |
| `id`                        | UUID         | PK                             |                                                    |
| `topic_id`                  | UUID         | FK → topics, NOT NULL, UNIQUE |                                                    |
| `lock_timeout_ms`           | INTEGER      | NOT NULL, DEFAULT 300000       | Thời gian lock tối đa của 1 task (ms) — UC-31 |
| `retry_max_count`           | INTEGER      | NOT NULL, DEFAULT 3            | Số lần retry tối đa — UC-30                   |
| `retry_backoff_strategy`    | VARCHAR(50)  | NOT NULL, DEFAULT 'fixed'      | `fixed` / `exponential`                        |
| `retry_initial_interval_ms` | INTEGER      | NOT NULL, DEFAULT 5000         | Khoảng thời gian chờ lần retry đầu           |
| `retry_backoff_multiplier`  | DECIMAL(4,2) | DEFAULT 2.0                    | Hệ số nhân cho exponential backoff              |
| `retry_max_interval_ms`     | INTEGER      |                                | Giới hạn khoảng thời gian backoff tối đa     |
| `updated_by`                | UUID         | FK → users                    |                                                    |
| `updated_at`                | TIMESTAMPTZ  | NOT NULL                       |                                                    |

---

### 3.6 Nhóm: Service vệ tinh & Tích hợp

---

#### `services`

Đăng ký service vệ tinh được phép tích hợp vào platform (UC-33, UC-36, UC-37).

| Cột                     | Kiểu         | Ràng buộc                      | Mô tả                                                      |
| ------------------------ | ------------- | -------------------------------- | ------------------------------------------------------------ |
| `id`                   | UUID          | PK                               |                                                              |
| `environment_id`       | UUID          | FK → environments, NOT NULL     |                                                              |
| `name`                 | VARCHAR(255)  | NOT NULL                         | Tên service (slug)                                          |
| `display_name`         | VARCHAR(255)  | NOT NULL                         |                                                              |
| `description`          | TEXT          |                                  |                                                              |
| `owner_team_id`        | UUID          | FK → teams                      |                                                              |
| `status`               | VARCHAR(50)   | NOT NULL, DEFAULT 'inactive'     | `inactive` / `active` / `suspended`                    |
| `communication_mode`   | VARCHAR(50)   | NOT NULL, DEFAULT 'rest_polling' | `rest_polling` / `kafka` (UC-38)                         |
| `kafka_command_topic`  | VARCHAR(255)  |                                  | Tên Kafka topic để platform gửi lệnh (nếu dùng Kafka) |
| `kafka_result_topic`   | VARCHAR(255)  |                                  | Tên Kafka topic để service trả kết quả                 |
| `max_concurrent_tasks` | INTEGER       |                                  | Giới hạn số task xử lý đồng thời (UC-40)             |
| `max_tasks_per_second` | DECIMAL(10,2) |                                  | Giới hạn throughput (UC-40)                                |
| `last_heartbeat_at`    | TIMESTAMPTZ   |                                  | Thời điểm heartbeat gần nhất (UC-64)                    |
| `connection_status`    | VARCHAR(50)   | NOT NULL, DEFAULT 'offline'      | `online` / `offline` (cập nhật dựa vào heartbeat)    |
| `created_by`           | UUID          | FK → users                      |                                                              |
| `created_at`           | TIMESTAMPTZ   | NOT NULL                         |                                                              |
| `updated_at`           | TIMESTAMPTZ   | NOT NULL                         |                                                              |
| `deleted_at`           | TIMESTAMPTZ   |                                  | Soft delete                                                  |

**Index:** `(environment_id, name)` — UNIQUE (khi `deleted_at` IS NULL)

---

#### `service_credentials`

Thông tin xác thực (API key / OAuth2 credential) của service vệ tinh (UC-34).

| Cột                   | Kiểu        | Ràng buộc                | Mô tả                                            |
| ---------------------- | ------------ | -------------------------- | -------------------------------------------------- |
| `id`                 | UUID         | PK                         |                                                    |
| `service_id`         | UUID         | FK → services, NOT NULL   |                                                    |
| `credential_type`    | VARCHAR(50)  | NOT NULL                   | `api_key` / `oauth2_client`                    |
| `client_id`          | VARCHAR(255) | NOT NULL                   | ID công khai (dùng để tra cứu khi xác thực) |
| `client_secret_hash` | VARCHAR(255) | NOT NULL                   | Bcrypt hash của secret (không lưu secret thô)  |
| `status`             | VARCHAR(50)  | NOT NULL, DEFAULT 'active' | `active` / `revoked`                           |
| `issued_at`          | TIMESTAMPTZ  | NOT NULL                   |                                                    |
| `revoked_at`         | TIMESTAMPTZ  |                            |                                                    |
| `revoked_by`         | UUID         | FK → users                |                                                    |
| `last_used_at`       | TIMESTAMPTZ  |                            | Thời điểm sử dụng gần nhất                  |
| `expires_at`         | TIMESTAMPTZ  |                            | Nếu credential có thời hạn                     |

**Index:** `(client_id)` — UNIQUE, `(service_id, status)`

> **Ghi chú bảo mật:** Secret chỉ hiển thị **1 lần** ngay sau khi sinh ra (UC-34). Hệ thống chỉ lưu hash, không thể giải mã ngược.

---

#### `service_topic_permissions`

Danh sách topic mà từng service được phép xử lý (UC-35). Kiểm soát truy cập cấp topic.

| Cột           | Kiểu       | Ràng buộc              | Mô tả                |
| -------------- | ----------- | ------------------------ | ---------------------- |
| `id`         | UUID        | PK                       |                        |
| `service_id` | UUID        | FK → services, NOT NULL |                        |
| `topic_id`   | UUID        | FK → topics, NOT NULL   |                        |
| `granted_by` | UUID        | FK → users, NOT NULL    |                        |
| `granted_at` | TIMESTAMPTZ | NOT NULL                 |                        |
| `revoked_at` | TIMESTAMPTZ |                          | Null = còn hiệu lực |

**Index:** `(service_id, topic_id)` — UNIQUE

---

#### `service_process_permissions`

Khắc phục lỗ hổng đã ghi nhận ở Phần 1: trước đây không có bảng riêng xác định service nào được phép **khởi tạo** process nào (UC-14), phải suy luận tạm qua topic permission.

| Cột                      | Kiểu       | Ràng buộc                         | Mô tả                |
| ------------------------- | ----------- | ----------------------------------- | ---------------------- |
| `id`                    | UUID        | PK                                  |                        |
| `service_id`            | UUID        | FK → services, NOT NULL            |                        |
| `process_definition_id` | UUID        | FK → process_definitions, NOT NULL |                        |
| `granted_by`            | UUID        | FK → users, NOT NULL               |                        |
| `granted_at`            | TIMESTAMPTZ | NOT NULL                            |                        |
| `revoked_at`            | TIMESTAMPTZ |                                     | Null = còn hiệu lực |

**Index:** `(service_id, process_definition_id)` — UNIQUE (khi `revoked_at` IS NULL)

---

### 3.7 Nhóm: User & Phân quyền

---

#### `users`

Tài khoản người dùng có quyền truy cập AdminUI (UC-48, UC-52).

| Cột                   | Kiểu        | Ràng buộc                | Mô tả                                         |
| ---------------------- | ------------ | -------------------------- | ----------------------------------------------- |
| `id`                 | UUID         | PK                         |                                                 |
| `email`              | VARCHAR(255) | NOT NULL, UNIQUE           |                                                 |
| `display_name`       | VARCHAR(255) | NOT NULL                   |                                                 |
| `auth_type`          | VARCHAR(50)  | NOT NULL                   | `local` / `sso` (UC-52)                     |
| `sso_subject`        | VARCHAR(255) |                            | Subject claim từ SSO provider (nếu dùng SSO) |
| `password_hash`      | VARCHAR(255) |                            | Chỉ dùng khi `auth_type = local`            |
| `status`             | VARCHAR(50)  | NOT NULL, DEFAULT 'active' | `active` / `disabled`                       |
| `last_login_at`      | TIMESTAMPTZ  |                            |                                                 |
| `failed_login_count` | INTEGER      | NOT NULL, DEFAULT 0        | Đếm lần đăng nhập sai (UC-43)             |
| `locked_until`       | TIMESTAMPTZ  |                            | Khoá tài khoản tạm thời sau N lần sai     |
| `created_by`         | UUID         | FK → users                |                                                 |
| `created_at`         | TIMESTAMPTZ  | NOT NULL                   |                                                 |
| `updated_at`         | TIMESTAMPTZ  | NOT NULL                   |                                                 |
| `deleted_at`         | TIMESTAMPTZ  |                            | Soft delete                                     |

---

#### `roles`

Định nghĩa các vai trò hệ thống (UC-49). Dữ liệu tĩnh, được seed khi khởi tạo hệ thống.

| Cột               | Kiểu        | Ràng buộc            | Mô tả                                                            |
| ------------------ | ------------ | ---------------------- | ------------------------------------------------------------------ |
| `id`             | UUID         | PK                     |                                                                    |
| `name`           | VARCHAR(100) | NOT NULL, UNIQUE       | `platform_admin` / `process_owner` / `operator` / `viewer` |
| `display_name`   | VARCHAR(255) | NOT NULL               |                                                                    |
| `description`    | TEXT         |                        |                                                                    |
| `is_system_role` | BOOLEAN      | NOT NULL, DEFAULT true | Vai trò hệ thống, không được xoá                           |

---

#### `user_roles`

Gán vai trò cho user (UC-49).

| Cột           | Kiểu       | Ràng buộc           | Mô tả                |
| -------------- | ----------- | --------------------- | ---------------------- |
| `id`         | UUID        | PK                    |                        |
| `user_id`    | UUID        | FK → users, NOT NULL |                        |
| `role_id`    | UUID        | FK → roles, NOT NULL |                        |
| `granted_by` | UUID        | FK → users, NOT NULL |                        |
| `granted_at` | TIMESTAMPTZ | NOT NULL              |                        |
| `revoked_at` | TIMESTAMPTZ |                       | Null = còn hiệu lực |

**Index:** `(user_id, role_id)` — UNIQUE (khi `revoked_at` IS NULL)

---

#### `user_team_scopes`

Giới hạn phạm vi user chỉ được thao tác trên team/scope cụ thể (UC-50).

| Cột           | Kiểu       | Ràng buộc           | Mô tả |
| -------------- | ----------- | --------------------- | ------- |
| `id`         | UUID        | PK                    |         |
| `user_id`    | UUID        | FK → users, NOT NULL |         |
| `team_id`    | UUID        | FK → teams, NOT NULL |         |
| `granted_by` | UUID        | FK → users, NOT NULL |         |
| `granted_at` | TIMESTAMPTZ | NOT NULL              |         |
| `revoked_at` | TIMESTAMPTZ |                       |         |

**Index:** `(user_id, team_id)` — UNIQUE (khi `revoked_at` IS NULL)

---

### 3.8 Nhóm: Audit Log

---

#### `audit_logs`

Bảng append-only ghi lại mọi hành động quản trị quan trọng (UC-20, UC-51). Không có UPDATE hay DELETE trên bảng này.

| Cột                 | Kiểu        | Ràng buộc        | Mô tả                                                                                                         |
| -------------------- | ------------ | ------------------ | --------------------------------------------------------------------------------------------------------------- |
| `id`               | UUID         | PK                 |                                                                                                                 |
| `environment_id`   | UUID         | FK → environments |                                                                                                                 |
| `actor_type`       | VARCHAR(50)  | NOT NULL           | `user` / `service` / `system`                                                                             |
| `actor_user_id`    | UUID         | FK → users        | Nếu là user thao tác                                                                                         |
| `actor_service_id` | UUID         | FK → services     | Nếu là service (qua SDK)                                                                                      |
| `action`           | VARCHAR(255) | NOT NULL           | Mã hành động (`process.deploy`, `instance.terminate`, `variable.update`, `token.move`, ...)         |
| `resource_type`    | VARCHAR(100) | NOT NULL           | Loại đối tượng bị tác động (`process_definition`, `process_instance`, `incident`, `user`, ...) |
| `resource_id`      | VARCHAR(255) | NOT NULL           | ID của đối tượng                                                                                           |
| `resource_name`    | VARCHAR(255) |                    | Tên đối tượng tại thời điểm thao tác                                                                  |
| `before_state`     | JSONB        |                    | Snapshot trạng thái trước (với thao tác thay đổi)                                                       |
| `after_state`      | JSONB        |                    | Snapshot trạng thái sau                                                                                       |
| `reason`           | TEXT         |                    | Lý do (bắt buộc với các thao tác rủi ro cao)                                                             |
| `ip_address`       | VARCHAR(45)  |                    | IP của actor                                                                                                   |
| `user_agent`       | TEXT         |                    | User agent (nếu từ trình duyệt)                                                                             |
| `request_id`       | VARCHAR(255) |                    | Correlation ID của request                                                                                     |
| `created_at`       | TIMESTAMPTZ  | NOT NULL           | Thời điểm hành động                                                                                       |

**Index:** `(actor_user_id, created_at)`, `(resource_type, resource_id)`, `(action, created_at)`, `(environment_id, created_at)`

> **Quan trọng:** Không bao giờ DELETE hay UPDATE dữ liệu trong bảng này. Nếu cần lưu trữ lâu dài, dùng archival (chuyển sang cold storage) thay vì xoá.

---

### 3.9 Nhóm: Monitoring & Alert

---

#### `alert_rules`

Quy tắc cảnh báo tự động (UC-56).

| Cột                          | Kiểu         | Ràng buộc                           | Mô tả                                                                                                 |
| ----------------------------- | ------------- | ------------------------------------- | ------------------------------------------------------------------------------------------------------- |
| `id`                        | UUID          | PK                                    |                                                                                                         |
| `environment_id`            | UUID          | FK → environments                    |                                                                                                         |
| `name`                      | VARCHAR(255)  | NOT NULL                              | Tên rule                                                                                               |
| `description`               | TEXT          |                                       |                                                                                                         |
| `metric_type`               | VARCHAR(100)  | NOT NULL                              | Loại chỉ số (`incident_count`, `instance_duration`, `task_pending_count`, `service_offline`) |
| `condition_operator`        | VARCHAR(20)   | NOT NULL                              | `gt` / `lt` / `gte` / `lte` / `eq`                                                            |
| `threshold_value`           | DECIMAL(15,4) | NOT NULL                              | Ngưỡng                                                                                                |
| `evaluation_window_minutes` | INTEGER       |                                       | Cửa sổ thời gian tính toán (phút)                                                                 |
| `scope_process_id`          | UUID          | FK → process_definitions             | Giới hạn theo process (null = toàn bộ)                                                              |
| `scope_service_id`          | UUID          | FK → services                        | Giới hạn theo service                                                                                 |
| `scope_topic_id`            | UUID          | FK → topics                          | Giới hạn theo topic                                                                                   |
| `notification_channel_id`   | UUID          | FK → notification_channels, NOT NULL | Kênh gửi cảnh báo                                                                                   |
| `is_enabled`                | BOOLEAN       | NOT NULL, DEFAULT true                |                                                                                                         |
| `cooldown_minutes`          | INTEGER       | NOT NULL, DEFAULT 30                  | Thời gian chờ tối thiểu giữa 2 lần alert liên tiếp                                              |
| `created_by`                | UUID          | FK → users                           |                                                                                                         |
| `created_at`                | TIMESTAMPTZ   | NOT NULL                              |                                                                                                         |
| `updated_at`                | TIMESTAMPTZ   | NOT NULL                              |                                                                                                         |

---

#### `alert_notifications`

Lịch sử các lần alert được kích hoạt (UC-56).

| Cột                | Kiểu         | Ràng buộc                 | Mô tả                                |
| ------------------- | ------------- | --------------------------- | -------------------------------------- |
| `id`              | UUID          | PK                          |                                        |
| `alert_rule_id`   | UUID          | FK → alert_rules, NOT NULL |                                        |
| `triggered_value` | DECIMAL(15,4) | NOT NULL                    | Giá trị thực tế lúc alert         |
| `delivery_status` | VARCHAR(50)   | NOT NULL                    | `sent` / `failed` / `suppressed` |
| `delivery_error`  | TEXT          |                             | Lỗi nếu gửi thất bại              |
| `triggered_at`    | TIMESTAMPTZ   | NOT NULL                    |                                        |

---

#### `notification_channels`

Cấu hình kênh nhận thông báo (UC-57).

| Cột             | Kiểu        | Ràng buộc            | Mô tả                                                            |
| ---------------- | ------------ | ---------------------- | ------------------------------------------------------------------ |
| `id`           | UUID         | PK                     |                                                                    |
| `name`         | VARCHAR(255) | NOT NULL               | Tên kênh                                                         |
| `channel_type` | VARCHAR(50)  | NOT NULL               | `email` / `slack` / `webhook` / `pagerduty`                |
| `config`       | JSONB        | NOT NULL               | Cấu hình kênh (webhook URL, email recipients, Slack channel...) |
| `is_enabled`   | BOOLEAN      | NOT NULL, DEFAULT true |                                                                    |
| `created_by`   | UUID         | FK → users            |                                                                    |
| `created_at`   | TIMESTAMPTZ  | NOT NULL               |                                                                    |
| `updated_at`   | TIMESTAMPTZ  | NOT NULL               |                                                                    |

---

### 3.10 Nhóm: Tích hợp hệ thống ngoài

---

#### `webhook_subscriptions`

Đăng ký webhook để nhận sự kiện từ platform (UC-68).

| Cột                   | Kiểu        | Ràng buộc            | Mô tả                                                                                              |
| ---------------------- | ------------ | ---------------------- | ---------------------------------------------------------------------------------------------------- |
| `id`                 | UUID         | PK                     |                                                                                                      |
| `environment_id`     | UUID         | FK → environments     |                                                                                                      |
| `name`               | VARCHAR(255) | NOT NULL               | Tên webhook                                                                                         |
| `target_url`         | TEXT         | NOT NULL               | URL endpoint của hệ thống ngoài                                                                  |
| `secret_hash`        | VARCHAR(255) |                        | Hash của shared secret để ký payload (HMAC)                                                      |
| `subscribed_events`  | JSONB        | NOT NULL               | Danh sách sự kiện đăng ký:`["instance.completed", "instance.terminated", "incident.opened"]` |
| `scope_process_ids`  | JSONB        |                        | Giới hạn theo process cụ thể (null = tất cả)                                                   |
| `is_enabled`         | BOOLEAN      | NOT NULL, DEFAULT true |                                                                                                      |
| `retry_max_attempts` | INTEGER      | NOT NULL, DEFAULT 3    |                                                                                                      |
| `retry_backoff_ms`   | INTEGER      | NOT NULL, DEFAULT 5000 |                                                                                                      |
| `created_by`         | UUID         | FK → users            |                                                                                                      |
| `created_at`         | TIMESTAMPTZ  | NOT NULL               |                                                                                                      |
| `updated_at`         | TIMESTAMPTZ  | NOT NULL               |                                                                                                      |

---

#### `webhook_delivery_logs`

Lịch sử gửi webhook (UC-68), phục vụ debug và retry.

| Cột                        | Kiểu        | Ràng buộc                           | Mô tả                                  |
| --------------------------- | ------------ | ------------------------------------- | ---------------------------------------- |
| `id`                      | UUID         | PK                                    |                                          |
| `webhook_subscription_id` | UUID         | FK → webhook_subscriptions, NOT NULL |                                          |
| `event_type`              | VARCHAR(100) | NOT NULL                              | Loại sự kiện đã gửi                |
| `event_payload`           | JSONB        | NOT NULL                              | Payload thực tế đã gửi              |
| `http_status_code`        | INTEGER      |                                       | HTTP status nhận được                |
| `response_body`           | TEXT         |                                       | Response body (giới hạn kích thước) |
| `attempt_number`          | INTEGER      | NOT NULL, DEFAULT 1                   | Lần thử thứ mấy                      |
| `is_success`              | BOOLEAN      | NOT NULL                              |                                          |
| `error_message`           | TEXT         |                                       |                                          |
| `sent_at`                 | TIMESTAMPTZ  | NOT NULL                              |                                          |

**Index:** `(webhook_subscription_id, sent_at)`, `(is_success, sent_at)`

---

### 3.11 Nhóm: Xử lý bất đồng bộ

#### `background_jobs`

Dùng chung cho mọi thao tác xử lý bất đồng bộ: bulk retry (UC-28), migrate instance (UC-10), restore config (UC-46), export báo cáo (UC-58).

| Cột              | Kiểu       | Ràng buộc                  | Mô tả                                                                        |
| ----------------- | ----------- | ---------------------------- | ------------------------------------------------------------------------------ |
| `id`            | UUID        | PK                           |                                                                                |
| `job_type`      | VARCHAR(50) | NOT NULL                     | `bulk_retry` / `instance_migrate` / `config_restore` / `report_export` |
| `status`        | VARCHAR(50) | NOT NULL, DEFAULT `queued` | `queued` / `running` / `completed` / `failed`                          |
| `payload`       | JSONB       | NOT NULL                     | Tham số đầu vào của job                                                   |
| `result`        | JSONB       |                              | Kết quả tổng hợp khi hoàn tất                                            |
| `error_message` | TEXT        |                              |                                                                                |
| `created_by`    | UUID        | FK → users                  |                                                                                |
| `created_at`    | TIMESTAMPTZ | NOT NULL                     |                                                                                |
| `started_at`    | TIMESTAMPTZ |                              |                                                                                |
| `completed_at`  | TIMESTAMPTZ |                              |                                                                                |

**Index:** `(job_type, status)`, `(created_by, created_at)`

---

## 4. Dữ liệu tham chiếu (Reference Data / Seed Data)

### 4.1 Vai trò mặc định (`roles`)

| name               | display_name   | Mô tả                                                  |
| ------------------ | -------------- | -------------------------------------------------------- |
| `platform_admin` | Platform Admin | Toàn quyền trên platform                              |
| `process_owner`  | Process Owner  | Quản lý process thuộc scope sở hữu                  |
| `operator`       | Operator       | Vận hành: xem, retry incident, suspend/resume instance |
| `viewer`         | Viewer         | Chỉ đọc                                               |

### 4.2 Action codes cho `audit_logs.action` (tham khảo)

| Nhóm              | Action codes                                                                                                                                                       |
| ------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Process Definition | `process.deploy`, `process.suspend`, `process.activate`, `process.archive`, `process.tag_update`, `process.owner_change`                               |
| Process Instance   | `instance.start`, `instance.suspend`, `instance.resume`, `instance.terminate`, `instance.variable_update`, `instance.token_move`, `instance.migrate` |
| Incident           | `incident.retry`, `incident.bulk_retry`, `incident.resolve`                                                                                                  |
| Service            | `service.register`, `service.credential_issue`, `service.credential_revoke`, `service.topic_grant`, `service.topic_revoke`                               |
| User & Access      | `user.create`, `user.disable`, `user.role_grant`, `user.role_revoke`, `user.scope_grant`, `user.scope_revoke`                                          |
| System Config      | `config.update`, `config.restore`                                                                                                                              |

---

## 5. Các quyết định thiết kế cần thảo luận thêm

| Vấn đề                                 | Phương án hiện tại                                                                               | Ghi chú                                                                                          |
| ----------------------------------------- | ----------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------- |
| **Lưu nội dung BPMN**             | Lưu toàn văn trong `process_definition_versions.bpmn_content`                                    | Có thể chuyển sang object storage (S3/MinIO) nếu file lớn; lúc đó cột này lưu URL/path |
| **Biến instance**                  | Không shadow toàn bộ biến Camunda (tốn DB) — chỉ ghi lịch sử biến bị thay đổi thủ công | Nếu cần snapshot biến đầy đủ cho audit thì cần bổ sung bảng riêng                     |
| **Phân trang lịch sử**           | Chưa định nghĩa chính sách retention cho `audit_logs`, `webhook_delivery_logs`              | Cần xác định: lưu bao nhiêu tháng trực tiếp, sau đó archive sang đâu                 |
| **Multi-tenancy**                   | Hiện dùng `environment_id` để cô lập môi trường                                            | Nếu cần cô lập tổ chức (tenant khác nhau), cần thêm tầng `tenant_id`                  |
| **Shadow record vs real-time sync** | Các bảng shadow (instance, task, incident) cần cơ chế đồng bộ từ Camunda                     | Có thể dùng Camunda History Event Handler hoặc polling; cần thiết kế riêng                |

---

## 6. Checklist schema review

- [ ] Tất cả FK đã có index tương ứng
- [ ] Tất cả bảng có `created_at`, `updated_at`
- [ ] Bảng cần soft delete đã có `deleted_at`
- [ ] Bảng `audit_logs` đã được đánh dấu append-only trong documentation cho dev team
- [ ] `service_credentials.client_secret_hash` — xác nhận không lưu raw secret ở bất kỳ đâu
- [ ] Cột `config_value` trong `system_configs` cần encryption at rest nếu `is_secret = true`
- [ ] Review JSONB columns: `initial_variables`, `before_state`, `after_state` — cần giới hạn kích thước tối đa
- [ ] Chính sách index cho các bảng lớn (`audit_logs`, `external_tasks`, `webhook_delivery_logs`) cần review với DBA trước khi production
