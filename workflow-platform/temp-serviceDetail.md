# Trả lời: Không nên để full pulse trong pod cell

Lý do chính:

- Pod cell là để **glance** (scan 15 cell trong 2 giây) → thêm pulse chart vào cell sẽ làm cell cao gấp đôi, mắt bị phân tán.
- Pulse chart là thông tin **cần xem kỹ** (pattern, đỉnh, đáy) → thuộc về panel chi tiết.

Nhưng nếu bỏ hẳn khỏi cell, ta mất cảm giác "pod này đang nóng hay nguội" khi glance. Giải pháp: **2 cấp độ thông tin**.

---

## 1. Giải pháp 2 cấp độ

### Cấp 1 — Pod cell (glanceable, compact)

```
┌─────────────────────┐
│ ● pod-A        3/5  │
│ ▰▰▰▱▱               │  ← stack bar per topic (đã có)
│ ╱╲╱╲╱╲              │  ← mini sparkline 40×12px
└─────────────────────┘
```

**Mini sparkline** — không phải full pulse:

- Width 40px, height 12px.
- 10 samples gần nhất (30s nếu polling 3s, hoặc 50s nếu polling 5s).
- Không trục, không label, không điểm đánh dấu.
- Chỉ 1 polyline mảnh 1px, màu topic dominant (topic có in-flight cao nhất).
- Idle pod → sparkline phẳng, mờ.

Chi phí render: 10 điểm × 15 pod = 150 point. Không đáng kể.

### Cấp 2 — Detail panel (xem kỹ)

Khi user click pod node → panel mở ra với đầy đủ thông tin:

```
┌────────────────────────────────────┐
│ ← Chi tiết pod              [×]    │
├────────────────────────────────────┤
│ ● pod-A                   🟢 Online │
│ Version 1.4.2 · Zone us-east-1a    │
│ Started 2h 15m ago                 │
├────────────────────────────────────┤
│ RUNTIME                            │
│                                    │
│ In-flight:   ▓▓▓▓▓░░░░░  3/5       │
│ Throughput:  2.1 jobs/min          │
│ Last hb:     2s ago                │
├────────────────────────────────────┤
│ THEO TOPIC                         │
│                                    │
│ ● fraud-check   ▓▓▓   2 jobs       │
│ ● kyc-verify    ▓     1 job        │
│ ○ aml-review    ░     0 jobs       │
├────────────────────────────────────┤
│ HOẠT ĐỘNG 60S                      │
│                                    │
│ ~^~^~^~^v^~^~^~^~                  │  ← full pulse chart
│                                    │
│ Peak 5 · Avg 3.2 · Min 1           │
├────────────────────────────────────┤
│ HÀNH ĐỘNG                          │
│ [Xem tất cả jobs →]                │
└────────────────────────────────────┘
```

Full pulse ở đây là **magnified view** của mini sparkline — cùng data, khác độ chi tiết.

---

## 2. Đặt panel ở đâu — 2 modes

### Mode thường (không fullscreen)

Bạn đề xuất đúng: **dùng sidebar bên phải hiện có**.

Nhưng sidebar hiện tại có 3 card rồi (Credentials, Workers, Health Checks). Nếu thêm card thứ 4 → sidebar dài, user phải scroll.

**Đề xuất — 2 sub-options:**

#### Sub-option A — Append card thứ 4 (đúng như bạn nói)

```
┌─────────────────┐
│ Credentials     │
├─────────────────┤
│ Workers         │
├─────────────────┤
│ Health Checks   │
├─────────────────┤
│ ← pod-A    [×]  │  ← card mới, auto-scroll tới khi mở
│ Runtime ...     │
│ Pulse ...       │
└─────────────────┘
```

Ưu: giữ context, user vẫn thấy Credentials/Workers.
Nhược: phải scroll xuống, panel có thể bị mất focus.

#### Sub-option B — Replace sidebar content (drill-in)

```
Sidebar bình thường:        Sidebar khi chọn pod:
┌─────────────────┐         ┌─────────────────┐
│ Credentials     │         │ ← pod-A    [×]  │
├─────────────────┤         ├─────────────────┤
│ Workers         │   →     │ Runtime ...     │
├─────────────────┤         │ Topics ...      │
│ Health Checks   │         │ Pulse ...       │
└─────────────────┘         └─────────────────┘
```

Ưu: focus hoàn toàn vào pod, không bị distract.
Nhược: mất context — nhưng user có thể back để xem lại.

**Đề xuất của tôi:** Sub-option B — **drill-in**. Lý do:

- Sidebar chỉ 320px, append sẽ làm panel bị chật vật lý.
- Pattern drill-in quen thuộc (giống ElementInspector ở `process-instance-detail`).
- Khi user đóng panel, các card cũ tự động hiện lại — không mất state.

### Mode fullscreen

```
┌─────────────────────────────────────────────────────┬─────────────────┐
│                                                     │                 │
│                                                     │ ← pod-A    [×]  │
│            MAP (Core + pods)                        │                 │
│                                                     │ Runtime         │
│                                                     │ Topics          │
│                                                     │ Pulse           │
│                                                     │                 │
│                                                     │                 │
└─────────────────────────────────────────────────────┴─────────────────┘
```

Panel là **floating overlay** bên phải, không chiếm không gian map.
Map resize (zoom to fit) khi panel mở để vẫn thấy đủ pod.

Đây là pattern đã dùng cho `ElementInspectorComponent` trong `process-instance-detail`.

---

## 3. Trigger mở panel

**Click pod node** → panel mở.
**Click pod khác** → panel switch nội dung.
**Click cùng pod đang chọn** → toggle đóng.
**Click nút `[×]`** → đóng.
**Nhấn `Esc`** → đóng.
**Click ngoài panel** (chỉ fullscreen) → đóng.

State lưu ở FE signal `selectedWorkerId`. Không cần URL param — vì đây là transient UI state, không cần share link.

---

## 4. So sánh với các option khác

| Option                                       | Glanceable?              | Detail?                               | Grid mode OK?                       | Fullscreen OK? |
| -------------------------------------------- | ------------------------ | ------------------------------------- | ----------------------------------- | -------------- |
| Full pulse inline trong cell                 | ❌ Cell cao, nhiễu      | ✅                                    | ❌ 15 cell × chart = rối          | ✅             |
| Mini sparkline trong cell + full trong panel | ✅                       | ✅                                    | ✅                                  | ✅             |
| Bỏ pulse hoàn toàn, chỉ có trong panel  | ⚠️ Mất "sensory feel" | ✅                                    | ✅                                  | ✅             |
| Tooltip có pulse (không phải panel)       | ✅                       | ❌ Không pin được, không xem kỹ | ⚠️ Tooltip khó hover chính xác | ✅             |

**Đề xuất: mini sparkline + panel** — best of both worlds.

---

## 5. Wireframe hoàn chỉnh — Mode thường

```
┌─────────────────────────────────────────────────┬─────────────────┐
│ VẬN HÀNH | QUYỀN TOPIC | QUYỀN PROCESS | AUDIT  │                 │
├─────────────────────────────────────────────────┤                 │
│                                                 │ Credentials     │
│           ┌──────────────────────┐              │ ────────        │
│           │       CORE           │              │ 3 active keys   │
│           │ Workers: 3/3         │              │                 │
│           │ In-flight: 7/15      │              ├─────────────────┤
│           │ Topics: ● ● ●        │              │ Workers         │
│           └──────────┬───────────┘              │ ────────        │
│                      │                          │ ● pod-A  3/5    │
│         ═════════════╪═════════════             │ ● pod-B  2/5    │
│              │       │       │                  │ ● pod-C  0/5    │
│              ▼       ▼       ▼                  ├─────────────────┤
│         ┌────────┐┌────────┐┌────────┐          │ Health Checks   │
│         │ pod-A  ││ pod-B  ││ pod-C  │          │ ────────        │
│         │ 3/5    ││ 2/5    ││ 0/5    │          │ 🟢 2s ago       │
│         │ ▰▰▰▱▱  ││ ▰▰▱▱▱  ││ ░░░░░  │          │ 🟢 5s ago       │
│         │ ╱╲╱╲   ││ ╱╲     ││ ─      │          │ 🟢 8s ago       │
│         └────────┘└────────┘└────────┘          │                 │
│                                                 │                 │
│ ┌─────────────────────────────────────────────┐ │                 │
│ │ TOPIC SUMMARY                               │ │                 │
│ │ ● fraud-check   3 pods · 5 if · 3.8/min    │ │                 │
│ │ ● kyc-verify    3 pods · 1 if · 0.2/min    │ │                 │
│ │ ● aml-review    3 pods · 1 if · 0.1/min    │ │                 │
│ └─────────────────────────────────────────────┘ │                 │
│                                                 │                 │
│ ┌─────────────────────────────────────────────┐ │                 │
│ │ 24H SUMMARY                                 │ │                 │
│ │ Completed 1,240 · Failed 12 · 99.04%       │ │                 │
│ └─────────────────────────────────────────────┘ │                 │
└─────────────────────────────────────────────────┴─────────────────┘
```

**Sau khi click pod-A** → sidebar chuyển thành:

```
┌─────────────────────────────────────────────────┬─────────────────┐
│ ... map như trên ...                            │ ← Chi tiết  [×] │
│                                                 ├─────────────────┤
│                                                 │ ● pod-A  🟢     │
│                                                 │ v1.4.2 · us-east│
│                                                 │ 2h 15m          │
│                                                 ├─────────────────┤
│                                                 │ RUNTIME         │
│                                                 │ In-flight 3/5   │
│                                                 │ Throughput 2.1  │
│                                                 │ Last hb 2s ago  │
│                                                 ├─────────────────┤
│                                                 │ THEO TOPIC      │
│                                                 │ ● fraud  2 jobs │
│                                                 │ ● kyc    1 job  │
│                                                 │ ○ aml    0 jobs │
│                                                 ├─────────────────┤
│                                                 │ HOẠT ĐỘNG 60S   │
│                                                 │ ~^~^~^v^~^~^~^  │
│                                                 │ Peak 5 · Avg 3.2│
│                                                 ├─────────────────┤
│                                                 │ [Xem jobs →]    │
└─────────────────────────────────────────────────┴─────────────────┘
```

Khi đóng panel → sidebar tự động restore về 3 card cũ.

---

## 6. Wireframe — Mode fullscreen

```
┌───────────────────────────────────────────────────────────────┬─────────────────┐
│  [×] Thoát toàn màn hình                        [⊞] [≡]       │ ← Chi tiết  [×] │
├───────────────────────────────────────────────────────────────┤                 │
│                                                               │ ● pod-A  🟢     │
│                       ┌──────────────────────┐                │ v1.4.2          │
│                       │       CORE           │                │ us-east-1a      │
│                       │ Workers: 15/15       │                ├─────────────────┤
│                       │ In-flight: 42/75     │                │ RUNTIME         │
│                       │ Topics: ● ● ●        │                │ In-flight 3/5   │
│                       └──────────┬───────────┘                │ Throughput 2.1  │
│                                  │                            │ Last hb 2s ago  │
│             ═════════════════════╪═════════════════            ├─────────────────┤
│         │    │    │    │    │    │    │    │                  │ THEO TOPIC      │
│         ▼    ▼    ▼    ▼    ▼    ▼    ▼    ▼                  │ ● fraud  2 jobs │
│        ┌──┐┌──┐┌──┐┌──┐┌──┐┌──┐┌──┐┌──┐                       │ ● kyc    1 job  │
│        │A ││B ││C ││D ││E ││F ││G ││H │                       │ ○ aml    0 jobs │
│        └──┘└──┘└──┘└──┘└──┘└──┘└──┘└──┘                       ├─────────────────┤
│        ┌──┐┌──┐┌──┐┌──┐┌──┐┌──┐┌──┐                           │ HOẠT ĐỘNG 60S   │
│        │I ││J ││K ││L ││M ││N ││O │                           │ ~^~^~^v^~^~^~^  │
│        └──┘└──┘└──┘└──┘└──┘└──┘└──┘                           │ Peak 5 · Avg 3.2│
│                                                               ├─────────────────┤
│ ┌───────────────────────────────────────────────────────────┐ │ [Xem jobs →]    │
│ │ TOPIC SUMMARY                                             │ │                 │
│ └───────────────────────────────────────────────────────────┘ │                 │
└───────────────────────────────────────────────────────────────┴─────────────────┘
```

Panel floating **340px** wide, right-aligned, full height của viewport. Map tự shrink (không overlap) khi panel mở.

---

## 7. Data contract — không thay đổi

Design này **không cần thêm field** mới so với lần trước:

```json
{
  "workers": [
    {
      "workerId": "pod-A",
      "maxJobs": 5,
      "inFlight": 3,
      "inFlightByTopic": { "fraud-check": 2, "kyc-verify": 1, "aml-review": 0 },
      "pulse": [...],         // ⬅️ 20 samples — dùng cho CẢ mini sparkline lẫn full pulse
      "lastHeartbeat": "...",
      "metadata": {
        "version": "1.4.2",
        "zone": "us-east-1a",
        "startedAt": "..."
      }
    }
  ]
}
```

**Mini sparkline** dùng `pulse.slice(-10)`.
**Full pulse chart** dùng cả 20 samples.

Cùng data, 2 views. Không cần endpoint mới.

---

## 8. Cập nhật roadmap frontend

| Task                                       | Trước              | Sau                  |
| ------------------------------------------ | -------------------- | -------------------- |
| `live-node-worker` render full pulse     | ✅                   | ❌ Bỏ               |
| `live-node-worker` render mini sparkline | —                   | ✅ Thêm (~30 phút) |
| Detail panel component                     | Chưa có trong plan | ✅ Thêm (~2h)       |
| Sidebar drill-in logic                     | —                   | ✅ Thêm (~1h)       |
| Fullscreen floating panel                  | —                   | ✅ Thêm (~1h)       |

**Tăng ~4h frontend.** Ước lượng mới: **10-11h frontend** (từ 6-7h).

Nhưng đây là **đầu tư đúng** — vì:

- Panel chi tiết có thể mở rộng thêm thông tin (job history, logs, config) sau này mà không phải redesign.
- Mini sparkline giữ được cảm giác "sống" mà không phá grid mode.
- Tái sử dụng pattern ElementInspector đã có.

---

## 9. Xác nhận

Bạn confirm giúp:

1. **Mini sparkline trong pod cell** — OK chứ? Hay bạn muốn bỏ hoàn toàn khỏi cell, chỉ để trong panel?
2. **Sidebar drill-in (sub-option B)** hay **append card thứ 4 (sub-option A)**?
3. **Fullscreen** — panel floating overlay OK, hay muốn panel docked chiếm cột cố định?
4. **Mini sparkline màu** — theo topic dominant (đổi màu theo topic đang nhiều job nhất), hay cố định neutral `#6366f1`?

Đề xuất của tôi: (1) có mini sparkline, (2) drill-in, (3) floating overlay, (4) màu theo topic dominant.

Nếu OK hết, tôi chốt design và bắt đầu Phase A backen

# Đánh giá trang Service Detail từ góc nhìn người dùng

Tôi sẽ đóng vai 3 persona khác nhau để đánh giá, vì mỗi người cần thông tin khác nhau:

- **Platform Admin** — quản lý toàn hệ thống
- **DevOps / SRE** — vận hành, debug, xử lý sự cố
- **Service Owner** — đội phát triển service

---

## 1. Những gì đang có — đánh giá nhanh

| Khu vực               | Nội dung                                                                                | Đánh giá                      |
| ---------------------- | ---------------------------------------------------------------------------------------- | -------------------------------- |
| Hero                   | Display name, status, connection dot, serviceId, comm mode, worker count, last heartbeat | ⚠️ Thiếu nhiều thứ cơ bản |
| Split view topic perms | Process → topic, granted state, worker count, service task refs                         | ✅ Tốt, làm kỹ                |
| Read-only topic table  | Đã cấp, worker count, revoke                                                          | ✅ Đủ dùng                    |
| Sidebar Credentials    | Số active, số sắp hết hạn                                                           | ⚠️ Quá sơ sài               |
| Sidebar Workers        | Top 5 worker + heartbeat                                                                 | ✅ Đủ cho glance               |
| Sidebar Health Checks  | Sparkline + 5 check gần nhất                                                           | ✅ Ổn                           |

**Tổng thể**: Trang hiện tại thiên về "xem cấu hình topic permissions" hơn là "hiểu về service đang chạy thế nào".

---

## 2. Những thứ THIẾU — phân loại theo mức độ ưu tiên

### 🔴 P0 — Bắt buộc phải có (đang thiếu, gây khó chịu rõ rệt)

#### 2.1. Owner Team + metadata cơ bản trên Hero

**Hiện tại hero không hiển thị:**

- Owner team (ai chịu trách nhiệm service này?)
- Description
- Created at / Updated at
- Created by

→ **Không biết ai chịu trách nhiệm** là vấn đề lớn. Khi service lỗi, phải biết ping ai.

**Cần thêm vào Hero:**

```
Team sở hữu: [Payment Team]  ·  Tạo lúc: 12/03/2026 bởi admin@...
Mô tả: Xử lý thanh toán qua VNPay, Momo, ZaloPay
```

**DB/API**: `services.owner_team_id`, `created_by`, `created_at` — đã có. Chỉ cần FE join team name + user name.

---

#### 2.2. Load limits & Transport config hiển thị dạng read-only

Hiện tại 2 thông số này **chỉ nhìn thấy khi bấm "Sửa cấu hình"**. Nhưng đây là info DevOps cần thấy mọi lúc để đánh giá capacity.

**Cần thêm 1 panel "Cấu hình vận hành":**

```
Max concurrent tasks: 10
Max tasks/second:     5.0
Rate limit window:    1 phút
Communication mode:   REST polling   (hoặc Kafka nếu vậy)
  └─ Command topic:   workflow.payment.command
  └─ Result topic:    workflow.payment.result
```

**DB/API**: `services.max_concurrent_tasks`, `max_tasks_per_second`, `kafka_command_topic`, `kafka_result_topic` — đã có.

---

#### 2.3. In-flight jobs count (đang xử lý)

Khi service có 20 worker online nhưng 0 job đang chạy → có thể worker bị lỗi và không nhận được job. Hiện tại không có cách nào thấy.

**Cần thêm vào Hero hoặc 1 stat card:**

```
Workers: 20 online / 45 slots
Jobs đang xử lý: 12 / 200 (6% capacity)
Queue đang chờ (topic): 3 job
```

**DB/API**: Có thể tính từ `jobs` table (status IN ('pending','locked') AND locked_by_service_id = X). Không cần DB mới.

---

#### 2.4. Recent errors / failure samples

Đây là thứ **thiếu trầm trọng nhất**. Khi service lỗi, DevOps phải biết:

- Lỗi gì? (message)
- Xảy ra lúc nào?
- Job key / element nào?

**Cần thêm panel "Lỗi gần đây (24h)":**

```
❌ 14:32:11  job 1234567  topic=payment-process
   java.net.SocketTimeoutException: timeout calling VNPay
   → Xem job

❌ 14:30:02  job 1234561  topic=payment-process
   org.springframework.web.client.HttpServerErrorException: 500
   → Xem job
```

**DB/API**: Query từ `jobs` table (status='failed', locked_by_service_id=X, completed_at > now-24h). Không cần DB mới. **Nên bổ sung endpoint** `GET /services/{id}/recent-failures`.

---

### 🟠 P1 — Rất nên có (nâng cao hiểu biết vận hành)

#### 2.5. Time-series metrics trên Dashboard

Sidebar hiện chỉ có health check. Cần thêm biểu đồ cho:

**Panel "Hiệu suất 7 ngày qua":**

```
Throughput (jobs/min):    [biểu đồ line]
Success rate:             98.7%  ↓ 0.3% so với tuần trước
P50 processing:           145ms
P95 processing:           1.2s
P99 processing:           4.8s
Error rate:               1.3%   ↑ 0.2%
```

**DB/API**: Cần **aggregation job mới** hoặc **query trực tiếp** từ `jobs` (nhóm theo giờ/ngày, tính percentile từ `processing_duration_ms`). Có thể dùng TimescaleDB hoặc pre-computed table `service_metrics_hourly`.

**Đây là thứ nên bổ sung DB**: bảng `service_metrics_daily` (service_id, date, total_jobs, success_count, failure_count, p50_ms, p95_ms, p99_ms) — Cronjob tổng hợp mỗi đêm.

---

#### 2.6. Process start permissions (không chỉ topic)

Hiện tại trang chỉ hiển thị **topic permission** (quyền consume job). Nhưng service còn có thể có **process permission** (quyền khởi tạo instance). Hai thứ khác nhau.

**Cần thêm 1 tab/section "Quyền khởi tạo process":**

```
Service này được phép start:
✓ order-fulfillment (v3)
✓ refund-process (v2)
✗ payment-webhook (chưa cấp)
```

**DB/API**: `service_process_permissions` — đã có table. Backend cần expose `GET /services/{id}/permissions/processes` (đã có `listProcessPermissions` trong service nhưng FE không dùng).

---

#### 2.7. Credential usage & lifecycle rõ hơn

Sidebar hiện chỉ có "active count / expiring count". Cần thêm:

**Panel Credentials chi tiết hơn:**

```
┌─────────────────────────────────────────────────┐
│ ****abc123  CI Pipeline          active         │
│   Issued: 12/03/2026  ·  Expires: 10/06/2026   │
│   Last used: 2 phút trước  ·  Requests 24h: 1.2M│
│                                    [Revoke]      │
├─────────────────────────────────────────────────┤
│ ****def456  Legacy 2025          expired        │
│   Issued: 01/01/2025  ·  Expired: 01/04/2025   │
│   Last used: 6 tháng trước                       │
└─────────────────────────────────────────────────┘
```

**DB/API**:

- "Last used" — cần **bổ sung** cột `last_used_at` trên `service_credentials`, cập nhật mỗi khi API key được verify (batch write mỗi 5 phút để tránh write nhiều).
- "Requests 24h" — cần aggregation từ `audit_logs` hoặc 1 counter riêng.

**Đây là điểm cần bổ sung DB**: `service_credentials.last_used_at TIMESTAMPTZ`.

---

#### 2.8. Audit log của service

Ai đã suspend service? Khi nào? Lý do gì? Hiện tại **không thấy gì cả**.

**Cần thêm tab "Lịch sử thao tác":**

```
14:32  12/06  admin@...   Đổi trạng thái: active → suspended
                             Lý do: "VNPay đang bảo trì"
10:15  10/06  dev@...     Cấp API key mới (label: "CI Pipeline")
09:00  08/06  dev@...     Grant 3 topic permissions
```

**DB/API**: Query `audit_logs WHERE resource_type='service' AND resource_id=X`. Đã có data, chỉ cần endpoint `GET /services/{id}/audit-log` (hoặc dùng chung `/audit-logs` với filter).

---

#### 2.9. Related incidents & jobs links

Khi service đang gặp sự cố, người dùng muốn nhảy tới xem ngay:

**Hero actions thêm:**

```
[🔗 Xem jobs đang xử lý (12)]  [⚠️ Sự cố liên quan (3)]
```

**DB/API**:

- Jobs: `GET /jobs?lockedByServiceId=X` (đã có trong job service).
- Incidents: cần **bổ sung** filter `serviceId` trong `GET /incidents` (hiện tại incident không liên kết trực tiếp với service, chỉ liên kết với job). Có thể join qua jobs.

---

### 🟡 P2 — Nice to have

#### 2.10. SDK version distribution

Nếu service có 20 worker nhưng chạy 5 phiên bản SDK khác nhau → có thể là dấu hiệu deploy chưa đồng bộ.

```
SDK versions:
  1.4.2  ██████████████████  18 pods
  1.4.1  ██                   2 pods  ⚠️ cần upgrade
```

**DB/API**: Worker metadata đã có `version`. FE chỉ cần aggregate.

---

#### 2.11. Circuit breaker / rate limit state

Nếu service đang bị throttle do exceed `maxTasksPerSecond` → cần thấy ngay.

```
⚠️ Rate limiting active
   Vượt 5.0 jobs/s trong 2 phút qua
   Current: 7.2 jobs/s
```

**DB/API**: Cần **bổ sung** logic đếm trên rate limiter adapter và expose metric.

---

#### 2.12. Upcoming maintenance / rotation

Nhắc trước khi API key hết hạn:

```
⏰ API key "CI Pipeline" sẽ hết hạn trong 7 ngày
   [Rotate now]
```

**DB/API**: Query `service_credentials WHERE expires_at BETWEEN now() AND now()+7d AND revoked_at IS NULL`. Đã có data.

---

## 3. Đề xuất layout mới cho trang Service Detail

```
┌───────────────────────────────────────────────────────────────────┐
│ ← Services                                                        │
│                                                                    │
│ Payment Service  [active] ● online          [Health Check] [Edit] │
│ payment-service · REST polling                                     │
│ Team: Payment Team · Created 12/03/2026 by admin@...              │
│ Mô tả: Xử lý thanh toán qua VNPay, Momo, ZaloPay                  │
│                                                                    │
│ [Workers: 20] [In-flight: 12/200] [Throughput: 4.8/s] [Errors 24h: 14] │
│                                                                    │
│ Actions: [Rotate Key] [Suspend] [Delete] [Logs] [Jobs] [Incidents]│
├───────────────────────────────────────────────────────────────────┤
│ Tabs: [Vận hành] [Topic Permissions] [Process Permissions]        │
│       [Credentials] [Audit Log] [Health]                          │
├───────────────────────────────────────────────────────────────────┤
│                                                                    │
│ TAB "Vận hành" (default):                                          │
│  - Hiệu suất 7 ngày (chart)                                        │
│  - Lỗi gần đây (24h) — bảng                                        │
│  - Cấu hình vận hành — read-only                                   │
│  - Worker list — bảng đầy đủ (không chỉ top 5)                     │
│                                                                    │
└───────────────────────────────────────────────────────────────────┘
```

---

## 4. Những gì CẦN bổ sung ở tầng DB / API

| #  | Item                       | DB cần bổ sung                                              | API cần bổ sung                                                      | Ưu tiên |
| -- | -------------------------- | ------------------------------------------------------------- | ---------------------------------------------------------------------- | --------- |
| 1  | Recent failures            | Không                                                        | `GET /services/{id}/recent-failures?hours=24`                        | P0        |
| 2  | In-flight jobs count       | Không                                                        | Trả thêm field trong detail response                                 | P0        |
| 3  | Kafka transport hiển thị | Không                                                        | Đã có trong detail response, FE chưa show                          | P0        |
| 4  | Owner team name hiển thị | Không                                                        | Đã có, FE chưa show                                                | P0        |
| 5  | Load limits read-only      | Không                                                        | Đã có, FE chưa show                                                | P0        |
| 6  | Process permissions tab    | Không                                                        | `GET /services/{id}/permissions/processes` (đã có service method) | P1        |
| 7  | Time-series metrics        | **Bảng `service_metrics_daily`** + Cronjob           | `GET /services/{id}/metrics?from&to`                                 | P1        |
| 8  | Credential last used       | **Cột `last_used_at`** trên `service_credentials` | Cập nhật khi verify key                                              | P1        |
| 9  | Credential usage counter   | **Bảng `credential_usage_stats`** hoặc counter      | `GET /services/{id}/credentials/{cid}/usage`                         | P1        |
| 10 | Audit log cho service      | Không (đã có`audit_logs`)                               | `GET /services/{id}/audit-log`                                       | P1        |
| 11 | Related incidents          | Không                                                        | Filter`serviceId` trong `GET /incidents`                           | P1        |
| 12 | SDK version distribution   | Không (đã có metadata)                                    | FE aggregate                                                           | P2        |
| 13 | Rate limit state           | **Bổ sung metric vào rate limiter**                   | `GET /services/{id}/rate-limit-state`                                | P2        |
| 14 | Health trend chart         | Không                                                        | Đã có data, FE cần vẽ đẹp hơn                                  | P2        |
