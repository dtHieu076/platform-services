
# Báo cáo việc cần làm — Self-healing Workflow Platform

Dựa trên `self-healing-workflow-guide.md` và đối chiếu với 3 codebase hiện tại (core / sdk / frontend), dưới đây là danh sách việc cần làm, **không đi vào chi tiết code**.

---

## 0. Việc bắt buộc trước tiên — Phase 0: Khám phá

Trước khi triển khai bất kỳ lát cắt nào, agent phải chạy Phase 0 (mục 15 của guide): đọc codebase, lập báo cáo trả lời các câu hỏi về job stream, WebSocket protocol, nơi gắn flight recorder, DB/audit/auth, phiên bản Zeebe, UI hiện có, cách build/test. Kèm **bản đồ khoảng cách (gap map)** so với tài liệu và danh sách giả định A1–A5 đã xác minh/bác bỏ.

---

## 1. CORE (Spring Boot platform)

### 1.1. Module mới — Failure Lifecycle

- **Entity `Failure`** + **`FailureState`**: vòng đời 7 trạng thái `DETECTED → TRIAGED → AWAITING_APPROVAL → REMEDIATING → VERIFYING → RESOLVED` (rẽ `ESCALATED`).
- **`Fingerprint` service**: chuẩn hóa message lỗi (bỏ ID/timestamp/số ngẫu nhiên) + hash tổ hợp (element, loại lỗi, job type, phiên bản process/worker).
- **`FailureDetector`** + các detector con: `JOB_FAILED`, `INCIDENT`, `STUCK`, `WORKER_SILENT`.
- **`FailureStore`** + **`FailureRepository`**: lưu Failure, danh sách instance ảnh hưởng, tham chiếu Context Pack đã che, chẩn đoán, tác động, timeline.
- **`FailureLifecycleService`**: mọi chuyển trạng thái ghi audit; không cho RESOLVED nếu chưa qua VERIFYING; mỗi Failure chỉ 1 Remediation Run active.

> Có thể tái dùng khái niệm `IncidentEntity` hiện có nhưng **không** dùng lại bảng incident — Failure là đối tượng rộng hơn (gồm cả lỗi không sinh incident Zeebe).

### 1.2. Module mới — Error Catalog

- **Entity `ErrorCatalogEntry`**: mã, phạm vi (workflow hoặc job type), điều kiện khớp, ý nghĩa nghiệp vụ, người chịu trách nhiệm, mức độ, SLA, kế hoạch xử lý, chính sách tự động, nguồn gốc (thủ công / AI đề xuất + người duyệt).
- **`CatalogMatcher`**: xác định, kiểm thử được; khớp theo mã lỗi, mẫu message, hoặc điều kiện trên biến.
- **`CatalogSuggestionService`**: sau khi Failure RESOLVED, đề xuất mục catalog mới (bằng rule hoặc LLM) — chờ người xác nhận.

### 1.3. Nâng cấp Flight Recorder (tận dụng jobgateway + Zeebe export)

- **`JobRecord`** mở rộng: thời điểm job xuất hiện/kích hoạt/giao cho worker/worker nhận/hoàn thành; metadata payload (không lưu full payload mặc định); kết quả worker trả; biến worker ghi ngược + job nguồn; sự kiện phiên WebSocket (kết nối/ngắt/heartbeat/độ trễ ack).
- **`WorkerSessionEventCollector`**: chuẩn hóa sự kiện phiên từ `WorkerSessionRegistry` thành sự kiện thống nhất.
- **`ChangeEventRecorder`**: ghi deploy process mới, đổi version worker, đổi cấu hình/secret — dùng cho Evidence "tương quan với thay đổi".
- **`StatBucket`** + worker tổng hợp định kỳ theo (process, element, job type, thời gian): số job, số lỗi, phân vị thời lượng → nuôi baseline cho STUCK và "trước/sau thay đổi" (thay Prometheus).

### 1.4. Module mới — Context Builder + Evidence Extractors

- **`ContextBuilder`**: công thức ngữ cảnh theo từng loại lỗi (mục 8.5 của guide) — chỉ thu đúng nhóm cần, không thu tất cả.
- **`EvidenceExtractor`** theo nhóm Finding tối thiểu:
  - Lệch kiểu/cấu trúc dữ liệu so với lần thành công gần nhất.
  - Khác biệt so với lần thành công gần nhất (chỉ phần khác).
  - Tương quan với thay đổi (deploy/version/config).
  - Thống kê blast radius (số instance/job cùng fingerprint, phân bố theo version/worker).
  - Mẫu retry (tạm thời vs cố định).
  - Dấu hiệu im lặng (job giao lại lặp lại, worker mất heartbeat).
  - Lỗi tương tự trong quá khứ + kết quả xử lý.
- Mỗi Finding có **ID**, nội dung ngắn, tham chiếu dữ liệu gốc.
- **`ContextPackBuilder`**: nén ngữ cảnh (gộp stack trace/log lặp, giữ khóa/kiểu/mẫu giá trị JSON lớn, cắt cửa sổ log, gửi đại diện khi nhiều instance) + **ngân sách token cấu hình** (~4.000–8.000).

### 1.5. Module mới — Sensitive Data Redaction

- **`SensitiveDataRedactor`**: che PII/secret trước khi vào Context Pack; chế độ mặc định an toàn (regex tên trường phổ biến) khi developer chưa khai báo.
- **`RedactionAudit`**: ghi audit mỗi lần gửi ra LLM (gửi gì đã che, tới đâu, lúc nào).

### 1.6. Module mới — LLM Gateway

- **`LlmGatewayPort`** + adapter tương thích chuẩn OpenAI (dùng được nhiều dịch vụ + model cục bộ).
- **`LlmBudget`** (token/số lần/thời gian), timeout, cache theo fingerprint+ngữ cảnh, đo lường (số lần gọi, độ trễ, chi phí ước tính, tỷ lệ đầu ra hợp lệ).
- **`LlmCallLog`**.
- **`LlmDiagnoser`**: input Context Pack; output schema cố định (nguyên nhân khả dĩ, Evidence ID, độ tin cậy, hành động đề xuất từ allowlist, đề xuất mục catalog, diễn giải nghiệp vụ).
- **`LlmOutputValidator`**: sai schema → retry giới hạn → escalate; Evidence ID không tồn tại → bác bỏ; hành động ngoài allowlist → bác bỏ.
- **Feature flag** bật/tắt AI; **degraded mode** (AI tắt → Detector + Catalog + hành động theo catalog + webhook + UI vẫn chạy).

### 1.7. Module mới — Policy Engine + Action Executor

- **`PolicyGate`**: tự động chỉ khi độ tin cậy cao + blast radius thấp + catalog cho phép; ngân sách phục hồi mỗi Failure (số lần thử, tổng thời gian); idempotency; dry-run.
- **`ActionAllowlist`** + executor con: Retry, Sửa biến rồi resolve, Hủy instance, Modify, Compensation, Gọi webhook tùy biến, Escalate — **tất cả thao tác ghi lên Zeebe/worker phải qua Policy Gate**.
- **`RemediationOrchestrator`**: chuỗi notify → approve → execute → verify → record. Cân nhắc 2 hướng (mục 12): chạy trên chính Zeebe (mô hình hóa như workflow) **hoặc** máy trạng thái nội bộ trước — cần hỏi chủ dự án.
- **`VerificationService`**: chỉ RESOLVED khi có bằng chứng quy trình thực sự tiến triển (job hoàn thành, instance qua element lỗi, incident không tái diễn trong khoảng quan sát).

### 1.8. Nâng cấp Notification Hub (tận dụng module `notification` hiện có)

- Wire sự kiện `failure.detected`, `failure.diagnosed`, `approval.requested`, `remediation.succeeded/failed`, `failure.resolved` vào outbound webhook hiện có.
- **HMAC per-endpoint**, **delivery log**, retry backoff, **token duyệt một lần có thời hạn**, xác thực callback.
- Nội dung thông báo bằng ngôn ngữ nghiệp vụ + template cho Slack/Teams/email.

### 1.9. REST API cho Admin UI

- API: Failure list/detail, transition (approve/reject/retry), Catalog CRUD + test-match + approve AI-suggestion, Config (policy, LLM, webhook, sensitive declaration), Analytics (MTTR, auto-fix rate, LLM calls over time).
- **Phân quyền**: xem / duyệt / quản trị catalog / quản trị hệ thống.

### 1.10. Hạ tầng đánh giá (mục 17)

- **Fault injection framework** chèn ~10 loại lỗi có ground truth.
- Đo: MTTD, MTTR, safe auto-fix rate, diagnosis accuracy, wrong actions (**mục tiêu 0**), LLM calls over time, silent errors detected.
- Baseline so sánh: thủ công qua UI (kiểu Operate) và chỉ retry tự động.

### 1.11. Kênh kéo log worker (mục 8.4)

- Thêm **command WebSocket** từ platform → worker: "trả log của job X trong khoảng Y", nhận response và lưu.

---

## 2. SDK (Java SDK cho worker)

### 2.1. Ring buffer log theo từng job

- **`JobLogBuffer`** (in-memory, ring buffer N dòng, gắn job key).
- **`JobContextCapture`**: ghi log/stack trace theo đúng job đang xử lý, không thu toàn bộ stdout.

### 2.2. Báo lỗi kèm ngữ cảnh có cấu trúc

- Mở rộng `WsMessage.Fail`: thêm **`stackTrace` có cấu trúc** + **`logLines` (N dòng cuối của đúng job đó)** + **`durationMs`**.
- Phân biệt rõ `Fail` (lỗi kỹ thuật) vs `BpmnError` (lỗi nghiệp vụ) — hiện đã có, giữ nguyên, chỉ bổ sung payload.

### 2.3. Xử lý "pull context" từ platform

- Thêm loại message **incoming** mới: `ContextPullRequest { jobKey, fromTs, toTs }`.
- Handler trả log của job X trong khoảng thời gian từ ring buffer → outgoing `ContextPullResponse`.
- Nếu job đã ra khỏi ring buffer → trả empty + lý do.

### 2.4. Giữ đúng nguyên tắc bảo mật

- Log gửi về phải qua **redactor** trước khi gửi (dùng chung policy với core, hoặc core che sau khi nhận — chốt với chủ dự án).
- Không log stack trace chứa secret.

### 2.5. Ghi nhận sự kiện phiên

- SDK gửi sự kiện: kết nối, ngắt, mất heartbeat, độ trễ ack — phục vụ `WORKER_SILENT`.

> Hiện SDK đã có `WsMessage`, `WebSocketJobStream`, `JobDispatcher`, `HeartbeatLoop`, `GracefulShutdown` — **chỉ cần mở rộng**, không viết lại.

---

## 3. FRONTEND (Angular)

### 3.1. Màn hình mới — Failure Inbox

- Danh sách Failure **đã gom nhóm theo fingerprint**, sắp theo mức độ + nguy cơ vi phạm SLA.
- Bộ lọc: quy trình, trạng thái, loại.
- Hiển thị nhanh: fingerprint, số instance ảnh hưởng, trạng thái, nguồn chẩn đoán (catalog/AI), badge AI (nếu do AI).

### 3.2. Màn hình mới — Failure Detail

Bắt buộc có (mục 13):

- **Giải thích bằng ngôn ngữ nghiệp vụ** + **tác động** (số instance, khóa nghiệp vụ, SLA nguy cơ).
- **Nguyên nhân khả dĩ** kèm **độ tin cậy** và **nhãn nguồn** (catalog hay AI).
- **Bằng chứng**: danh sách Findings + đoạn trích thô, **mở được dữ liệu gốc** (evidence viewer).
- **Hành động đề xuất** + nút **Duyệt** / **Từ chối** / **Escalate**.
- **Ca tương tự trước đây** + kết quả.
- **Lịch sử trạng thái** (timeline).

### 3.3. Màn hình mới — Process Map (heatmap lỗi)

- Tận dụng `BpmnViewerComponent` hiện có + overlay:
  - Tiến độ instance theo element.
  - **Heatmap mật độ lỗi** trên element.
  - Click vào vị trí lỗi → mở Failure tương ứng.

### 3.4. Màn hình mới — Error Catalog Editor

- Tạo/sửa mục catalog (điều kiện khớp, ý nghĩa nghiệp vụ, người chịu trách nhiệm, mức độ, SLA, kế hoạch xử lý, chính sách tự động).
- **Hàng đợi mục do AI đề xuất** đang chờ duyệt.
- **Test-match**: chạy thử mẫu khớp trên các Failure đã có.

### 3.5. Màn hình mới — Config & Analytics

- **Cấu hình**: webhook + delivery log, chính sách (Policy Gate), cấu hình LLM (provider, model, budget), khai báo dữ liệu nhạy cảm.
- **Phân tích**: biểu đồ **MTTR**, **tỷ lệ tự xử lý**, **số lần gọi LLM theo thời gian**, audit log.

### 3.6. Luồng duyệt remediation

- UI duyệt hành động (từ trang chi tiết hoặc từ callback webhook đính kèm link token một lần).
- Xem trước hiệu ứng (dry-run) trước khi duyệt.
- Hiển thị kết quả xác minh sau khi thực thi.

### 3.7. Yêu cầu chung

- **Nhãn rõ ràng cho nội dung do AI sinh ra** — trên Failure Detail, Catalog suggestion, v.v.
- **Luôn cho phép xem bằng chứng gốc**.
- **Phân quyền theo vai trò**: xem / duyệt / quản trị catalog / quản trị hệ thống.
- **Feature flag bật/tắt AI** + UI hiển thị **degraded mode** rõ ràng (AI tắt → vẫn thấy Failure + Findings + hành động theo catalog).
- **Tận dụng `RealtimeService`** để đẩy sự kiện `failure.detected`, `remediation.succeeded` realtime.

---

## 4. Ghi chú ưu tiên (theo mục 15 của guide)

- **Phase 1 (không AI) — ưu tiên**: Failure lifecycle + Detector + Fingerprint + Catalog + Action Retry/Escalate + outbound webhook + Failure Inbox/Detail cơ bản + Process Map đánh dấu lỗi + audit. Đây là phần **phải xong trước**.
- **Phase 2 (AI)**: Context Builder + Evidence Extractors + LLM Gateway + Diagnoser + Policy Gate + duyệt + xác minh + đề xuất catalog + redaction + degraded mode.
- **Phase 3 (cắt trước nếu thiếu thời gian)**: STUCK/WORKER_SILENT theo baseline, chính sách tự động theo confidence+blast radius, trang phân tích nâng cao, MCP server, playground.

**Không được cắt**: bước xác minh và Policy Gate — kể cả khi cắt Phase 3.

---

## 5. Câu hỏi phải hỏi chủ dự án trước khi bắt tay (mục 20)

Các quyết định ảnh hưởng kiến trúc, agent **không được tự quyết**:

1. Phiên bản Zeebe/Camunda + hướng license khi public.
2. Lỗi không thuộc job lấy qua API cluster hay exporter.
3. Worker SDK tự viết hay dùng client có sẵn; có bắt buộc qua platform không.
4. DB hiện tại + có sẵn migration/audit/phân quyền chưa.
5. Nhà cung cấp LLM mặc định + model cục bộ ưu tiên.
6. **Remediation chạy trên Zeebe hay máy trạng thái nội bộ trước** (mục 12).
7. Kênh thông báo ưu tiên: Slack / Teams / email / webhook tổng quát.
8. Ngôn ngữ giao diện và ngôn ngữ đầu ra của LLM (Việt / Anh / cả hai).
9. Quỹ thời gian còn lại và phạm vi có thể cắt.

---

**Tóm 1 dòng cho từng bên:**

- **Core**: thêm Failure lifecycle + Detector + Fingerprint + Catalog + Context Builder/Evidence + LLM Gateway + Policy Gate + Action Executor + Verification; nâng Flight Recorder và Notification.
- **SDK**: ring buffer log per job, gửi Fail kèm stack trace + log tail, nhận pull-context request từ platform, báo sự kiện phiên.
- **Frontend**: Failure Inbox, Failure Detail (bằng chứng + duyệt), Process Map heatmap, Error Catalog Editor, Config & Analytics, nhãn AI + degraded mode + phân quyền.
