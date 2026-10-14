
# Inbound Webhook — Thiết kế tính năng

> Tài liệu thiết kế tính năng **Inbound Webhook** cho Workflow Platform, phục vụ tích hợp với các hệ thống bên thứ ba (PayOS, Stripe, ...) để tự động trigger workflow khi có sự kiện từ bên ngoài.

---

## Mục lục

1. [Tổng quan](#1-tổng-quan)
2. [Phân biệt Inbound vs Outbound Webhook](#2-phân-biệt-inbound-vs-outbound-webhook)
3. [Kiến trúc tổng thể](#3-kiến-trúc-tổng-thể)
4. [Giao diện cấu hình](#4-giao-diện-cấu-hình)
5. [Luồng hoạt động runtime](#5-luồng-hoạt-động-runtime)
6. [Database schema](#6-database-schema)
7. [Backend structure](#7-backend-structure)
8. [Bảo mật](#8-bảo-mật)
9. [Ví dụ flow với PayOS](#9-ví-dụ-flow-với-payos)
10. [Tổng kết &amp; checklist](#10-tổng-kết--checklist)

---

## 1. Tổng quan

### Mục tiêu

Cho phép người dùng (admin) cấu hình một **điểm nhận webhook** trên UI, sao chép URL công khai + secret key và dán vào dashboard của bên thứ ba (PayOS, Stripe, Shopee, ...). Khi bên thứ ba có sự kiện (thanh toán thành công, thất bại, hủy), họ gửi HTTP POST tới URL đó. Platform sẽ:

1. Xác thực request (signature + path secret).
2. Chống trùng lặp (idempotency).
3. Map payload của đối tác → variables của workflow.
4. Trigger hành động (start process instance / correlate message / broadcast signal).
5. Ghi log toàn bộ event để trace.
6. Trả về `200 OK` cho đối tác.

### Use case chính

- PayOS báo thanh toán thành công → tự động start process `payment-confirmation`.
- Stripe báo subscription renew → correlate message vào process đang chờ.
- Shopee báo đơn hàng mới → start process `order-fulfillment`.

### Điểm khác biệt so với module notification hiện có

Module `notification` hiện tại là **outbound webhook** — Platform gọi ra ngoài. Tính năng này là **inbound webhook** — bên ngoài gọi vào Platform. Hai feature hoàn toàn độc lập.

---

## 2. Phân biệt Inbound vs Outbound Webhook

| Tiêu chí                      | Outbound Webhook (đã có)   | Inbound Webhook (tính năng mới)              |
| ------------------------------- | ----------------------------- | ----------------------------------------------- |
| **Hướng**               | Platform → Bên thứ 3       | Bên thứ 3 → Platform                         |
| **Ai khởi tạo request** | Platform                      | Bên thứ 3 (PayOS)                             |
| **Xác thực**            | Platform ký, bên kia verify | Bên kia ký, Platform verify                   |
| **Endpoint**              | URL của bên thứ 3          | URL của Platform                               |
| **Ví dụ**               | Gửi Slack khi có incident   | PayOS báo thanh toán thành công             |
| **Trigger**               | Domain event nội bộ         | HTTP POST từ ngoài                            |
| **Ai cấu hình**         | Admin của Platform           | Admin của Platform (nhưng cho bên kia dùng) |

---

## 3. Kiến trúc tổng thể

### Sơ đồ luồng dữ liệu

```
┌──────────────────────────────────────────────────────────────────────┐
│                     ADMIN / USER (Browser)                            │
│  Cấu hình webhook endpoint qua UI                                     │
│  → Copy URL + Secret → dán vào PayOS dashboard                        │
└──────────────────────────┬───────────────────────────────────────────┘
                           │
                           ▼
┌──────────────────────────────────────────────────────────────────────┐
│                    PLATFORM CORE                                      │
│                                                                       │
│  ┌──────────────────────┐         ┌───────────────────────────────┐  │
│  │ WebhookEndpoint      │         │ WebhookInboundController      │  │
│  │ Controller (Admin)   │         │ (Public, không cần auth)      │  │
│  │ /api/v1/webhooks/    │         │ /api/v1/hooks/{id}/{pathKey}  │  │
│  │   endpoints          │         └──────────────┬────────────────┘  │
│  └──────┬───────────────┘                        │                   │
│         │                                        ▼                   │
│         │                       ┌────────────────────────────────┐   │
│         │                       │ WebhookInboundService          │   │
│         │                       │  1. Resolve endpoint           │   │
│         │                       │  2. Verify signature           │   │
│         │                       │  3. Dedup check                │   │
│         │                       │  4. Map payload → variables    │   │
│         │                       │  5. Trigger action             │   │
│         │                       │  6. Log event                  │   │
│         │                       └────────────┬───────────────────┘   │
│         │                                    │                       │
│         ▼                                    ▼                       │
│  ┌─────────────────────┐        ┌──────────────────────────────┐    │
│  │ webhook_endpoints   │        │ WorkflowInstanceCommandPort  │    │
│  │ webhook_events      │        │ (existing — start process)   │    │
│  │ (DB)                │        │ WorkflowMessagePort          │    │
│  └─────────────────────┘        └──────────────────────────────┘    │
└──────────────────────────────────────────────────────────────────────┘
                           ▲
                           │ POST (có signature)
                           │
                   ┌───────┴───────┐
                   │    PayOS      │
                   │  (3rd party)  │
                   └───────────────┘
```

### Thành phần chính

| Thành phần                        | Vai trò                                                   |
| ----------------------------------- | ---------------------------------------------------------- |
| **WebhookEndpointController** | API admin: CRUD endpoint, rotate secret, test, xem log     |
| **WebhookInboundController**  | API public: nhận webhook từ bên thứ 3                  |
| **WebhookInboundService**     | Pipeline xử lý: verify → dedup → map → trigger → log |
| **SignatureVerifierPort**     | Abstraction cho scheme ký của từng provider             |
| **WebhookProcessTriggerPort** | Wrapper start process instance                             |
| **WebhookMessageTriggerPort** | Wrapper correlate message / broadcast signal               |
| **WebhookPayloadMapper**      | Map payload JSON → workflow variables                     |
| **webhook_endpoints** (DB)    | Cấu hình endpoint                                        |
| **webhook_events** (DB)       | Nhật ký mọi request đến                               |

---

## 4. Giao diện cấu hình

### 4.1. Danh sách Webhook Endpoints

**Route:** `/system/webhooks/endpoints`

**Bố cục:**

- Header: tiêu đề + nút "Tạo Endpoint mới".
- Thanh filter: search theo tên, lọc theo provider, lọc theo trạng thái (Active/Disabled).
- Bảng danh sách các cột:
  - **Name** — tên endpoint.
  - **Provider** — badge hiển thị PayOS / Stripe / Generic.
  - **Action** — Start Process / Correlate Message / Broadcast Signal.
  - **Events** — tổng số event đã nhận.
  - **Success** — tỷ lệ xử lý thành công.
  - **Status** — Active / Disabled.
- Row action menu: Copy URL, View logs, Rotate secret, Edit, Disable.

### 4.2. Màn hình tạo mới — Wizard 3 bước

#### Bước 1 — Chọn Provider (Preset)

Hiển thị 3 card lớn cho PayOS / Stripe / Generic. Mỗi card mô tả:

- Provider sẽ dùng signature scheme gì (ví dụ PayOS dùng HMAC-SHA256 với header `x-payos-signature`).
- Hệ thống sẽ tự động cấu hình signature adapter phù hợp.

Nút **Huỷ** và **Tiếp tục**.

#### Bước 2 — Thông tin cơ bản + Hành động

**Nhóm "Thông tin cơ bản":**

- Tên endpoint (bắt buộc).
- Mô tả.
- Owner Team (dropdown, bắt buộc).
- Environment (dev / staging / production).

**Nhóm "Hành động khi nhận webhook"** — chọn 1 trong 3:

- **Start Process Instance** — cần chọn Process Definition đích.
- **Correlate Message** — cần nhập message name.
- **Broadcast Signal** — cần nhập signal name.

**Nhóm "Payload Mapping":**

Bảng ánh xạ 2 cột:

| Variable workflow | Đường dẫn trong payload đối tác |
| ----------------- | -------------------------------------- |
| `orderId`       | `data.orderCode`                     |
| `amount`        | `data.amount`                        |
| `description`   | `data.description`                   |
| `status`        | `code`                               |
| `paymentTime`   | `data.transactionDateTime`           |

Nút **Back** và **Tiếp tục**.

#### Bước 3 — Xác nhận (Secret chỉ hiển thị MỘT LẦN)

Hiển thị:

- Cảnh báo **QUAN TRỌNG**: Secret chỉ hiển thị một lần, phải copy và lưu trữ an toàn.
- **Webhook URL** — dạng `https://platform.example.com/api/v1/hooks/whep_a1b2c3d4e5f6/7f8e9d0c1b2a3f4e`, có nút Copy.
- **Checksum Key** — có nút Copy.
- **Hướng dẫn tích hợp PayOS** — 5 bước cụ thể để dán vào dashboard.
- Checkbox xác nhận "Tôi đã copy và lưu trữ URL & Secret an toàn".
- Nút **Đóng** (disabled cho đến khi tick checkbox) và **Xem chi tiết**.

### 4.3. Trang chi tiết endpoint

**Tab "Cấu hình":**

- Endpoint URL (có nút Copy).
- Checksum Key (masked, có nút Rotate Key).
- Signature: header name + algorithm.
- Action: hiển thị process/message/signal đang gắn.
- Payload Mapping: bảng read-only + nút Edit.
- Bảo mật: IP allowlist, rate limit.
- Thống kê 24h: Total / Success / Failed / P95 latency.

**Tab "Event Log":**

Bảng log với các cột:

- Thời gian
- Status (Success / Sig error / Processing failed / ...)
- HTTP code
- Event ID
- Process instance (nếu đã trigger)
- Duration (ms)

Click vào row → mở modal hiển thị raw body, headers, mapped variables, stack trace (nếu có lỗi).

**Tab "Test":**

- Nút "Gửi test webhook" với payload mẫu.
- Hiển thị kết quả: status code, response time, kết quả verify signature, kết quả trigger.

---

## 5. Luồng hoạt động runtime

### Bước 1 — Cấu hình (một lần)

```
User                     Platform                    PayOS
 │                          │                          │
 │─ Tạo webhook endpoint ──►│                          │
 │                          │─ Sinh endpointId         │
 │                          │─ Sinh pathSecret         │
 │                          │─ Sinh checksumKey        │
 │                          │─ Encrypt checksumKey     │
 │                          │─ Save webhook_endpoints  │
 │                          │                          │
 │◄─ URL + Secret (1 lần) ──│                          │
 │                          │                          │
 │─ Copy URL + Secret ──────────────────────────────►  │
 │                          │              (dán vào dashboard PayOS)
 │                          │                          │
 │                          │◄── POST test webhook ────│
 │                          │──── 200 OK ─────────────►│
```

### Bước 2 — Runtime (mỗi khi có sự kiện)

```
PayOS                     Platform
  │                          │
  │─ POST /api/v1/hooks/     │
  │   {endpointId}/{secret}  │
  │   Header: signature      │
  │   Body: JSON             │
  │                          │
  │                          │─ 1. Resolve endpoint theo pathSecret
  │                          │─ 2. Check enabled + rate limit + IP allowlist
  │                          │─ 3. Đọc raw body
  │                          │─ 4. Verify signature (theo provider)
  │                          │─ 5. Dedup check
  │                          │─ 6. Map payload → variables
  │                          │─ 7. Trigger action
  │                          │─ 8. Save webhook_event log
  │                          │─ 9. Save audit log
  │                          │
  │◄─ 200 OK ────────────────│   (mục tiêu < 200ms)
  │                          │
```

### Bước 3 — Workflow chạy tiếp

Sau khi trigger, process instance `payment-confirmation` được start với variables đã map:

```
Variables: { orderId: 12345, amount: 500000, status: "PAID", ... }

Workflow:
  [Validate Payment] → [Update Order Status] → [Send Email Confirmation]
```

### Pipeline xử lý trong WebhookInboundService

1. **Resolve endpoint** theo `pathSecret` + `endpointId`. Nếu không tìm thấy → trả 404.
2. **Check endpoint enabled**. Nếu disabled → trả 403.
3. **IP allowlist** — nếu có cấu hình và IP không khớp → trả 403.
4. **Rate limit** theo `rate_limit_per_min` → nếu vượt → trả 429.
5. **Verify signature** bằng adapter tương ứng với provider → nếu sai → trả 401.
6. **Dedup check** — dùng `dedup_key` (signature hoặc `orderCode+status`). Nếu đã xử lý → trả 200 với status "duplicated".
7. **Map payload** → variables thông qua `payload_mapping_json`.
8. **Trigger action** — start process / correlate message / broadcast signal.
9. **Lưu `webhook_event`** — luôn lưu dù thành công hay thất bại.
10. **Trả response** — mã HTTP phản ánh kết quả.

---

## 6. Database schema

### Bảng `webhook_endpoints`

Lưu cấu hình endpoint.

| Cột                             | Kiểu        | Mô tả                                                          |
| -------------------------------- | ------------ | ---------------------------------------------------------------- |
| `id`                           | UUID         | Khóa chính                                                     |
| `environment_id`               | UUID         | Environment scope                                                |
| `name`                         | VARCHAR(255) | Tên endpoint                                                    |
| `description`                  | TEXT         | Mô tả                                                          |
| `provider`                     | VARCHAR(50)  | `payos` / `stripe` / `generic`                             |
| `path_secret`                  | VARCHAR(64)  | Random 32 ký tự, UNIQUE, dùng trong URL                       |
| `checksum_key_encrypted`       | TEXT         | Secret đã mã hóa AES-GCM                                     |
| `checksum_key_prefix`          | VARCHAR(16)  | Prefix để hiển thị masked                                    |
| `signature_header`             | VARCHAR(100) | Ví dụ`x-payos-signature`                                     |
| `signature_algorithm`          | VARCHAR(50)  | Ví dụ`hmac-sha256`                                           |
| `action_type`                  | VARCHAR(50)  | `start_process` / `correlate_message` / `broadcast_signal` |
| `target_process_key`           | VARCHAR(255) | Process key đích (nếu action là start_process)               |
| `target_message_name`          | VARCHAR(255) | Message name (nếu correlate)                                    |
| `target_signal_name`           | VARCHAR(255) | Signal name (nếu broadcast)                                     |
| `payload_mapping_json`         | JSONB        | Map variable → JSONPath                                         |
| `ip_allowlist_json`            | JSONB        | Danh sách IP/CIDR                                               |
| `rate_limit_per_min`           | INT          | Rate limit (default 100)                                         |
| `enabled`                      | BOOLEAN      | Bật/tắt endpoint                                               |
| `owner_team_id`                | UUID         | Team sở hữu                                                    |
| `created_by`                   | UUID         | Người tạo                                                     |
| `created_at` / `updated_at`  | TIMESTAMPTZ  | Timestamp                                                        |
| `disabled_at` / `deleted_at` | TIMESTAMPTZ  | Soft-disable / soft-delete                                       |

**Indexes:**

- `idx_whep_env_status` trên `(environment_id, enabled)` — filter nhanh theo env.
- `uq_whep_path_secret` UNIQUE trên `path_secret` — resolve nhanh khi request đến.

### Bảng `webhook_events`

Nhật ký mọi request đến.

| Cột                       | Kiểu        | Mô tả                          |
| -------------------------- | ------------ | -------------------------------- |
| `id`                     | UUID         | Khóa chính                     |
| `endpoint_id`            | UUID         | FK → webhook_endpoints          |
| `environment_id`         | UUID         | Denormalized để query nhanh    |
| `received_at`            | TIMESTAMPTZ  | Thời điểm nhận               |
| `http_method`            | VARCHAR(10)  | POST/GET                         |
| `source_ip`              | VARCHAR(45)  | IP nguồn                        |
| `user_agent`             | TEXT         | User-Agent                       |
| `headers_json`           | JSONB        | Toàn bộ headers                |
| `raw_body`               | TEXT         | Body nguyên bản                |
| `body_size_bytes`        | INT          | Kích thước body               |
| `signature_valid`        | BOOLEAN      | Kết quả verify                 |
| `signature_value`        | VARCHAR(512) | Signature nhận được          |
| `status`                 | VARCHAR(32)  | Trạng thái xử lý (xem enum)  |
| `http_response_code`     | INT          | HTTP code đã trả              |
| `error_message`          | TEXT         | Lỗi nếu có                    |
| `mapped_variables`       | JSONB        | Variables sau khi map            |
| `triggered_instance_id`  | UUID         | Process instance được trigger |
| `triggered_at`           | TIMESTAMPTZ  | Thời điểm trigger             |
| `processing_duration_ms` | INT          | Thời gian xử lý               |
| `dedup_key`              | VARCHAR(255) | Key để chống trùng           |

**Enum giá trị của `status`:**

- `received` — đã nhận, đang xử lý.
- `processed` — xử lý thành công.
- `duplicated` — đã xử lý trước đó (idempotent).
- `rejected_signature` — signature sai.
- `rejected_ip` — IP không được phép.
- `rejected_rate_limit` — vượt rate limit.
- `processing_failed` — lỗi khi trigger workflow.

**Indexes:**

- `idx_we_endpoint_received` trên `(endpoint_id, received_at DESC)`.
- `idx_we_env_received` trên `(environment_id, received_at DESC)`.
- `idx_we_instance` trên `triggered_instance_id`.
- `uq_we_endpoint_dedup` UNIQUE trên `(endpoint_id, dedup_key)` — chống race condition.

---

## 7. Backend structure

Package `com.workflowplatform.core.webhook` được tổ chức theo cùng pattern với các module khác trong codebase.

### Cấu trúc package

```
webhook/
├── dto/
│   ├── request/       — CreateWebhookEndpointRequest, UpdateWebhookEndpointRequest,
│   │                    RotateSecretRequest, ListWebhookEndpointsRequest,
│   │                    ListWebhookEventsRequest
│   └── response/      — WebhookEndpointResponse, WebhookEndpointCreatedResponse,
│                        WebhookEndpointPageResponse, WebhookEventResponse,
│                        WebhookEventPageResponse, WebhookTestResultResponse,
│                        WebhookStatsResponse
├── entity/
│   ├── enums/         — WebhookActionType, WebhookProvider,
│   │                    WebhookEventStatus, SignatureAlgorithm
│   ├── WebhookEndpointEntity
│   └── WebhookEventEntity
├── policy/            — WebhookEndpointCreationPolicy,
│                        WebhookEndpointUpdatePolicy,
│                        WebhookPayloadMappingPolicy
├── repository/        — WebhookEndpointRepository, WebhookEventRepository
├── integration/
│   ├── port/          — SignatureVerifierPort,
│   │                    WebhookProcessTriggerPort,
│   │                    WebhookMessageTriggerPort
│   └── adapter/       — HmacSha256SignatureAdapter, PayosSignatureAdapter,
│                        StripeSignatureAdapter, SignatureVerifierRegistry,
│                        ProcessTriggerAdapter, MessageTriggerAdapter
├── mapper/            — WebhookMapper
├── service/
│   ├── impl/          — WebhookEndpointCommandServiceImpl,
│   │                    WebhookEndpointQueryServiceImpl,
│   │                    WebhookInboundServiceImpl
│   └── (interfaces)   — WebhookEndpointCommandService,
│                        WebhookEndpointQueryService,
│                        WebhookInboundService
├── util/              — PathSecretGenerator, JsonPathExtractor,
│                        WebhookPayloadMapper
├── WebhookEndpointController  (admin, có auth)
└── WebhookInboundController   (public, không auth)
```

### Trách nhiệm từng tầng

| Tầng                         | Trách nhiệm                                                                       |
| ----------------------------- | ----------------------------------------------------------------------------------- |
| **Controller**          | Nhận HTTP, validate input cơ bản, gọi Service, format response                  |
| **Service**             | Orchestration, transaction boundary, gọi Policy + Integration + Repository         |
| **Policy**              | Business rule validation (unique name, valid process key, valid mapping expression) |
| **Repository**          | Data access                                                                         |
| **Integration Port**    | Abstraction boundary — cho phép swap implementation                               |
| **Integration Adapter** | Implementation cụ thể (PayOS signature, Stripe signature, ...)                    |
| **Entity**              | Domain model, factory method + business method                                      |
| **Mapper**              | Entity ↔ DTO                                                                       |
| **Util**                | Helper stateless (generate secret, extract JSONPath, map payload)                   |

### Signature Verifier — Strategy Pattern

Đây là điểm quan trọng nhất về mặt extensibility. Mỗi provider có scheme ký khác nhau:

- **PayOS**: sort keys alphabetically của object `data`, nối thành query string, HMAC-SHA256 với checksum key.
- **Stripe**: HMAC-SHA256 với `timestamp + "." + payload`, header `Stripe-Signature` chứa cả timestamp.
- **Generic**: HMAC-SHA256 với raw body, header tùy chỉnh.

Giải pháp: định nghĩa `SignatureVerifierPort` với method `provider()` trả về enum. `SignatureVerifierRegistry` inject tất cả implementations và chọn theo provider. Khi cần thêm provider mới → chỉ cần tạo 1 adapter mới, không sửa service.

### Payload Mapping — JSONPath Extraction

Mapping được lưu dưới dạng `{variableName: "data.orderCode"}`. `WebhookPayloadMapper` convert dot-path thành JSON Pointer và dùng `JsonNode.at()` để trích xuất.

Ví dụ:

- Mapping `orderId → data.orderCode`.
- Payload `{"data": {"orderCode": 12345}}`.
- Kết quả variables: `{"orderId": 12345}`.

---

## 8. Bảo mật

Đây là feature public-facing, cần nhiều lớp bảo vệ:

| Lớp                             | Cách triển khai                                       | Mục đích                    |
| -------------------------------- | ------------------------------------------------------- | ------------------------------ |
| **Capability URL**         | Path secret 32 ký tự random                           | Không đoán được URL      |
| **Signature verification** | HMAC-SHA256 per provider                                | Chống giả mạo request       |
| **Secret at rest**         | Mã hóa AES-GCM qua`EncryptionService`               | Bảo vệ secret trong DB       |
| **IP allowlist**           | Whitelist IP/CIDR                                       | Defense-in-depth               |
| **Rate limit**             | `RateLimitPort`                                       | Chống DDoS / brute force      |
| **Request size**           | Cap 1MB                                                 | Chống payload lớn            |
| **Replay protection**      | Dedup key + timestamp tolerance ±5 phút               | Chống replay attack           |
| **Timing-safe compare**    | `MessageDigest.isEqual()`                             | Chống timing attack           |
| **Public endpoint**        | Không cần JWT auth, path secret + signature thay thế | Bên thứ 3 không có account |
| **Audit log**              | Mọi config change ghi vào`audit_logs`               | Traceability                   |
| **Secret rotation**        | Rotate Key không làm mất event logs cũ              | Operational                    |
| **Show-once secret**       | Secret chỉ hiển thị 1 lần khi tạo/rotate           | Tránh lộ secret              |

### Nguyên tắc "Zero silent failure"

- Không bao giờ trả 200 khi signature sai.
- Không bao giờ drop event mà không log.
- Không bao giờ fail mà không lưu `webhook_events` với lý do cụ thể.

---

## 9. Ví dụ flow với PayOS

### Setup (một lần)

1. Admin vào `/system/webhooks/endpoints` → bấm **Tạo Endpoint mới**.
2. Chọn provider **PayOS** ở bước 1.
3. Bước 2: điền tên "PayOS Payment Callback", owner team "Payments", chọn action **Start Process** với process `payment-confirmation`. Mapping:
   - `orderId ← data.orderCode`
   - `amount ← data.amount`
   - `status ← code`
4. Bước 3: hệ thống hiển thị URL + Checksum Key. Admin copy cả hai.
5. Vào PayOS Dashboard → Cài đặt → Webhook → dán URL + Checksum Key → Save.
6. PayOS tự động gửi test webhook → Platform trả 200 → PayOS xác nhận thành công.

### Runtime (mỗi khi khách thanh toán)

| Thời điểm | Sự kiện                                                                    |
| ------------ | ---------------------------------------------------------------------------- |
| T+0ms        | User thanh toán 500,000đ qua PayOS                                         |
| T+500ms      | PayOS gửi POST tới endpoint URL của Platform                              |
| T+520ms      | Platform: verify signature thành công                                      |
| T+525ms      | Platform: dedup check — chưa từng nhận                                   |
| T+530ms      | Platform: map payload →`{orderId: 12345, amount: 500000, status: "PAID"}` |
| T+540ms      | Platform: start process`payment-confirmation`                              |
| T+550ms      | Platform: log webhook_event + audit                                          |
| T+560ms      | Platform: trả 200 OK cho PayOS                                              |
| T+1000ms     | Process instance chạy task đầu tiên                                      |
| T+2s         | Workflow gửi email xác nhận cho khách                                    |

### Xử lý sự cố điển hình

**Case 1 — Signature sai:**

- Platform trả 401.
- Event được log với status `rejected_signature`.
- Admin vào Event Log xem raw body + signature header để debug.
- Nguyên nhân thường gặp: secret bị sai, hoặc PayOS đổi scheme.

**Case 2 — PayOS gửi lại webhook (retry):**

- Platform phát hiện `dedup_key` đã tồn tại.
- Trả 200 với status `duplicated`.
- Không start process lần 2 → tránh double-charge.

**Case 3 — Workflow engine tạm thời không available:**

- Platform trả 500.
- Event được log với status `processing_failed`.
- PayOS sẽ tự động retry theo policy của họ (thường exponential backoff).
- Lần retry tiếp theo sẽ thành công nếu engine đã recovered.

**Case 4 — Admin muốn rotate secret:**

- Vào tab Cấu hình → bấm **Rotate Key**.
- Secret mới hiển thị (show-once).
- Phải cập nhật secret mới vào PayOS dashboard.
- Trong khoảng thời gian giữa rotate và update, webhook sẽ fail signature → log rõ ràng để admin biết.

---

## 10. Tổng kết & checklist

### Danh sách thành phần cần xây

| Layer       | Thành phần                                     | Độ phức tạp       |
| ----------- | ------------------------------------------------ | --------------------- |
| DB          | 2 bảng + migration`V49__inbound_webhooks.sql` | Thấp                 |
| Entity      | 2 entity + 4 enum                                | Thấp                 |
| DTO         | ~5 request + ~7 response                         | Thấp                 |
| Repository  | 2 repository                                     | Thấp                 |
| Policy      | 3 policy                                         | Thấp                 |
| Integration | Strategy pattern cho signature (3 adapter)       | **Trung bình** |
| Service     | Command + Query + Inbound (core)                 | **Cao**         |
| Controller  | Admin CRUD + Public inbound                      | Trung bình           |
| UI          | List + Wizard 3 step + Detail + Event logs       | **Cao**         |
| Testing     | Integration test với PayOS sandbox              | Trung bình           |

### Checklist triển khai

**Backend:**

- [ ] Migration tạo `webhook_endpoints` + `webhook_events`.
- [ ] Entity + Repository + DTO.
- [ ] Policy cho creation / update / mapping.
- [ ] `SignatureVerifierPort` + 3 adapter (Generic, PayOS, Stripe) + Registry.
- [ ] `WebhookPayloadMapper` với JSONPath extraction.
- [ ] `WebhookInboundService` — pipeline 9 bước.
- [ ] `WebhookEndpointCommandService` — CRUD + rotate secret.
- [ ] `WebhookEndpointQueryService` — list, detail, event log, stats.
- [ ] `WebhookEndpointController` (admin) + `WebhookInboundController` (public).
- [ ] Audit log cho mọi config change.
- [ ] Rate limit + IP allowlist integration.
- [ ] Test signature verify với PayOS sandbox.

**Frontend:**

- [ ] Trang danh sách endpoint với filter + row actions.
- [ ] Wizard 3 bước tạo endpoint.
- [ ] Trang chi tiết với 3 tab: Cấu hình / Event Log / Test.
- [ ] Component copy-to-clipboard cho URL + Secret.
- [ ] Modal xem raw event payload.
- [ ] Nút Rotate Key với confirm dialog.
- [ ] Nút Test gửi webhook mẫu.

**Vận hành:**

- [ ] Document hướng dẫn tích hợp cho từng provider (PayOS, Stripe).
- [ ] Monitoring: alert khi tỷ lệ failed > 5% trong 5 phút.
- [ ] Cleanup job cho `webhook_events` cũ (> 90 ngày).

### Điểm mấu chốt cần chú ý

1. **Giữ nguyên raw body** để verify signature — không parse rồi re-serialize, vì thứ tự key và whitespace có thể thay đổi.
2. **Idempotency là bắt buộc** — PayOS có thể gửi lại webhook nhiều lần cho cùng một sự kiện.
3. **Trả 200 nhanh** — nếu xử lý > 5 giây, PayOS sẽ timeout và retry.
4. **Provider abstraction** — signature scheme của mỗi bên khác nhau, phải có strategy pattern để dễ mở rộng.
5. **Secret show-once** — giống API key, không bao giờ lưu plaintext trong DB và không hiển thị lại sau khi tạo.
6. **Path secret + endpoint id** — URL có dạng `/hooks/{id}/{secret}` để tăng entropy, tránh trường hợp 1 secret bị lộ thì attacker không đoán được endpoint id.
7. **Log mọi thứ** — kể cả request bị reject. Đây là điểm debug duy nhất khi tích hợp với bên thứ 3.
8. **Không để lộ lỗi nội bộ ra response** — chỉ trả mã lỗi generic, chi tiết ghi vào `webhook_events` và audit log.

---

*Tài liệu này là thiết kế kỹ thuật ở mức concept. Chi tiết implementation (schema SQL, code cụ thể) sẽ được triển khai theo convention của codebase hiện tại.*
