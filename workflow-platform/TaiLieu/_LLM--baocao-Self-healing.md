**workflow platform trên Zeebe** — nhận job từ Zeebe qua job stream, đẩy xuống worker qua WebSocket, có module quản lý process/incident/job/service/notification/audit. => **không viết lại platform** — mà **gắn thêm một lớp Self-healing** lên trên

Biến platform từ **"chạy workflow + xem + người sửa tay"** thành  **"chạy workflow + phát hiện lỗi + gom ngữ cảnh + chẩn đoán (luật trước, LLM sau) + duyệt + thực thi + xác minh + học catalog"** .

Cốt lõi nằm ở 3 điểm:

* **Failure là đối tượng hạng nhất** , có vòng đời 7 trạng thái (`DETECTED → TRIAGED → AWAITING_APPROVAL → REMEDIATING → VERIFYING → RESOLVED`, rẽ `ESCALATED`), không phải một dòng log.
* **Core đứng giữa Zeebe và worker** — đó là lợi thế chiến lược. Mỗi job Zeebe đẩy xuống worker đều đi qua Core; mỗi kết quả worker trả đều qua Core. Vì vậy Core tự dựng được **flight recorder** (nhật ký vòng đời job hai phía) mà  **không cần Prometheus/ELK** .
* **LLM chỉ là một bước** trong chuỗi: chỉ dùng khi catalog không khớp, chỉ nhận Context Pack đã lọc + đã che, và bị Policy Gate + Validator kiểm soát. Phần xác định (rule, catalog, webhook, UI) chạy độc lập khi tắt LLM (degraded mode).

## Bản chất: gom ngữ cảnh

Nguồn thô (job events, incident, variable history, worker log, change history, …)
        │
        ▼
Evidence Extractors  (luật, KHÔNG AI)  → Findings có ID
        │
        ▼
Context Builder  (công thức theo loại lỗi, nén, ngân sách token 4k–8k)
        │
        ▼
Sensitive Data Redactor  (che PII/secret)
        │
        ▼
LLM Gateway → Diagnoser → Validator  (bắt buộc trích Evidence ID, hành động trong allowlist)

Lý do: gửi thô làm LLM đoán mò, tốn token, chậm, rò rỉ dữ liệu, và  **không kiểm chứng được** . Findings do luật tính ra → deterministic, test được, và làm "điểm neo" để kiểm tra LLM có bịa hay không.

| Nhóm                                                                                        | Nguồn                       |
| -------------------------------------------------------------------------------------------- | ---------------------------- |
| Bản thân lỗi (type, message, stack trace có cấu trúc, số retry, worker xử lý)       | SDK gửi qua WS`Fail`      |
| Log N dòng cuối của đúng job đó                                                       | SDK ring buffer              |
| Lịch sử job (các lần thử, thời lượng, backoff)                                       | Flight Recorder              |
| Sự kiện phiên WebSocket (connect/disconnect/heartbeat/ack latency)                        | `WorkerSessionRegistry`    |
| Process/BPMN context (element, io-mapping, boundary event, phiên bản, diff)                | processdefinition module     |
| Biến + nguồn gốc biến + so sánh lần thành công gần nhất                            | Flight Recorder              |
| Thay đổi gần đây (deploy, version worker, config/secret)                                | Change Event Recorder        |
| Baseline thống kê (phân vị thời lượng theo process/element/job type)                  | StatBucket tự tổng hợp    |
| Tiền lệ (failure tương tự trong quá khứ + kết quả)                                  | Failure store                |
| Nghiệp vụ do developer khai báo (biến nào là business key, biến nào PII, SLA, owner) | Business context declaration |
| Log của job X trong khoảng Y (pull theo yêu cầu)                                         | SDK ring buffer qua WS       |


**Bài toán:** Khi một workflow fail, Zeebe tạo một **incident** (khái niệm first-class trong Zeebe). Operator phải:

* Đọc error message
* Nhìn element nào fail
* Xem variable snapshot
* Tìm incident tương tự trong quá khứ
* Quyết định fix gì / route cho ai

Với hàng trăm tenant, hàng nghìn workflow, việc này  **không scale** .

**Giải pháp AI:** Một lớp "trí tuệ sự cố" gồm 4 module:

Incident mới đến
   ↓
[1] Classification — loại incident gì? (LLM zero-shot/few-shot)
   ↓
[2] Deduplication/Clustering — trùng với incident nào đang mở? (embedding + HDBSCAN)
   ↓
[3] Retrieval (RAG) — tìm incident quá khứ tương tự + cách đã fix (embedding search)
   ↓
[4] Diagnosis + Suggestion — LLM sinh chẩn đoán + gợi ý fix, kèm evidence
   ↓
Operator nhận: "Đây là lỗi timeout payment gateway. 12 incident tương tự trong 7 ngày qua, đã fix bằng cách tăng retry. Route cho team Payment."

**Tại sao đây là lựa chọn tốt nhất:**

| Tiêu chí                    | Đánh giá                                                                                                                                                                                                          |
| ----------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Pain thật**          | ✅ Incident là pain #1 của mọi workflow platform. Zeebe có khái niệm incident first-class → chứng minh pain là có thật                                                                                    |
| **Dữ liệu có sẵn**  | ✅ Zeebe emit event`INCIDENT_CREATED`,`INCIDENT_RESOLVED`,`JOB_FAILED`,`VARIABLE_UPDATED`→ đủ context. Exporter sang Elasticsearch/Kafka là chuẩn                                                       |
| **AI thắng rule**      | ✅ Error message là**unstructured text**— rule-based khó bắt. "Connection refused" vs "Connection timed out" vs "502 Bad Gateway" đều là "gateway down" nhưng rule không biết. LLM + embedding biết |
| **Domain-agnostic**     | ✅ "Job failed" xảy ra ở mọi domain. Chỉ khác error message, pattern "given error + context → suggest fix" là universal                                                                                       |
| **Đo lường được** | ✅ Retrieval recall@k, classification F1, resolution acceptance rate, time-to-resolve (trước/sau)                                                                                                                  |
| **Scope đồ án**      | ✅ Vừa: pipeline ingest → embedding → retrieval → LLM prompt → eval. Có thể demo end-to-end                                                                                                                   |

**Điểm mạnh về mặt học thuật:**

* Kết hợp **nhiều kỹ thuật AI** (embedding, clustering, RAG, LLM) → phong phú
* Có **baseline rõ ràng** (keyword search, rule-based) để so sánh
* Có **thước đo tự nhiên** (recall@k, F1, human eval)
* Có **câu chuyện "tại sao AI"** rất mạnh: error messages là natural language, cần semantic understanding

**Điểm yếu cần lưu ý:**

* Cần **dữ liệu lịch sử incident** để train/eval → nếu chưa có, phải **tổng hợp** (synthetic incidents) hoặc dùng dataset công khai (BPMN incident logs). Đây là rủi ro chính.
* LLM có thể **hallucinate** diagnosis → cần **grounding** (bắt buộc trích dẫn incident nguồn)
