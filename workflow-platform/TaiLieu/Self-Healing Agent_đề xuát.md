# BÁO CÁO ĐÁNH GIÁ & ĐỀ XUẤT MỞ RỘNG PHẠM VI AGENT

**Dự án:** Workflow Platform — Self-Healing Agent
**Mục đích:** Đánh giá phạm vi hữu ích hiện tại của agent và đề xuất hướng mở rộng
**Đối tượng:** Nhóm nghiên cứu / hội đồng đánh giá

---

## 1. Tóm tắt điều hành

Agent hiện tại của nền tảng là một **hệ thống phản ứng sự cố tự động** (reactive incident responder) hoạt động tốt về mặt kỹ thuật, với kiến trúc được thiết kế cẩn trọng: policy gate, verification dựa trên dữ liệu thực, approval flow có kiểm soát, và khả năng mở rộng action set.

Tuy nhiên, đánh giá thẳng thắn cho thấy agent đang **gặp vấn đề về phạm vi hữu ích**, không phải về chất lượng kỹ thuật. Agent chỉ xuất hiện sau khi sự cố đã xảy ra, chỉ tác động lên process instance, và không sinh ra artifact mới nào cho người dùng. Điều này khiến agent trở thành một công cụ "cứu hỏa" hữu ích nhưng không tạo được giá trị khác biệt rõ rệt so với thao tác thủ công.

Báo cáo đề xuất mở rộng agent theo ba trục — **trigger point**, **artifact**, và **đối tượng tác động** — với danh sách ưu tiên cụ thể và tiêu chí đo lường "wow factor" thực sự thay vì đo bằng số lượng tool.

---

## 2. Phạm vi hiện tại của Agent

### 2.1. Bản chất hệ thống hiện tại

Agent hiện tại là một **first-aid responder** cho bốn loại runtime failure:

| Loại failure     | Trigger                                     |
| ----------------- | ------------------------------------------- |
| `JOB_FAILED`    | Job thất bại sau khi hết retry           |
| `INCIDENT`      | Zeebe incident mở                          |
| `STUCK`         | Element vượt quá p95 × hệ số baseline |
| `WORKER_SILENT` | Worker heartbeat ngừng                     |

Agent chỉ được kích hoạt **sau khi** `FailureDetector` phát hiện các signal này. Khi chạy, agent:

1. Điều tra nguyên nhân bằng cách đọc log, biến, timeline, change events, baseline
2. Đề xuất hành động (retry, update variable, terminate instance, move token, gọi webhook)
3. Chạy qua `PolicyGate` để quyết định AUTO / NEED_APPROVAL / DENY
4. Kiểm chứng kết quả bằng `check_success_criteria` trên dữ liệu thực
5. Sinh báo cáo cuối cùng hoặc handoff cho người vận hành

### 2.2. Các điểm mạnh kỹ thuật cần bảo tồn

Cần khẳng định rõ: agent hiện tại **không yếu về kỹ thuật**. Các quyết định thiết kế sau đây là điểm mạnh cần giữ nguyên khi mở rộng:

- **Verification dựa trên dữ liệu thực** — không tin vào lời LLM tự báo "đã xong"
- **Phân biệt PASS / FAIL / UNKNOWN** — UNKNOWN không được coi là thành công
- **Policy gate đa tầng** — autonomy level, risk tier, blast radius, precedent
- **Approval flow có HMAC và token một lần**
- **Redaction PII/secret** ở mọi output trả về LLM
- **Tool registry có thể mở rộng** mà không đổi tool count (execute_action pattern)

Những điểm này là nền tảng để mở rộng, không phải để thay thế.

---

## 3. Vấn đề cốt lõi: Phạm vi hẹp

### 3.1. Chẩn đoán

Agent hiện tại **không thiếu kỹ thuật — nó thiếu phạm vi**. Nó giống như một cỗ máy tinh xảo nhưng chỉ dùng để bật đèn. Ba hạn chế chính:

#### Hạn chế 1 — Chỉ phản ứng, không chủ động

Agent chỉ xuất hiện khi sự cố đã xảy ra. Người dùng không bao giờ thấy agent "ở đó" trước khi họ gặp vấn đề. Cảm giác người dùng nhận được: "cứu hỏa" — không phải "trợ lý".

Hệ quả: nếu nền tảng ít sự cố, agent gần như không xuất hiện. Người dùng quên nó tồn tại. Không ai bật API key.

#### Hạn chế 2 — Chỉ tác động ở tầng instance

Agent chỉ đọc/sửa process instance, biến, token, incident. Nó **không chạm vào**:

- File BPMN (design-time artifact)
- Config (topic retry, service concurrency)
- Deployment (version mới)
- Infrastructure (worker version, resource)

Hệ quả: agent không thể trả lời câu hỏi **"tại sao hệ thống lại có lỗi này"** ở mức thiết kế hay cấu hình. Nó chỉ có thể chữa triệu chứng.

#### Hạn chế 3 — Không sinh artifact mới

Output của agent là **status + report text**. Nó không tạo ra:

- Documentation
- Test case
- Đề xuất thay đổi BPMN có thể áp dụng
- Playbook tái sử dụng
- Báo cáo sự cố cho quản lý

Hệ quả: người dùng không nhận được giá trị **cộng dồn**. Mỗi lần agent chạy là một lần từ đầu. Giá trị không tích lũy.

### 3.2. Vì sao phạm vi này không tạo được "wow factor"

Nguyên tắc quan trọng: **Wow không đến từ việc agent làm nhanh hơn việc người dùng vẫn làm được. Wow đến từ việc agent làm được việc người dùng KHÔNG THỂ tự làm.**

Phân tích so sánh:

| Người dùng tự làm được | Người dùng KHÔNG tự làm được                                                                     |
| ------------------------------ | --------------------------------------------------------------------------------------------------------- |
| Retry một job fail            | Đọc 50 job fail trong 24 giờ, tìm pattern chung, đề xuất một fix gốc                             |
| Sửa một biến                | So sánh shape biến giữa 100 instance thành công và 100 instance fail để tìm type drift           |
| Deploy BPMN                    | Đọc 200 dòng BPMN XML, phát hiện 5 anti-pattern trước khi deploy                                   |
| Xem log một job               | Nối log job + log worker + timeline instance + change event + baseline để tìm tương quan nhân quả |

Agent hiện tại chỉ mạnh ở cột trái (retry nhanh, tự động). Nhưng cột trái là **commodity** — bất kỳ công cụ nào cũng làm được. Cột phải mới là nơi agent thực thụ tạo giá trị, và hiện tại agent chưa chạm tới.

### 3.3. Hệ quả kinh tế

Nếu agent không tạo giá trị khác biệt, người dùng sẽ:

- Không bật API key → agent không chạy
- Hoặc bật nhưng không dùng thường xuyên → chi phí LLM không đáng
- Hoặc bật, dùng một lần, rồi tắt → one-time curiosity

Cả ba đều dẫn đến cùng kết quả: agent trở thành tính năng "có cũng được, không có cũng được".

---

## 4. Nguyên tắc mở rộng

Trước khi đề xuất cụ thể, cần thống nhất ba nguyên tắc định hướng:

### Nguyên tắc 1 — Mở rộng theo trigger và artifact, không theo tool count

100 tool không bằng 1 tool giải quyết được vấn đề người dùng thực sự đau. Số lượng tool không phải thước đo giá trị. Thước đo là: agent xuất hiện ở đâu, sinh ra cái gì, người dùng có dùng lại không.

### Nguyên tắc 2 — Mỗi domain mới là một agent riêng, không nhồi vào agent hiện tại

Nếu nhồi 10 domain vào một agent:

- Prompt bloat
- Tool count nổ
- Model chọn sai tăng
- Không đánh giá (evaluate) nổi

Thay vào đó: tách thành nhiều agent chuyên biệt (BPMN Review Agent, Performance Watch Agent, Incident Response Agent), chia sẻ hạ tầng chung (session manager, policy gate, criteria library, tool registry base).

### Nguyên tắc 3 — Giữ nguyên triết lý "verified suggestion"

Wow không đến từ "tự động hoàn toàn". Wow đến từ "đề xuất thông minh + người dùng giữ quyền quyết định". Mọi đề xuất của agent phải đi qua policy gate, phải có verification, phải có đường approve/reject. Đây là điểm khác biệt của hệ thống so với "chatbot wrapper LLM" thông thường — và là điểm mạnh cần bảo vệ, không phải điểm yếu cần phá.

---

## 5. Đề xuất mở rộng theo ba trục

### Trục A — Mở rộng trigger point

Mục tiêu: agent xuất hiện ở nhiều thời điểm hơn trong vòng đời vận hành, không chỉ sau khi sự cố.

#### A1. BPMN Design Review (ưu tiên 1)

**Trigger:** người dùng deploy BPMN mới hoặc lưu draft trong designer.

**Agent làm gì:**

- Parse BPMN XML, phát hiện anti-pattern thiết kế (Service Task thiếu retry config, gateway thiếu default flow, multi-instance thiếu completion condition, message event thiếu correlation key, subprocess lồng quá sâu, timer boundary thiếu interruptible)
- So sánh với các BPMN đã fail trong quá khứ (cùng process key) để cảnh báo pattern nguy hiểm
- Đề xuất diff cụ thể: "Boundary timer ở task X thiếu `interrupting=false`, có thể gây double processing. Sửa: cụ thể"
- Người dùng xem diff và quyết định apply hay không

**Tại sao đây là ưu tiên 1:**

- Wow factor cao nhất — người dùng thấy agent đọc được file BPMN, hiểu được nghiệp vụ, đề xuất sửa cụ thể. Đây là "code review cho BPMN" — không có tool nào trên thị trường làm được.
- Tái sử dụng 70% hạ tầng agent hiện tại (chỉ thêm detector mới, read tool cho BPMN, một write action trả về diff — LOW risk, không mutate hệ thống)
- Risk thấp vì chỉ đọc + suggest, không tự apply

#### A2. Performance Anomaly Watch (ưu tiên 2)

**Trigger:** scheduled (mỗi 15-30 phút), không phải failure.

**Agent làm gì:**

- Đọc thống kê hiệu năng, phát hiện element có p95 tăng > 2x baseline trong cửa sổ gần đây
- Đối chiếu với change events (deploy gần đây? worker version đổi?)
- Nếu tìm được tương quan, sinh insight: "Element X p95 tăng từ 200ms lên 850ms sau deploy v2.3. Đề xuất: rollback hoặc investigate worker version"
- Nếu không tìm được, im lặng (không spam)

**Tại sao cần:** Đây là "early warning" — người dùng có thời gian phản ứng trước khi hệ thống fail. Khác biệt với `StuckDetector` hiện tại (chỉ phát hiện job đã stuck), A2 phát hiện xu hướng chậm. Agent trở thành "cảnh vệ" chứ không phải "lính cứu hỏa".

#### A3. Config Drift Detection (ưu tiên trung bình)

**Trigger:** scheduled hoặc khi người dùng bấm "Audit environment".

**Agent làm gì:**

- So sánh config hiện tại với snapshot baseline (config của thời điểm hệ thống ổn định)
- Phát hiện drift và đề xuất rollback hoặc confirm

**Tại sao cần:** Đây là "institutional memory" — thứ mà khi senior dev nghỉ việc, công ty mất. Người dùng không nhớ config 7 ngày trước là gì; agent nhớ.

---

### Trục B — Mở rộng artifact

Mục tiêu: agent sinh ra artifact mới có giá trị cộng dồn, không chỉ báo cáo status.

#### B1. Incident Playbook Generator (ưu tiên 3)

**Trigger:** sau khi một sự cố được RESOLVED.

**Agent làm gì:**

- Từ failure + session + findings, sinh runbook entry tự động:
  - Error code
  - Match conditions
  - Root cause template
  - Steps đã làm để fix
  - Verification criteria
  - Link tới session gốc
- Ghi vào catalog với trạng thái chờ duyệt, người dùng approve là thành catalog entry thật

**Tại sao cần:** Đây là **compounding value**. Người dùng giải quyết 1 sự cố → hệ thống học được. Lần sau gặp cùng lỗi → catalog match → auto-fix không cần LLM (rẻ hơn 100 lần). Agent càng chạy, hệ thống càng thông minh. Đây là đặc tính mà không có hệ thống nào khác có được.

**Hiện trạng:** Đã có sườn (catalog suggestion worker) nhưng bị động. Cần nâng cấp thành active generator sinh structured runbook.

#### B2. Post-Incident Report (ưu tiên trung bình)

**Trigger:** sau khi sự cố được RESOLVED hoặc ESCALATED.

**Agent làm gì:**

- Sinh báo cáo sự cố dạng narrative tiếng Việt:
  - Timeline sự cố
  - Impact thực tế
  - Root cause (từ evidence, không phải LLM bịa)
  - Actions taken + verification
  - Lessons learned
  - Recommendations
- Xuất PDF/Markdown cho quản lý đọc

**Tại sao cần:** Người dùng không phải viết post-mortem bằng tay sau mỗi sự cố. Report chuẩn format, có evidence link, audit-ready.

#### B3. Test Case Generator (ưu tiên thấp)

**Trigger:** khi người dùng tạo process mới hoặc thêm element mới.

**Agent làm gì:**

- Đọc BPMN, sinh test scenarios (happy path, mỗi gateway branch, mỗi error boundary, edge case)
- Format: JSON test spec hoặc Gherkin

**Tại sao ưu tiên thấp:** Hào nhoáng nhưng ROI thấp hơn B1/B2 vì test cần maintain liên tục, không phải đồ án nào cũng quan tâm.

#### B4. Migration Planner (chưa nên làm)

**Trigger:** khi deploy version mới của process đang có instance chạy.

**Agent làm gì:**

- Diff BPMN v1 vs v2, xác định element bị xóa/đổi tên
- Scan instance đang ở element bị đổi
- Sinh migration plan
- Thực thi move token sau khi approve

**Tại sao chưa nên làm:** Scope lớn, risk cao, cần nhiều write tool mới, dễ vỡ pipeline hiện tại. Đây là phase 2 — sau khi đã có A1, A2, B1 ổn định.

---

### Trục C — Mở rộng đối tượng tác động

Hiện tại agent chỉ tác động process instance. Có thể mở rộng sang:

| Đối tượng    | Agent làm gì                                                                               | ROI                    |
| ---------------- | -------------------------------------------------------------------------------------------- | ---------------------- |
| Service / Worker | Phân tích worker health trend, đề xuất scale up, cảnh báo memory leak từ log pattern | Trung bình            |
| Topic config     | Đề xuất retry config tối ưu dựa trên failure pattern thực tế của topic             | Trung bình            |
| Environment      | So sánh config staging vs prod, cảnh báo drift nguy hiểm trước khi promote             | Cao (nếu có staging) |

"Trục C không tự động mở rộng khi thực hiện A và B. Tuy nhiên A2 (Performance Anomaly Watch) và A3 (Config Drift Detection) tạo sẵn data pipeline đọc worker/topic/config — khi đó mở rộng C chỉ là bước nhảy nhỏ thay vì phải dựng lại từ đầu."

## 6. Lộ trình ưu tiên

### Đợt 1 — Nên làm ngay (2-3 tuần mỗi hạng mục)

| # | Hạng mục                  | Lý do ưu tiên                                                               |
| - | --------------------------- | ------------------------------------------------------------------------------ |
| 1 | BPMN Design Review          | Wow factor cao nhất, tái sử dụng 70% hạ tầng, risk thấp                 |
| 2 | Incident Playbook Generator | Nâng cấp code có sẵn, giá trị cộng dồn, ROI dài hạn                  |
| 3 | Performance Anomaly Watch   | Mở rộng detector có sẵn, early warning, tăng tần suất agent xuất hiện |

Ba hạng mục này đủ để agent chuyển từ "first-aid responder" thành "ambient expert" — luôn ở đó, âm thầm quan sát, chỉ xuất hiện khi có giá trị thật.

### Đợt 2 — Làm sau khi đợt 1 ổn định

| # | Hạng mục             | Lý do                                  |
| - | ---------------------- | --------------------------------------- |
| 4 | Post-Incident Report   | Dễ làm sau khi có B1                 |
| 5 | Config Drift Detection | Cần hạ tầng snapshot, chưa có sẵn |
| 6 | Test Case Generator    | Hào nhoáng nhưng ROI thấp           |

### Chưa nên làm (hoặc để rất xa)

| Hạng mục                                  | Lý do                                                                                               |
| ------------------------------------------- | ---------------------------------------------------------------------------------------------------- |
| Migration Planner                           | Scope lớn, risk cao, dễ vỡ pipeline hiện tại                                                    |
| Tự động sinh BPMN từ mô tả tự nhiên | Kết quả thường không dùng được, gây thất vọng nhiều hơn wow                            |
| Chat tự do với agent                      | Prompt bloat, không kiểm soát được, mất tính "verified executor" là điểm mạnh hiện tại |

---

## 7. Cảnh báo — ba cái bẫy cần tránh

### Bẫy 1 — "Agent làm được mọi thứ"

Mở rộng sang 10 domain trong một agent sẽ dẫn đến prompt bloat, tool count nổ, đánh giá không nổi. Nguyên tắc: **mỗi domain mới là một agent riêng**, chia sẻ hạ tầng base. Không nhồi.

### Bẫy 2 — "Agent tự động làm mà không cần approve"

Wow không đến từ "tự động hoàn toàn". Nếu agent tự chạy mọi thứ mà không kiểm soát, người dùng sẽ mất niềm tin ngay khi agent làm sai một lần. Giữ nguyên triết lý policy gate: LOW risk auto, MEDIUM/HIGH cần approve.

### Bẫy 3 — "Đo ROI bằng tool count"

100 tool không bằng 1 tool giải quyết được vấn đề người dùng thực sự đau. Đo bằng giá trị thực, không đo bằng số lượng.

---

## 8. Tiêu chí đánh giá thành công

Để biết mở rộng có thực sự tạo "wow" hay không, đề xuất đo ba chỉ số:

| Chỉ số                  | Định nghĩa                                                             | Ngưỡng kỳ vọng |
| ------------------------- | ------------------------------------------------------------------------- | ------------------ |
| **Activation rate** | % người dùng bật API key sau khi được giới thiệu agent           | > 40%              |
| **Acceptance rate** | % suggestion agent đưa ra được người dùng approve (không reject) | > 60%              |
| **Repeat usage**    | % người dùng quay lại dùng agent lần 2, 3, 4 trở lên              | > 40%              |

Nếu sau khi triển khai đợt 1 mà acceptance rate vượt 60% và repeat usage vượt 40%, hướng mở rộng là đúng. Nếu thấp hơn, agent đang đề xuất sai — cần tinh chỉnh prompt/model chứ không phải thêm feature.

---

## 9. Kết luận

Agent hiện tại mạnh về kỹ thuật nhưng hẹp về phạm vi hữu ích. Nó là một first-aid responder giỏi, nhưng người dùng không cảm thấy wow vì ba lý do:

1. Agent chỉ xuất hiện khi đã có sự cố
2. Agent không sinh ra artifact mới nào
3. Agent không nói được "tại sao" ở mức thiết kế hay cấu hình

Đề xuất ưu tiên ba hạng mục: **BPMN Design Review**, **Incident Playbook Generator**, và **Performance Anomaly Watch**. Ba hạng mục này đủ để agent từ "first-aid responder" thành **"ambient expert"** — luôn ở đó, âm thầm quan sát, chỉ xuất hiện khi có giá trị thật.

Điều quan trọng nhất cần bảo tồn trong quá trình mở rộng: **triết lý "verified suggestion"** — agent đề xuất, người dùng quyết định. Đây là điểm khác biệt của hệ thống so với các giải pháp "chatbot wrapper LLM" thông thường, và là nền tảng để xây dựng niềm tin dài hạn với người dùng.

---

**Người lập báo cáo:** Nhóm phát triển Workflow Platform
**Ngày:** 11/11/2026
**Trạng thái:** Đề xuất — chờ thảo luận và phê duyệt từ nhóm nghiên cứu
