# Yêu cầu hệ thống Outbound Webhook — Góc nhìn người dùng

Dựa trên nền tảng Workflow Platform hiện có (BPMN/Zeebe, process definition, instance, incident, job, worker, service, self-healing, dashboard, audit log), dưới đây là yêu cầu chức năng và kịch bản sử dụng viết bằng ngôn ngữ người dùng.

---

## 1. Yêu cầu chức năng hệ thống

### Nhóm A — Đăng ký và quản lý điểm nhận

- **A1.** Người dùng có thể tạo một "điểm nhận webhook" (endpoint) bằng cách nhập: tên gợi nhớ, URL đích, mô tả, và chọn những loại sự kiện muốn nhận.
- **A2.** Người dùng có thể sửa, tạm dừng (disable), bật lại, và xóa mềm điểm nhận. Khi disable, hệ thống ngừng gửi nhưng giữ lịch sử.
- **A3.** Người dùng có thể đổi khóa ký (rotate secret) bất kỳ lúc nào khi nghi ngờ bị lộ. Khóa cũ ngừng hiệu lực ngay, khóa mới có hiệu lực tức thì — không downtime.
- **A4.** Danh sách điểm nhận hiển thị trạng thái sức khỏe: đang hoạt động, đang lỗi (fail liên tục), đã tạm dừng, số sự kiện đã gửi 24h, tỉ lệ thành công 24h.
- **A5.** Phân quyền: Platform Admin quản lý tất cả; Team Owner chỉ quản lý điểm nhận của team mình; không thấy được secret của điểm nhận thuộc team khác.

### Nhóm B — Chọn sự kiện muốn nhận

- **B1.** Người dùng chọn được loại sự kiện từ danh mục có gợi ý rõ ràng, tối thiểu gồm:
  - **Vòng đời instance**: bắt đầu, hoàn thành, bị dừng, bị hủy, bị suspend/resume
  - **Sự cố (incident)**: mở mới, được retry, được resolve, bị escalate
  - **Job**: thất bại, retry cạn
  - **User task**: được tạo, có người nhận, hoàn thành
  - **Service**: được đăng ký, kích hoạt, vô hiệu hóa
  - **Self-healing**: phát hiện failure, yêu cầu approval, remediation thành công/thất bại, BPMN review xong, performance insight mới
  - **Background job**: hoàn thành, thất bại
- **B2.** Người dùng lọc được phạm vi: chỉ nhận sự kiện của một process definition cụ thể (ví dụ "Quy trình thanh toán v3"), hoặc chỉ sự kiện thuộc team mình — không nhận tràn lan toàn environment.
- **B3.** Payload gửi đi phải **tự chứa đủ dữ liệu** để bên nhận xử lý mà không phải gọi lại API Platform — bao gồm ID, loại, tên, trạng thái, thông tin process/element, thời điểm xảy ra, và metadata ngữ cảnh.
- **B4.** Nếu người dùng chọn nhiều loại sự kiện trong 1 điểm nhận, bên nhận phân biệt được loại sự kiện qua một trường rõ ràng trong payload (ví dụ `eventType`).

### Nhóm C — Đảm bảo gửi (delivery guarantee)

- **C1.** Hệ thống đảm bảo **at-least-once**: mỗi sự kiện được gửi ít nhất 1 lần thành công tới điểm nhận, kể cả khi điểm nhận tạm thời lỗi.
- **C2.** Khi bên nhận trả lỗi (5xx) hoặc timeout, hệ thống tự động thử lại với khoảng cách tăng dần (ví dụ 30s → 2m → 10m → 1h → 6h), tối đa N lần trong khoảng thời gian giới hạn (ví dụ tối đa 24h).
- **C3.** Sự kiện không gửi được sau N lần thử sẽ vào **hàng chờ sự kiện không gửi được** (dead letter). Sự kiện **không bị mất** — người dùng có thể xem lại, sửa URL đích rồi replay thủ công.
- **C4.** Người dùng có thể replay 1 sự kiện đơn lẻ hoặc replay hàng loạt theo filter (theo điểm nhận, theo khoảng thời gian, theo loại sự kiện).
- **C5.** Mỗi sự kiện gửi đi có **idempotency key** ổn định — bên nhận dùng key này để dedupe, tránh xử lý trùng khi hệ thống retry hoặc replay.
- **C6.** Thứ tự tương đối của sự kiện trong cùng một process instance được bảo toàn (bên nhận có thể xử lý tuần tự nếu cần).

### Nhóm D — Bảo mật phía bên nhận

- **D1.** Bên nhận phải xác thực được webhook thực sự đến từ Platform, không phải kẻ giả mạo — thông qua chữ ký số đi kèm mỗi request.
- **D2.** Bên nhận phải chống được tấn công replay — webhook đến trễ quá ngưỡng cho phép (ví dụ 5 phút) bị reject, dù chữ ký hợp lệ.
- **D3.** Secret dùng để ký chỉ hiển thị **một lần duy nhất** khi tạo hoặc khi rotate. Sau đó UI chỉ hiển thị prefix (ví dụ `whsec_ab12...`) để đối soát.
- **D4.** Secret được lưu trong hệ thống ở dạng **không thể đọc ngược** — kể cả người có quyền truy cập DB trực tiếp.
- **D5.** Mỗi điểm nhận có secret riêng — secret của điểm nhận A không dùng để giả mạo webhook của điểm nhận B được.
- **D6.** (Tuỳ chọn) Người dùng giới hạn được danh sách IP bên nhận mong muốn — hệ thống có thể gắn thông tin này vào header để bên nhận đối soát.

### Nhóm E — Vận hành và debug

- **E1.** Người dùng xem được **lịch sử từng lần gửi**: thời điểm, HTTP status bên nhận trả về, response body (rút gọn), thời gian phản hồi, là lần thử thứ mấy, kết quả (thành công / thất bại / đang chờ retry / vào dead letter).
- **E2.** Người dùng bấm "Test" để gửi một sự kiện mẫu tới URL đích — nhận phản hồi ngay: HTTP status, thời gian, chữ ký có verify được ở bên nhận hay không (nếu bên nhận trả verify error).
- **E3.** Người dùng filter/tìm kiếm được log theo: trạng thái, khoảng thời gian, loại sự kiện, ID sự kiện gốc, HTTP status.
- **E4.** Hệ thống tự động **cảnh báo** (qua notification hiện có) khi một điểm nhận có tỉ lệ lỗi cao trong 15 phút gần nhất — tránh im lặng khi bên nhận chết.
- **E5.** Điểm nhận fail liên tục vượt ngưỡng (ví dụ 100 lần liên tiếp, hoặc 24h không thành công lần nào) tự động **tạm dừng** và gửi cảnh báo cho team owner — tránh lãng phí tài nguyên retry vào URL chết.
- **E6.** Người dùng xem được metrics của từng điểm nhận: số sự kiện gửi (24h/7d), tỉ lệ thành công, p95 latency, số lần retry, số sự kiện trong dead letter, thời gian chờ lâu nhất trong hàng chờ retry.
- **E7.** Người dùng export được lịch sử delivery ra CSV để phân tích ngoài.

### Nhóm F — Phi chức năng (production-grade)

- **F1.** **Cách ly lỗi**: một điểm nhận chết hoặc chậm **không** làm chậm, không chặn luồng chính của Platform (start instance, complete job, retry incident...) — dispatch phải bất đồng bộ.
- **F2.** **Bền vững**: sự kiện đã phát sinh phải được lưu lại **trước khi** trả kết quả thành công cho caller — restart Platform không mất event.
- **F3.** **Scale độc lập**: tăng số điểm nhận hoặc tăng tải sự kiện không cần scale toàn bộ Platform theo tỉ lệ tuyến tính.
- **F4.** **Phiên bản payload**: payload có trường `schemaVersion` để bên nhận xử lý tương thích khi Platform nâng cấp. Thay đổi breaking phải tăng version.
- **F5.** **Rate limit per receiver**: giới hạn số request/giây tới 1 điểm nhận (cấu hình được) — tránh làm sập bên nhận khi Platform bùng nổ sự kiện.
- **F6.** **Audit trail**: mọi thao tác tạo/sửa/rotate/disable/xóa/replay đều ghi vào Audit Log hiện có.

---

## 2. Kịch bản người dùng muốn sử dụng

### Kịch bản 1 — Anh Minh (Team Lead "Thanh toán") muốn nhận cảnh báo Slack khi incident mở

> **Bối cảnh:** Team Thanh toán vận hành 3 quy trình BPMN. Khi incident mở, anh Minh không muốn ngồi chờ dashboard — anh muốn Slack channel `#payment-ops` tự động ping.
>
> **Anh Minh làm:**
> 1. Vào Platform → Outbound Webhook → Tạo điểm nhận mới.
> 2. Đặt tên: "Slack — Payment Ops Incidents". Chọn URL webhook Slack.
> 3. Chọn sự kiện: "Incident mở mới", phạm vi: chỉ 3 process definition của team Thanh toán.
> 4. Hệ thống hiển thị 1 lần secret — anh Minh copy vào cấu hình Slack app (nếu Slack cần verify).
> 5. Bấm "Test" — Slack nhận được tin nhắn mẫu ngay, anh Minh xác nhận OK.
>
> **Kết quả:** Mỗi khi incident mở trên quy trình của team, sau ≤ 5 giây Slack nhận được tin nhắn có: tên quy trình, element bị lỗi, loại lỗi, số instance bị ảnh hưởng, link tới dashboard incident. Không có incident nào bị bỏ sót — kể cả khi Slack tạm thời down (hệ thống retry).

### Kịch bản 2 — Chị Lan (Process Owner) muốn đồng bộ trạng thái instance sang Data Warehouse

> **Bối cảnh:** Công ty chị Lan có Data Warehouse tổng hợp dữ liệu vận hành từ nhiều nguồn. Chị muốn mỗi khi instance của quy trình "Xử lý đơn hàng" thay đổi trạng thái (bắt đầu, hoàn thành, hủy), DW có record mới.
>
> **Chị Lan làm:**
> 1. Tạo điểm nhận "DW — Order Fulfillment". URL do team DW cung cấp.
> 2. Chọn sự kiện: "Instance bắt đầu", "Instance hoàn thành", "Instance bị hủy". Phạm vi: đúng quy trình "Xử lý đơn hàng".
> 3. Không cần test thủ công — đợi instance đầu tiên chạy, vào xem log delivery: HTTP 200, latency 45ms, payload đúng schema DW mong đợi.
>
> **Kết quả:** DW nhận được sự kiện với đầy đủ: `instanceId`, `businessKey` (mã đơn hàng), `processDefinitionId`, `status`, `startTime`, `endTime`. Nếu DW bảo trì và trả 503 trong 2 giờ, hệ thống retry với backoff — DW bật lại thì các sự kiện trong 2h vẫn đến đủ. Nếu DW sập > 24h, sự kiện vào dead letter, chị Lan nhận cảnh báo và replay thủ công sau.

### Kịch bản 3 — Anh Tùng (Dev hệ thống CRM) implement receiver và verify chữ ký

> **Bối cảnh:** Anh Tùng nhận yêu cầu tích hợp webhook từ Platform vào CRM. Anh cần đảm bảo **chỉ** webhook thật từ Platform được xử lý — không bị kẻ xấu giả mạo gửi event giả.
>
> **Anh Tùng làm:**
> 1. Platform Admin tạo điểm nhận, gửi cho anh Tùng: URL nhận + secret (qua kênh an toàn 1 lần).
> 2. Anh Tùng implement receiver: mỗi request đến, anh verify chữ ký số bằng secret; kiểm tra timestamp không cũ quá 5 phút; nếu cả 2 OK → xử lý, ngược lại trả 401.
> 3. Bật endpoint của mình, đợi event thật. Log thấy: 1 request bị reject vì timestamp cũ (kẻ tấn công replay từ log cũ của anh Tùng) — chữ ký vẫn khớp nhưng bị chặn đúng.
> 4. Anh Tùng thấy 1 event trùng idempotency key (hệ thống Platform retry sau timeout) — receiver dedupe bằng key, không xử lý 2 lần.
>
> **Kết quả:** CRM chỉ xử lý webhook thật, không bị replay, không xử lý trùng. Anh Tùng không cần hỏi lại Platform team bất kỳ thông tin gì — schema payload có tài liệu, `schemaVersion` rõ ràng.

### Kịch bản 4 — Chị Hà (On-call) xử lý khi điểm nhận chết

> **Bối cảnh:** 2h sáng, hệ thống CRM của đối tác bảo trì, không phản hồi webhook. Chị Hà là người trực.
>
> **Diễn biến:**
> 1. Hệ thống tự cảnh báo vào kênh on-call: "Điểm nhận 'DW — Order Fulfillment' fail 47 lần liên tiếp trong 30 phút, đã vào dead letter 12 sự kiện, đang chờ retry: 35 sự kiện."
> 2. Chị Hà vào dashboard Outbound Webhook → xem điểm nhận đó → thấy rõ: 100% HTTP 503, không có response body, đối tác đang bảo trì.
> 3. Chị Hà tạm dừng điểm nhận để không tiếp tục retry vô ích. Sự kiện tiếp tục được giữ trong dead letter.
> 4. Sáng ra, đối tác báo bảo trì xong. Chị Hà bật lại điểm nhận, bấm "Replay all dead letter" trong khoảng thời gian bảo trì.
> 5. Toàn bộ 47 sự kiện trong 2h bảo trì được gửi lại, đối tác nhận đủ, không mất event nào.
>
> **Kết quả:** Không có dữ liệu mất. Chị Hà không phải viết script thủ công. Audit log ghi lại toàn bộ hành động của chị (disable, replay) để compliance có thể kiểm tra sau.

### Kịch bản 5 — Anh Minh nghi lộ secret, cần rotate ngay

> **Bối cảnh:** Anh Minh thấy log Slack có request lạ gửi tới webhook URL nội bộ của team — nghi ngờ secret bị lộ.
>
> **Anh Minh làm:**
> 1. Vào Outbound Webhook → chọn điểm nhận → bấm "Rotate secret".
> 2. Hệ thống hiển thị secret mới 1 lần, ghi audit log: "Rotate secret bởi Minh, lý do: suspected leak".
> 3. Anh Minh cập nhật secret mới vào cấu hình Slack app.
> 4. Secret cũ bị vô hiệu **ngay lập tức** — request giả mạo với secret cũ bị reject 401 (kể cả khi đang trong queue retry).
>
> **Kết quả:** Không downtime. Các sự kiện đang chờ retry với secret cũ được **tự động ký lại** với secret mới trước khi gửi. Không sự kiện nào bị mất vì rotate.

### Kịch bản 6 — Self-healing Agent đề xuất remediation, cần approval qua Slack

> **Bối cảnh:** Self-healing Agent phát hiện một failure, đề xuất action HIGH risk (terminate instance). Cần operator approve.
>
> **Diễn biến:**
> 1. Agent gọi `execute_action` → PolicyGate trả NEED_APPROVAL → hệ thống emit event `selfhealing.approval.requested` chứa: failureId, runId, actionType, params, approve URL, expiresAt.
> 2. Điểm nhận Slack của team nhận event → hiển thị card với 2 nút "Approve" / "Reject" (link trỏ về approve URL).
> 3. On-call bấm Approve → Platform thực thi → emit event `selfhealing.remediation.executed`.
> 4. Điểm nhận Slack nhận event thứ 2 → cập nhật card: "Approved bởi Hà, executed lúc 03:12, kết quả: SUCCESS".
>
> **Kết quả:** Self-healing và outbound webhook phối hợp tự nhiên — operator thấy được toàn bộ vòng đời trên Slack, không phải mở dashboard.

### Kịch bản 7 — Compliance cần audit toàn bộ delivery 90 ngày

> **Bối cảnh:** Kiểm toán nội bộ yêu cầu bằng chứng: "Mọi thay đổi trạng thái process thanh toán trong Q3 có được gửi tới hệ thống downstream không?"
>
> **Compliance làm:**
> 1. Vào Audit Log → filter action `webhook.delivered` → filter resource = quy trình "Thanh toán".
> 2. Export CSV: 12.847 sự kiện, mỗi dòng có: eventId, timestamp, receiver URL, HTTP status, attempt count, idempotency key.
> 3. Đối chiếu với DB downstream: đủ 12.847 record với cùng idempotency key.
>
> **Kết quả:** Có bằng chứng end-to-end. Compliance không phải hỏi dev, không phải chạy query DB — UI có sẵn export.

### Kịch bản 8 — Team mới onboard, muốn nhận sự kiện nhưng chưa có receiver

> **Bối cảnh:** Team Sales vừa tham gia Platform, muốn nhận sự kiện user task completed nhưng chưa code receiver.
>
> **Team Sales làm:**
> 1. Tạo điểm nhận với URL tạm — dùng dịch vụ như webhook.site hoặc requestbin để kiểm tra payload.
> 2. Chọn sự kiện "User task completed".
> 3. Bấm Test → thấy payload mẫu đầy đủ ngay trên UI của webhook.site → thiết kế schema receiver.
> 4. Sau khi code xong receiver, đổi URL sang production URL.
>
> **Kết quả:** Onboard nhanh, không cần Platform team support. Test endpoint có sẵn để verify trước khi trỏ production.

---

Đây là bộ yêu cầu làm cơ sở để thiết kế kiến trúc và triển khai. Khi anh/chị xác nhận bộ yêu cầu này (hoặc bổ sung/điều chỉnh), tôi sẽ trình bày **bản thiết kế kỹ thuật đầy đủ** — schema migration, state machine delivery, worker retry, security model, và lộ trình implement một mạch tới production.