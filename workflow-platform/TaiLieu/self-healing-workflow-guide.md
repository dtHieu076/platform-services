# Self-healing Workflow Platform trên Zeebe

## Tài liệu tổng hợp bài toán, ý tưởng và hướng dẫn thực thi dành cho agent

> Phiên bản 1.0 · 2026-10-28 · Ngôn ngữ: tiếng Việt (thuật ngữ kỹ thuật giữ nguyên tiếng Anh)

---

## 0. Cách dùng tài liệu này

Tài liệu là nguồn tham chiếu cho các agent (và con người) tham gia phát triển dự án. Nó mô tả **bài toán, luận điểm sản phẩm, thiết kế ở mức khái niệm và tiêu chí hoàn thành**.

Tài liệu **không chứa code** và **không giả định gì về cấu trúc codebase hiện có**. Việc phân tích codebase và ánh xạ thiết kế vào code là nhiệm vụ của agent.

### 0.1 Quy ước nhãn

| Nhãn | Ý nghĩa |
|---|---|
| **[CHỐT]** | Quyết định đã được chủ dự án xác nhận. Không thay đổi nếu chưa hỏi lại. |
| **[GIẢ ĐỊNH]** | Điều đang được cho là đúng nhưng chưa được xác minh. Agent phải xác minh trước khi dựa vào. |
| **[GỢI Ý]** | Đề xuất thiết kế. Agent được phép điều chỉnh nếu có lý do hợp lý và phải ghi lại lý do. |

### 0.2 Quy trình làm việc đề xuất

1. **Khám phá (Discovery):** chỉ đọc, không sửa. Phân tích codebase và lập báo cáo theo checklist ở mục 15 (Phase 0).
2. **Bản đồ khoảng cách (Gap map):** đối chiếu hiện trạng codebase với thiết kế trong tài liệu: đã có gì, thiếu gì, mâu thuẫn ở đâu.
3. **Kế hoạch:** đề xuất kế hoạch theo từng giai đoạn (mục 15), chia thành các lát cắt nhỏ độc lập, mỗi lát cắt có tiêu chí hoàn thành. Chờ chủ dự án duyệt trước khi triển khai lát cắt lớn.
4. **Triển khai từng lát cắt nhỏ**, kèm kiểm thử.
5. **Kiểm chứng và báo cáo:** nêu rõ cái gì đã chạy được, cái gì chưa, giả định nào đã được xác minh hoặc bị bác bỏ.

### 0.3 Quy tắc bắt buộc

- Không bịa tên API, lớp, trường hay hành vi của Zeebe/Camunda. Phải đối chiếu tài liệu chính thức **đúng phiên bản đang dùng**.
- Khi tài liệu này mâu thuẫn với codebase hoặc thực tế: **báo cáo mâu thuẫn**, không tự quyết định ngầm.
- Hỏi chủ dự án trước khi chốt các quyết định ảnh hưởng kiến trúc (danh sách ở mục 20).
- Tính năng AI nằm sau feature flag. **Hệ thống phải chạy đầy đủ phần xác định khi AI bị tắt.**
- Không gửi bất kỳ dữ liệu nào ra LLM khi chưa qua bước che dữ liệu nhạy cảm (mục 8.9).
- Hệ thống không được tự thực hiện hành động ghi lên Zeebe hoặc worker nếu chưa qua Policy Gate (mục 10).
- Phần xác định (không AI) phải có kiểm thử tự động. LLM được mock trong kiểm thử.
- Ưu tiên thay đổi nhỏ, dễ review, dễ hoàn tác.

---

## 1. Tóm tắt dự án

| Mục | Nội dung |
|---|---|
| Loại dự án | Đồ án tốt nghiệp: nền tảng workflow (workflow platform) |
| Lõi thực thi | **[CHỐT]** Zeebe |
| Đối tượng dùng | **[CHỐT]** Developer (cài đặt, tích hợp, viết worker). Người quản trị/vận hành là người dùng thứ hai của giao diện. |
| Hình thức phát hành | **[CHỐT]** Docker image **và** web public (tài liệu, demo, playground), theo hướng các sản phẩm như Keycloak hay Kong Gateway |
| Platform core | **[CHỐT]** Spring Boot |
| Kết nối Zeebe | **[CHỐT]** qua job stream |
| Kết nối worker | **[CHỐT]** qua WebSocket |
| Giám sát hạ tầng | **[CHỐT]** Không phụ thuộc Prometheus (xem mục 8.10) |
| Tư tưởng đồ án | **[CHỐT]** Không cần làm điều chưa ai làm. Mục tiêu là làm được thứ thị trường cần, hữu ích, có áp dụng AI. AI dùng trong **vận hành**, **không** thêm "AI node" vào workflow. |

**Vấn đề của hiện trạng:** tính năng thiên về quản lý và trực quan hóa (kết nối service, chia job theo topic, xem trạng thái). Vì vậy sản phẩm bị đánh giá là thiếu điểm nhấn trong thời đại AI/LLM.

---

## 2. Bài toán và luận điểm sản phẩm

### 2.1 Bối cảnh thị trường (đã khảo sát)

- Camunda 8.8 gộp Zeebe, Operate, Tasklist và Identity vào một Orchestration Cluster, triển khai như một artifact duy nhất. Camunda 8.9 bổ sung MCP server tích hợp, connector A2A, hỗ trợ kiểm thử AI agent. Như vậy, **dashboard quản lý** và **node AI** đều là phần Camunda đã làm sẵn. Cạnh tranh trực diện ở đó là bất lợi.
- Về license, Camunda đã công bố: trong bản phân phối self-managed mới, Zeebe miễn phí cho phát triển nhưng cần license cho production. Bản Zeebe từ 8.5 trở xuống vẫn chạy production được không cần license thương mại. Operate, Tasklist, Optimize chỉ miễn phí cho non-production. **Agent không đưa ra kết luận pháp lý.** Chỉ ghi nhận và báo cho chủ dự án (xem mục 19).
- Ý tưởng "self-healing" đã tồn tại trong các hệ thống agent LLM và data pipeline (Airflow, dbt). Chưa khảo sát thấy sản phẩm nào đặt nó làm lõi cho nền tảng BPMN/Zeebe, nhưng phạm vi khảo sát hạn chế. Dự án **không** cần tuyên bố "chưa ai làm", chỉ cần làm tốt và có đánh giá định lượng.

### 2.2 Khoảng trống

- Trong Zeebe, **incident** là trạng thái lỗi chặn instance chạy tiếp, xuất hiện khi lỗi chưa được bắt và số lần retry đã cạn. Cách xử lý phổ biến là người vận hành vào giao diện (Operate) để retry hoặc sửa instance bằng tay.
- Xử lý lỗi trong BPMN (boundary event, retry) là việc phải **lường trước lúc thiết kế**. Lỗi bất ngờ và lỗi đặc thù của từng quy trình không có lớp xử lý ở runtime.
- Người quản trị cần biết hai điều: quy trình chạy tới đâu, **và** có lỗi gì, vì sao, nên làm gì.

### 2.3 Luận điểm sản phẩm

> **Failure là đối tượng hạng nhất.** Nền tảng phát hiện, giải thích, xử lý, xác minh và học lại từ mọi lỗi của quy trình trong một vòng khép kín, có con người trong vòng lặp khi cần.

### 2.4 Cái gì làm sản phẩm khác với "gắn LLM vào log"

1. **Failure object có vòng đời** (không phải dòng log).
2. **Error Catalog theo từng workflow**, ưu tiên khớp luật trước. LLM chỉ xử lý lỗi lạ và đề xuất mục catalog mới. Lần sau lỗi đó được xử lý mà không cần LLM.
3. **Context engineering có cấu trúc:** tầng luật tính ra Findings, LLM suy luận trên Findings kèm Evidence ID (mục 8).
4. **Policy Gate và bước xác minh** quanh mọi hành động ghi.
5. **Giao diện nói bằng ngôn ngữ nghiệp vụ**, hiển thị đồng thời tiến độ quy trình và lỗi.

### 2.5 Ngoài phạm vi (non-goals)

- Không xây AI node, AI agent hay thiết kế BPMN bằng AI.
- Không thay thế Operate/Tasklist về mọi mặt. Chỉ cần các màn hình phục vụ vòng đời lỗi và theo dõi tiến độ.
- Không làm hệ thống observability tổng quát (metrics, tracing đầy đủ).
- Không tự động sửa code worker hay BPMN.

---

## 3. Nguyên tắc thiết kế

1. **Catalog trước, LLM sau.** Khớp luật xác định trước, chỉ gọi LLM khi không khớp.
2. **Tầng luật tính Findings, LLM suy luận trên Findings.** Không đổ dữ liệu thô vào LLM.
3. **Mọi kết luận của LLM phải trích Evidence ID có thật.** Hệ thống kiểm tra ID và hiển thị bằng chứng cho người duyệt.
4. **Hành động ghi chỉ nằm trong allowlist**, đi qua Policy Gate, có xác minh sau khi thực thi.
5. **Human-in-the-loop là mặc định.** Tự động hóa là đặc quyền được cấp dần theo chính sách.
6. **Degraded mode:** khi LLM không khả dụng hoặc bị tắt, phần phát hiện, catalog, thông báo và xử lý theo catalog vẫn chạy.
7. **Dữ liệu nhạy cảm không rời hệ thống khi chưa được che.**
8. **Thu đúng ngữ cảnh theo loại lỗi**, không thu tất cả.
9. **Mọi quyết định đều audit được** (ai/cái gì quyết định, dựa trên bằng chứng nào).
10. **Đo được:** mỗi tính năng chính phải có chỉ số để đánh giá (mục 17).

---

## 4. Kiến trúc tổng thể

### 4.1 Bối cảnh triển khai [CHỐT]

- Platform core viết bằng Spring Boot.
- Nhận job từ Zeebe qua **job stream** và đẩy xuống worker qua **WebSocket**.
- Platform đứng **giữa** Zeebe và worker, nên thấy cả hai phía của mỗi job. Đây là lợi thế để xây "flight recorder" (mục 8.2) mà không cần hệ thống giám sát bên ngoài.

### 4.2 Các thành phần logic

| Thành phần | Trách nhiệm |
|---|---|
| Event Collector | Chuẩn hóa sự kiện job từ job stream, sự kiện phiên worker, và sự kiện incident/instance lấy từ cluster. |
| Flight Recorder | Ghi lại vòng đời từng job (kích hoạt, giao cho worker, kết quả, biến được ghi ngược, sự kiện phiên). |
| Failure Detector | Áp luật phát hiện, tạo hoặc cập nhật Failure, gom nhóm theo fingerprint. |
| Context Builder | Gom ngữ cảnh theo công thức cho từng loại lỗi, chạy Evidence Extractors để sinh Findings. |
| Classifier | Khớp Error Catalog. Nếu không khớp, chuyển cho LLM Diagnoser. |
| LLM Gateway | Lớp truy cập LLM trung lập nhà cung cấp, có ngân sách, cache và che dữ liệu. |
| Policy Engine | Quyết định tự xử lý, chờ duyệt hay escalate. |
| Remediation Orchestrator | Điều phối chuỗi: thông báo, chờ duyệt, thực thi, xác minh, ghi nhận (mục 12). |
| Action Executor | Thực thi các hành động trong allowlist. |
| Notification Hub | Outbound webhook, nhận callback duyệt. |
| Admin UI và API | Giao diện quản trị, REST API, audit log. |

### 4.3 Vòng đời xử lý lỗi (8 bước)

1. **Phát hiện** lỗi (job lỗi, incident, kẹt, worker im lặng).
2. **Đóng gói ngữ cảnh** theo công thức của loại lỗi.
3. **Phân loại**: Error Catalog trước, LLM sau.
4. **Cổng chính sách**: tự xử lý, chờ duyệt, hay escalate.
5. **Thông báo** qua outbound webhook (và giao diện).
6. **Thực thi** hành động (sau khi duyệt hoặc theo chính sách tự động).
7. **Xác minh** instance đã chạy tiếp thật sự.
8. **Học**: ghi kết quả, đề xuất mục catalog mới để người xác nhận.

### 4.4 Giả định kiến trúc cần xác minh

| Mã | Giả định | Cách xác minh |
|---|---|---|
| A1 | **[GIẢ ĐỊNH]** Mọi worker kết nối qua platform, không có worker nối thẳng vào Zeebe. | Hỏi chủ dự án. Nếu sai, flight recorder không đầy đủ. |
| A2 | **[GIẢ ĐỊNH]** Job stream chỉ phản ánh lỗi liên quan đến job. Lỗi không do job gây ra (ví dụ lỗi mapping, lỗi điều kiện) phải lấy từ nguồn khác. | Đọc tài liệu đúng phiên bản Zeebe và thử thực nghiệm. |
| A3 | **[GIẢ ĐỊNH]** Có thể lấy incident và thực hiện resolve/modify qua API của cluster hoặc exporter, tùy phiên bản. | Khám phá codebase và tài liệu phiên bản đang dùng. |
| A4 | **[GIẢ ĐỊNH]** Quá tải của broker lộ ra ở phía client dưới dạng lỗi từ chối vì hết tài nguyên (backpressure). | Tạo tải thử và quan sát. |
| A5 | **[GIẢ ĐỊNH]** Worker crash mà không báo lỗi có thể khiến job bị giao lại liên tục mà không sinh incident. Đây là mô tả của bên thứ ba. | Tự tái hiện trên bản Zeebe đang dùng trước khi coi là sự thật. |

---

## 5. Khái niệm cốt lõi

| Thuật ngữ | Định nghĩa |
|---|---|
| **Failure** | Đối tượng đại diện một sự cố của quy trình, có loại, trạng thái, ngữ cảnh, chẩn đoán, hành động và kết quả. |
| **Fingerprint** | Khóa gom nhóm các Failure cùng nguyên nhân: kết hợp element, loại lỗi, job type, phiên bản quy trình hoặc worker, và thông báo lỗi đã chuẩn hóa. |
| **Error Catalog** | Tập mục khai báo lỗi đặc thù theo từng workflow: mẫu khớp, ý nghĩa nghiệp vụ, người chịu trách nhiệm, mức độ, SLA, kế hoạch xử lý, chính sách tự động. |
| **Flight Recorder** | Nhật ký vòng đời job do platform tự ghi, gồm cả phía Zeebe và phía worker. |
| **Context Pack** | Gói ngữ cảnh đã chọn lọc, nén và che dữ liệu, gửi cho LLM. |
| **Evidence Extractor** | Bộ trích xuất dựa trên luật (không dùng AI) biến dữ liệu thô thành Findings. |
| **Finding** | Một nhận định ngắn, kiểm chứng được, có ID (ví dụ "kiểu dữ liệu của biến X đổi từ số sang chuỗi so với 5 lần thành công gần nhất"). |
| **Evidence ID** | Mã định danh của Finding hoặc đoạn trích. Kết luận của LLM phải trỏ về các ID này. |
| **Blast radius** | Phạm vi ảnh hưởng của một hành động hoặc một lỗi: số instance, mức độ quan trọng nghiệp vụ, tính đảo ngược được. |
| **Policy Gate** | Quy tắc quyết định hành động nào được tự động, hành động nào cần duyệt. |
| **Allowlist hành động** | Danh sách cố định các hành động hệ thống được phép thực hiện. |
| **Remediation Run** | Một lần xử lý lỗi: hành động, tham số, người duyệt, kết quả, kết quả xác minh. |
| **Degraded mode** | Chế độ chạy khi LLM không khả dụng. |

---

## 6. Vòng đời của Failure

Trạng thái: `DETECTED → TRIAGED → AWAITING_APPROVAL → REMEDIATING → VERIFYING → RESOLVED`, hoặc rẽ sang `ESCALATED`.

| Trạng thái | Ý nghĩa | Điều kiện chuyển tiếp |
|---|---|---|
| DETECTED | Đã phát hiện, chưa phân loại | Có Failure mới hoặc gom được vào Failure có sẵn cùng fingerprint |
| TRIAGED | Đã phân loại (catalog hoặc LLM), đã có chẩn đoán | Phân loại xong |
| AWAITING_APPROVAL | Chờ người duyệt hành động đề xuất | Policy yêu cầu duyệt |
| REMEDIATING | Đang thực thi hành động | Được duyệt hoặc policy cho phép tự động |
| VERIFYING | Kiểm tra xem instance đã chạy tiếp chưa | Hành động đã thực thi |
| RESOLVED | Xác minh thành công | Instance tiến triển thật sự |
| ESCALATED | Cần con người xử lý ngoài hệ thống | Vượt ngân sách xử lý, xác minh thất bại, độ tin cậy thấp, hoặc bị người dùng từ chối |

Bất biến cần giữ:

- Mỗi Failure chỉ có tối đa một Remediation Run đang hoạt động.
- Mỗi chuyển trạng thái đều được ghi audit (ai hoặc cái gì, thời điểm, lý do).
- Failure không được chuyển sang RESOLVED nếu chưa qua VERIFYING.

---

## 7. Phát hiện lỗi (Failure Detector)

### 7.1 Các loại Failure

| Loại | Tín hiệu | Nguồn chính |
|---|---|---|
| `JOB_FAILED` | Worker báo job lỗi, job hết retry, worker ném lỗi nghiệp vụ | Job stream, flight recorder |
| `INCIDENT` | Instance bị chặn bởi incident (lỗi mapping, lỗi điều kiện, job hết retry, v.v.) | API hoặc exporter của cluster (tùy phiên bản) |
| `STUCK` | Instance hoặc job ở trạng thái quá lâu so với baseline của chính nó | Bảng thống kê tự tổng hợp (mục 8.10) |
| `WORKER_SILENT` | Worker mất heartbeat, phiên ngắt, hoặc job bị giao lại lặp lại mà không có kết quả | Sự kiện phiên WebSocket, flight recorder |

Tên và phân loại incident của Zeebe có thể khác giữa các phiên bản. Agent phải đối chiếu tài liệu đúng phiên bản.

### 7.2 Gom nhóm

- Mọi Failure sinh **fingerprint**. Cùng fingerprint trong một khoảng thời gian thì gom vào một Failure kèm danh sách instance bị ảnh hưởng.
- Thông báo lỗi phải được chuẩn hóa trước khi băm (loại bỏ ID, timestamp, số ngẫu nhiên) để tránh mỗi lỗi một fingerprint.
- Mục tiêu: hàng nghìn sự kiện lỗi trở thành vài nhóm nguyên nhân.

### 7.3 Giới hạn cần nhớ

- Job stream chỉ cho thấy lỗi gắn với job. Lỗi mapping, lỗi điều kiện không đi qua đường này. Cần nguồn bổ sung (giả định A2, A3).
- Phát hiện `STUCK` cần baseline theo (process, element, job type). Phải có dữ liệu lịch sử tự lưu, vì không có Prometheus.

---

## 8. Thu thập ngữ cảnh (Context Gathering)

Đây là phần quyết định chất lượng chẩn đoán. Bản chất của hệ thống là: **gom đúng ngữ cảnh, biến thành Findings có cấu trúc, rồi mới để LLM suy luận.**

### 8.1 Nguyên tắc

- **Không gom tất cả record và log rồi gửi cho LLM.** Gửi thừa làm tốn token, tạo nhiễu khiến LLM dễ đi sai hướng, chậm và lộ dữ liệu nhạy cảm.
- Gom **theo công thức của từng loại lỗi** (mục 8.5).
- Dữ liệu thô đi qua **Evidence Extractors** (luật, không AI) để thành Findings. LLM suy luận trên Findings và một vài đoạn trích thô.
- Ưu tiên ba loại bằng chứng hiệu quả nhất: **thay đổi gần đây**, **khác biệt so với lần thành công gần nhất**, và **ngữ cảnh nghiệp vụ do developer khai báo**.

### 8.2 Flight Recorder: ghi gì cho mỗi job

Vì platform đứng giữa Zeebe và worker, hãy ghi:

- Thời điểm job xuất hiện, được kích hoạt, được giao cho worker nào, worker nhận, hoàn thành hoặc thất bại.
- Metadata của payload gửi xuống worker. **Không lưu toàn bộ payload mặc định.**
- Kết quả worker trả về (hoàn thành, fail, lỗi nghiệp vụ) kèm thông báo lỗi.
- Biến mà worker ghi ngược lại, kèm job nguồn, để biết biến nào do job nào sinh ra.
- Sự kiện phiên WebSocket: kết nối, ngắt kết nối, mất heartbeat, độ trễ ack.

### 8.3 Các nhóm ngữ cảnh

| Nhóm | Gồm gì | Nguồn |
|---|---|---|
| Bản thân lỗi | Loại lỗi, mã và thông báo, job type, element, số lần retry, worker xử lý | Job stream, flight recorder, incident từ cluster |
| Quy trình | Element lỗi cùng vài element trước và sau, io-mapping và biểu thức của element, boundary event sẵn có, phiên bản và khác biệt so với bản trước | Process definition |
| Biến | Giá trị tại thời điểm lỗi (rút gọn), nguồn gốc từng biến, so sánh với lần chạy thành công gần nhất | Flight recorder, API cluster |
| Lịch sử job | Các lần thử, thời lượng, kết quả, backoff | Flight recorder |
| Worker | Phiên kết nối, version, độ trễ heartbeat, số job đang xử lý, log của đúng job lỗi | Kênh WebSocket |
| Hạ tầng (tự đo) | Độ trễ kích hoạt job, hàng đợi tồn đọng theo job type, lỗi từ chối do quá tải khi gọi Zeebe, sức khỏe phiên WebSocket, tải của platform | Số liệu platform tự đo |
| Thay đổi gần đây | Deploy process mới, đổi version worker, đổi cấu hình hoặc secret | Sự kiện platform tự ghi |
| Tiền lệ | Lỗi tương tự trước đây, nguyên nhân đã xác nhận, hành động và kết quả | Failure store |
| Nghiệp vụ | Mô tả quy trình, biến nào là mã nghiệp vụ, biến nào là dữ liệu nhạy cảm, SLA, người chịu trách nhiệm | Khai báo của developer |

### 8.4 Log của worker: kéo theo yêu cầu, không thu hết

- **Không thu toàn bộ stdout của worker.** Dùng giao thức WebSocket làm kênh thu ngữ cảnh.
- Phía worker giữ bộ đệm log vòng (ring buffer) theo từng job, gắn định danh job.
- Khi job fail, worker gửi kèm stack trace có cấu trúc và N dòng log cuối của đúng job đó.
- Khi cần thêm, platform gửi lệnh yêu cầu worker trả log của job X trong một khoảng thời gian.
- [GỢI Ý] Về sau có thể thêm connector truy vấn hệ thống log có sẵn của developer (ví dụ Loki, ELK) theo định danh job.
- Mức độ thực hiện được phụ thuộc vào việc worker dùng SDK nào và platform kiểm soát được giao thức đến đâu (câu hỏi mở ở mục 20).

### 8.5 Công thức ngữ cảnh theo loại lỗi

| Loại lỗi | Cần | Không cần |
|---|---|---|
| Lỗi mapping hoặc điều kiện của element | Element và biểu thức, biến trong scope, nguồn gốc biến | Log worker |
| Worker ném lỗi | Lịch sử các lần thử, stack và log của job, so sánh với lần thành công, thay đổi gần đây | Số liệu hạ tầng |
| Timeout hoặc worker im lặng | Sự kiện phiên WebSocket, độ trễ heartbeat, job tồn đọng, dấu hiệu quá tải | Biến chi tiết |
| Lỗi hàng loạt sau một thay đổi | Dòng thời gian thay đổi, tỷ lệ lỗi trước và sau, 2–3 instance đại diện cùng thống kê cả nhóm | Từng log lẻ |

[GỢI Ý] Bắt đầu bằng các công thức cố định này vì dễ kiểm thử và rẻ. Việc cho LLM tự gọi công cụ để xin thêm ngữ cảnh là bước nâng cao về sau.

### 8.6 Evidence Extractors và Findings

Các nhóm Finding tối thiểu cần có:

- **Lệch kiểu hoặc lệch cấu trúc dữ liệu:** biến có kiểu, định dạng hay trường khác với các lần thành công gần nhất.
- **Khác biệt so với lần thành công gần nhất:** chỉ nêu phần khác, không đưa toàn bộ dữ liệu.
- **Tương quan với thay đổi:** lỗi bắt đầu sau một lần deploy, đổi version hoặc đổi cấu hình.
- **Thống kê phạm vi ảnh hưởng:** số instance và job cùng fingerprint, khoảng thời gian, phân bố theo version hoặc worker.
- **Mẫu retry:** lỗi tạm thời (hết lần thử rồi tự khỏi) hay lỗi cố định.
- **Dấu hiệu im lặng:** job bị giao lại lặp lại, worker mất heartbeat.
- **Lỗi tương tự trong quá khứ** và kết quả xử lý đã biết.

Mỗi Finding có ID, nội dung ngắn gọn, và tham chiếu đến dữ liệu gốc để kiểm chứng.

### 8.7 Nén ngữ cảnh và ngân sách token

- Đặt ngân sách cố định cho mỗi lần chẩn đoán (cấu hình được; gợi ý khoảng 4.000–8.000 token).
- Gộp stack trace và dòng log lặp lại thành một dòng kèm số lần.
- Với dữ liệu JSON lớn, chỉ giữ khóa, kiểu và giá trị mẫu của các trường liên quan.
- Chỉ lấy log trong khoảng từ lúc job được kích hoạt đến lúc lỗi, cộng thêm một biên ngắn.
- Khi nhiều instance cùng lỗi, gửi vài đại diện kèm thống kê nhóm.
- Khi vượt ngân sách, giữ lại theo thứ tự ưu tiên: bản thân lỗi, Findings, đoạn trích liên quan nhất, tiền lệ.

### 8.8 Lưu trữ và thời hạn giữ

| Dữ liệu | Chính sách đề xuất |
|---|---|
| Metadata mọi job | Lưu, thời hạn ngắn đến trung bình, cấu hình được |
| Payload và biến đầy đủ | Không lưu mặc định. Chỉ lưu cho job lỗi, trong thời hạn cấu hình (gợi ý 7–30 ngày), đã che dữ liệu nhạy cảm |
| Mẫu job thành công | Giữ vài mẫu gần nhất cho mỗi cặp (job type, phiên bản quy trình) để so sánh |
| Log worker | Chỉ lưu khi job lỗi hoặc khi được kéo theo yêu cầu |
| Failure, chẩn đoán, Remediation Run, audit | Giữ lâu hơn, vì là nguồn tiền lệ và nguồn đánh giá |

### 8.9 Che dữ liệu nhạy cảm

- Developer khai báo biến hoặc trường nào là PII hay bí mật (trong khai báo nghiệp vụ của quy trình hoặc catalog).
- Hệ thống che hoặc thay bằng token trước khi dữ liệu vào Context Pack. Cần có chế độ mặc định an toàn (che theo mẫu tên trường phổ biến) khi developer chưa khai báo.
- Cho phép dùng LLM chạy cục bộ để dữ liệu không rời hạ tầng.
- Mọi lần gửi ra LLM đều ghi audit: gửi gì (đã che), tới đâu, lúc nào.

### 8.10 Thay thế cho Prometheus

Dự án không dùng Prometheus. Bù đắp bằng:

- **Tín hiệu platform tự đo:** độ trễ từ lúc job xuất hiện đến lúc worker nhận, hàng đợi tồn đọng theo job type, lỗi từ chối do quá tải khi gọi Zeebe, độ trễ heartbeat, số lần ngắt phiên, tải của chính platform.
- **Bảng thống kê tự tổng hợp** theo (process, element, job type, khoảng thời gian): số job, số lỗi, phân vị thời lượng. Bảng này nuôi baseline cho `STUCK` và ngữ cảnh "trước và sau thay đổi". Vì không có hệ thống chuỗi thời gian bên ngoài, **platform phải tự lưu lịch sử này**.
- [GỢI Ý] Micrometer trong Spring Boot có thể thu số liệu trong tiến trình mà không cần máy chủ Prometheus. Metrics của broker là tùy chọn, không phải điều kiện.

---

## 9. Phân loại và chẩn đoán

### 9.1 Catalog matcher

- Khớp theo mã lỗi, mẫu thông báo hoặc điều kiện trên biến, trong phạm vi workflow hoặc job type.
- Kết quả khớp mang theo: ý nghĩa nghiệp vụ, người chịu trách nhiệm, mức độ, SLA, kế hoạch xử lý, chính sách tự động.
- Kết quả phải **xác định và kiểm thử được**. Cùng đầu vào cho cùng kết quả.

### 9.2 LLM Diagnoser (chỉ khi không khớp catalog)

**Đầu vào (Context Pack)** gồm các phần sau:

- Mô tả Failure (loại, job type, element, thông báo lỗi, số lần retry).
- Danh sách Findings (mỗi Finding có ID).
- Một số đoạn trích thô (mỗi đoạn có ID, nêu rõ nguồn).
- Các tiền lệ tương tự (nguyên nhân, hành động, kết quả).
- Danh sách hành động được phép (allowlist).
- Ngữ cảnh nghiệp vụ đã khai báo.

**Đầu ra bắt buộc theo schema cố định**, gồm: nguyên nhân khả dĩ, danh sách Evidence ID làm cơ sở, độ tin cậy, các hành động đề xuất (chỉ chọn từ allowlist, kèm tham số), đề xuất mục catalog mới (nếu có), diễn giải ngôn ngữ nghiệp vụ cho người quản trị.

**Quy tắc kiểm tra đầu ra:**

- Sai schema thì thử lại có giới hạn, sau đó đánh dấu chẩn đoán thất bại và escalate.
- Evidence ID không tồn tại thì bác bỏ kết luận.
- Hành động ngoài allowlist thì bác bỏ.
- Độ tin cậy do LLM tự khai chỉ là một đầu vào cho Policy Gate, **không phải** căn cứ duy nhất để tự động hóa.

### 9.3 LLM Gateway

- Trung lập nhà cung cấp. Giao diện tương thích chuẩn OpenAI để dùng được nhiều dịch vụ và model cục bộ.
- Cho phép developer **tự mang API key** hoặc dùng model chạy cục bộ.
- Có ngân sách (token, số lần gọi, thời gian), timeout, cache theo fingerprint và ngữ cảnh.
- Có đo lường: số lần gọi, độ trễ, chi phí ước tính, tỷ lệ đầu ra hợp lệ.

### 9.4 Học từ lỗi: đề xuất mục catalog

- Sau khi Failure được xử lý và xác minh thành công, LLM (hoặc luật) đề xuất một mục catalog mới.
- Người có thẩm quyền xác nhận hoặc chỉnh sửa. Mục mới có nhãn nguồn gốc (do người tạo hay do LLM đề xuất và ai đã duyệt).
- Lần sau, lỗi cùng loại được xử lý bằng catalog, không cần LLM. Đây là cơ chế giảm dần số lần gọi LLM và là một chỉ số đánh giá (mục 17).

### 9.5 Diễn giải nghiệp vụ

Với mỗi Failure, giao diện hiển thị câu giải thích bằng ngôn ngữ thường, nêu tác động (bao nhiêu instance, thực thể nghiệp vụ nào, SLA nào có nguy cơ vi phạm). Với lỗi khớp catalog, dùng ý nghĩa nghiệp vụ đã khai báo. Với lỗi lạ, dùng diễn giải của LLM kèm nhãn "do AI đề xuất".

### 9.6 Degraded mode

Khi LLM tắt hoặc không khả dụng: Detector, fingerprint, catalog, hành động theo catalog, webhook và giao diện vẫn hoạt động. Lỗi lạ được hiển thị kèm ngữ cảnh và Findings đã tính bằng luật, chờ người xử lý.

---

## 10. Chính sách và hành động

### 10.1 Allowlist hành động

| Hành động | Mô tả | Mức rủi ro mặc định | Chính sách mặc định |
|---|---|---|---|
| Retry | Chạy lại job hoặc incident, có thể kèm điều chỉnh retry/backoff | Thấp | Có thể tự động nếu catalog cho phép |
| Sửa biến rồi resolve | Cập nhật biến của instance và đóng incident | Trung bình | Cần duyệt |
| Hủy instance | Dừng instance | Cao | Cần duyệt |
| Điều chỉnh instance (modify) | Chuyển token sang element khác | Cao | Cần duyệt |
| Bù trừ (compensation) | Kích hoạt luồng bù trừ nếu quy trình định nghĩa | Cao | Cần duyệt |
| Gọi webhook tùy biến | Gọi hệ thống ngoài do developer khai báo | Tùy | Cần duyệt, trừ khi khai báo khác |
| Escalate | Chuyển cho người xử lý ngoài hệ thống | Không | Luôn cho phép |

Danh sách này là điểm khởi đầu. Agent phải đối chiếu với các thao tác thực sự khả dụng của phiên bản Zeebe đang dùng.

### 10.2 Policy Gate

Quy tắc tối thiểu:

- Tự động hóa chỉ khi **độ tin cậy cao và blast radius thấp** và catalog cho phép. Mọi trường hợp khác cần duyệt.
- Có **ngân sách phục hồi** cho mỗi Failure (số lần thử, tổng thời gian). Vượt ngân sách thì escalate. Không có vòng lặp thử lại vô hạn.
- Hành động phải **idempotent** hoặc được bảo vệ để không thực thi hai lần.
- Hỗ trợ **dry-run** hoặc xem trước hiệu ứng (hiển thị thay đổi sẽ xảy ra) trước khi duyệt.
- Mọi quyết định (tự động hay duyệt tay) đều được audit.

### 10.3 Xác minh sau khi thực thi

Failure chỉ RESOLVED khi bằng chứng cho thấy quy trình thực sự tiến triển (ví dụ job được hoàn thành, instance qua element lỗi, incident không tái diễn trong một khoảng quan sát). Nếu không, chuyển sang escalate hoặc thử hành động khác trong ngân sách.

---

## 11. Thông báo và duyệt (outbound webhook)

### 11.1 Sự kiện

`failure.detected`, `failure.diagnosed`, `approval.requested`, `remediation.succeeded`, `remediation.failed`, `failure.resolved`.

### 11.2 Nội dung thông báo

Tóm tắt bằng ngôn ngữ nghiệp vụ, mã Failure, quy trình và element, độ tin cậy, hành động đề xuất, liên kết duyệt hoặc từ chối, liên kết tới chi tiết trên giao diện. Có hỗ trợ template để developer định dạng cho Slack, Teams, email hoặc hệ thống riêng.

### 11.3 Yêu cầu độ tin cậy và bảo mật

- Chữ ký (HMAC) trên mỗi yêu cầu gửi đi, secret theo từng endpoint.
- Retry với backoff tăng dần, có giới hạn, và nhật ký giao nhận (delivery log) xem được trên giao diện.
- Liên kết duyệt dùng token một lần, có thời hạn, gắn với đúng Failure và đúng hành động.
- Callback duyệt phải xác thực. Quyền duyệt tuân theo phân quyền.
- Không đưa dữ liệu nhạy cảm chưa che vào nội dung thông báo.

---

## 12. Remediation như một workflow

**[GỢI Ý, CẦN CHỦ DỰ ÁN XÁC NHẬN]** Ý tưởng "nền tảng dùng chính workflow để chữa lỗi của workflow" là một điểm nhấn: chuỗi thông báo, chờ duyệt, thực thi, xác minh được mô hình hóa như một quy trình chạy trên chính Zeebe, bước duyệt là một bước chờ con người.

Agent cần cân nhắc và đề xuất giữa hai hướng, rồi hỏi chủ dự án:

1. **Chạy ngay trên Zeebe:** đúng với câu chuyện sản phẩm, nhưng tăng rủi ro vì lỗi xử lý lỗi có thể rơi vào chính engine đang gặp sự cố.
2. **Máy trạng thái nội bộ trước, chuyển sang Zeebe sau:** giảm rủi ro cho giai đoạn đầu, giữ nguyên hợp đồng bên ngoài (trạng thái, sự kiện, audit).

Dù chọn hướng nào, hợp đồng của Failure lifecycle (mục 6) không đổi.

---

## 13. Giao diện quản trị

Người dùng chính của giao diện là người quản trị và developer. Cần trả lời đồng thời "chạy tới đâu" và "lỗi gì".

| Màn hình | Nội dung bắt buộc |
|---|---|
| **Process map** | Sơ đồ quy trình, tiến độ instance theo element, đánh dấu và mật độ lỗi (heatmap). Nhấn vào vị trí lỗi mở Failure tương ứng. |
| **Failure inbox** | Danh sách Failure đã gom nhóm, sắp theo mức độ và nguy cơ vi phạm SLA, lọc theo quy trình, trạng thái, loại. |
| **Failure detail** | Giải thích bằng ngôn ngữ nghiệp vụ, tác động, nguyên nhân khả dĩ kèm độ tin cậy và nhãn nguồn (catalog hay AI), bằng chứng (Findings và đoạn trích, mở được dữ liệu gốc), hành động đề xuất, nút duyệt và từ chối, các ca tương tự trước đây, lịch sử trạng thái. |
| **Error Catalog editor** | Tạo, sửa mục catalog. Xem mục do AI đề xuất đang chờ duyệt. Thử khớp mẫu trên các Failure đã có. |
| **Cấu hình và phân tích** | Webhook và delivery log, chính sách, cấu hình LLM, khai báo dữ liệu nhạy cảm. Biểu đồ MTTR, tỷ lệ tự xử lý, số lần gọi LLM theo thời gian, audit log. |

Yêu cầu chung: nhãn rõ ràng cho nội dung do AI sinh ra, luôn cho phép xem bằng chứng gốc, phân quyền theo vai trò (xem, duyệt, quản trị catalog, quản trị hệ thống).

---

## 14. Mô hình dữ liệu khái niệm

Đây là mô hình ở mức khái niệm. Agent quyết định lược đồ cụ thể dựa trên hiện trạng persistence của codebase.

| Thực thể | Trường chính (khái niệm) |
|---|---|
| **Failure** | Mã, fingerprint, loại, trạng thái, quy trình và phiên bản, element, danh sách instance, job type, tham chiếu ngữ cảnh đã che, phân loại (nguồn catalog hay LLM, mục catalog, độ tin cậy), chẩn đoán (nguyên nhân, Evidence ID, hành động đề xuất), tác động (số instance, khóa nghiệp vụ, SLA), mốc thời gian (phát hiện, phân loại, giải quyết) |
| **ErrorCatalogEntry** | Mã, phạm vi (quy trình hoặc job type), điều kiện khớp, ý nghĩa nghiệp vụ, người chịu trách nhiệm, mức độ, SLA, kế hoạch xử lý, chính sách tự động, nguồn gốc (thủ công hoặc AI đề xuất, người duyệt) |
| **RemediationRun** | Mã Failure, hành động, tham số, người duyệt hoặc chính sách áp dụng, kết quả, kết quả xác minh, mốc thời gian |
| **JobRecord** (flight recorder) | Job key, instance, job type, worker, các mốc thời gian vòng đời, kết quả, lỗi, biến ghi ngược (đã che), tham chiếu log |
| **WorkerSession** | Worker, version, thời điểm kết nối và ngắt, heartbeat, năng lực xử lý |
| **ChangeEvent** | Loại thay đổi (deploy process, đổi version worker, đổi cấu hình), thời điểm, đối tượng bị ảnh hưởng |
| **StatBucket** | Quy trình, element, job type, khoảng thời gian, số job, số lỗi, phân vị thời lượng |
| **WebhookEndpoint, Delivery** | URL, secret, danh sách sự kiện, template. Mỗi lần giao: số lần thử, trạng thái, phản hồi |
| **LlmCallLog** | Mục đích, mô hình, số token, độ trễ, hợp lệ hay không, tham chiếu Failure, nội dung đã che |
| **AuditEntry** | Chủ thể, hành động, đối tượng, lý do, thời điểm |

---

## 15. Giai đoạn triển khai và tiêu chí hoàn thành

### Phase 0: Khám phá (bắt buộc, chỉ đọc)

Agent phân tích codebase và lập báo cáo trả lời các câu hỏi sau, **không sửa code**:

- Platform hiện nhận job từ Zeebe qua job stream như thế nào? Có xử lý lỗi và retry ở đâu?
- Giao thức WebSocket với worker định nghĩa ra sao? Có heartbeat, ack, thông điệp lỗi, bộ đệm log chưa? Worker SDK là gì?
- Kết quả job và biến worker trả về đi qua những điểm nào? Có thể gắn flight recorder ở đâu?
- Hiện đã lưu những gì (database, bảng)? Có audit, phân quyền, xác thực chưa?
- Phiên bản Zeebe và client đang dùng? Lấy incident và thực hiện resolve/modify qua đường nào?
- Giao diện hiện tại dùng công nghệ gì? Có màn hình theo dõi quy trình chưa?
- Đã có webhook hay cơ chế thông báo chưa?
- Cách chạy kiểm thử, build và đóng gói hiện tại?

**Hoàn thành khi:** có báo cáo, kèm bản đồ khoảng cách so với tài liệu này và danh sách giả định (mục 4.4, 19) đã được xác minh hoặc bác bỏ.

### Phase 1: Lõi không cần AI

Nội dung: Event Collector, Flight Recorder, Failure Detector (loại `JOB_FAILED` và `INCIDENT`), fingerprint và gom nhóm, Failure store và lifecycle, Error Catalog và matcher, hành động theo catalog (ít nhất Retry, Escalate), outbound webhook, Failure inbox và detail cơ bản, process map có đánh dấu lỗi, audit.

**Hoàn thành khi:**

- Mọi job lỗi và incident sinh đúng Failure, không trùng lặp, gom nhóm ổn định theo fingerprint.
- Catalog tạo và sửa được. Matcher cho kết quả xác định.
- Retry theo catalog chạy đúng, có xác minh và audit.
- Webhook gửi được, có chữ ký, retry và delivery log.
- Giao diện hiển thị được Failure và tiến độ quy trình.
- Phần xác định có kiểm thử tự động. Chạy được bằng một lệnh triển khai cục bộ.

### Phase 2: Áp dụng AI

Nội dung: Context Builder theo công thức, Evidence Extractors, LLM Gateway (ít nhất một nhà cung cấp tương thích chuẩn OpenAI và một lựa chọn model cục bộ), LLM Diagnoser, Policy Gate, luồng duyệt qua webhook và giao diện, bước xác minh, đề xuất mục catalog, che dữ liệu nhạy cảm, degraded mode, đo lường LLM.

**Hoàn thành khi:**

- Với lỗi lạ, hệ thống sinh chẩn đoán đúng schema, trích Evidence ID hợp lệ, hiển thị bằng chứng cho người duyệt.
- Đầu ra sai schema, sai ID hoặc hành động ngoài allowlist đều bị chặn và có kiểm thử.
- Luồng "đề xuất, duyệt, thực thi, xác minh" chạy được từ đầu đến cuối.
- Tắt LLM thì phần xác định vẫn chạy (degraded mode có kiểm thử).
- Không có dữ liệu chưa che nào gửi ra LLM (có kiểm thử cho bước che).
- Có số liệu số lần gọi LLM theo thời gian.

### Phase 3: Nâng cao (tùy thời gian, cắt từ đây trước)

Phát hiện `STUCK` và `WORKER_SILENT` theo baseline, chính sách tự động theo độ tin cậy và blast radius, trang phân tích, MCP server cho agent bên ngoài, playground trên web public, thư viện template quy trình.

**Ưu tiên cắt:** nếu thiếu thời gian, cắt Phase 3 trước, **không cắt bước xác minh và Policy Gate**.

---

## 16. Kịch bản demo và kiểm thử xuyên suốt

Quy trình mẫu: xử lý đơn hàng (tạo đơn, trừ kho, thanh toán, giao hàng). Ba kịch bản bao phủ ba đường xử lý:

| Kịch bản | Điều xảy ra | Dùng LLM |
|---|---|---|
| **A. Lỗi đã biết** | Cổng thanh toán timeout, catalog khớp, hệ thống tự retry có backoff và thành công. Chỉ ghi log và audit. | Không |
| **B. Lỗi lạ** | Bước thanh toán trả lỗi do một biến đổi định dạng sau một lần deploy worker mới. Hệ thống gom ngữ cảnh, tính Findings (lệch kiểu, tương quan với thay đổi, phạm vi ảnh hưởng), LLM chẩn đoán, gửi webhook cho người quản trị, người duyệt, hệ thống thực thi, xác minh, đề xuất mục catalog mới. Lần chạy lại, lỗi này được xử lý bằng catalog. | Lần đầu có, lần sau không |
| **C. Lỗi im lặng** | Một worker ngừng hoạt động mà không báo lỗi. Hệ thống phát hiện qua phiên mất heartbeat hoặc instance kẹt bất thường và tạo Failure tương ứng. | Không |

Mỗi kịch bản phải chạy lặp lại được (có dữ liệu và bước tái hiện cố định) để dùng cho kiểm thử và đánh giá.

---

## 17. Đánh giá định lượng

### 17.1 Phương pháp

Chèn lỗi có chủ đích (fault injection) vào hệ thống và đo. Cách này giống cách các nghiên cứu self-healing đánh giá: benchmark chèn lỗi có kiểm soát, so sánh với baseline chỉ retry. Mỗi loại lỗi có đáp án chuẩn (ground truth) về nguyên nhân và hành động đúng.

### 17.2 Các loại lỗi cần chèn (khoảng 10)

Timeout tạm thời, từ chối nghiệp vụ, biến thiếu hoặc sai định dạng, worker sập, worker im lặng, credential hết hạn, downstream chậm, dữ liệu độc (poison), lỗi do phiên bản mới, lỗi logic phụ thuộc dữ liệu.

### 17.3 Baseline

1. Xử lý thủ công qua giao diện quản trị có sẵn (kiểu Operate).
2. Chỉ retry tự động.

### 17.4 Chỉ số

| Chỉ số | Ý nghĩa |
|---|---|
| MTTD | Thời gian từ lúc lỗi xảy ra đến lúc được phát hiện và thông báo |
| MTTR | Thời gian từ lúc lỗi xảy ra đến lúc giải quyết xong |
| Tỷ lệ tự xử lý an toàn | Phần lỗi được xử lý tự động mà không gây hại |
| Độ chính xác chẩn đoán | Chẩn đoán đúng nguyên nhân (so với đáp án chuẩn) |
| Số hành động sai | Hành động ghi gây hại hoặc không cần thiết. **Mục tiêu là 0.** |
| Số lần gọi LLM theo thời gian | Kỳ vọng giảm khi catalog lớn dần |
| Lỗi im lặng phát hiện được | Số lỗi không sinh incident nhưng được hệ thống phát hiện |

Báo cáo đánh giá nên chạy nhiều lần cho mỗi cấu hình và nêu rõ điều kiện thử nghiệm.

---

## 18. Bảo mật, quyền riêng tư và vận hành

- **Dữ liệu nhạy cảm:** che trước khi gửi ra LLM. Hỗ trợ model cục bộ. Ghi audit mọi lần gửi.
- **Bí mật:** API key, secret webhook, token duyệt không được ghi log hay lộ trên giao diện.
- **Phân quyền:** tách quyền xem, duyệt, quản trị catalog, quản trị hệ thống. Hành động ghi chỉ do người có quyền duyệt hoặc chính sách đã cấu hình.
- **Audit:** mọi chuyển trạng thái Failure, mọi quyết định duyệt, mọi lần gọi LLM, mọi hành động ghi.
- **Chi phí và hạn mức LLM:** có ngân sách, cache, giới hạn tốc độ. Hết ngân sách thì chuyển sang degraded mode, không gây lỗi dây chuyền.
- **Khả năng chịu lỗi của chính platform:** nếu hệ thống xử lý lỗi gặp sự cố, nó không được làm hỏng quy trình đang chạy. Các thao tác ghi cần an toàn khi bị gọi lặp.
- **Đóng gói:** chạy được bằng Docker (image công khai và một cấu hình triển khai mẫu).

---

## 19. Rủi ro và giả định cần xác minh

| Rủi ro hoặc giả định | Mức | Giảm thiểu hoặc cách xác minh |
|---|---|---|
| **Phiên bản Zeebe và license.** Bản phân phối mới cần license production. Bản cũ có điều kiện riêng. Ảnh hưởng đến cách định vị khi public. | Cao | Xác định phiên bản đang dùng. **Báo chủ dự án đọc kỹ license hiện hành.** Agent không kết luận pháp lý. Nếu chưa rõ, định vị là công cụ dev, học thuật, self-host. |
| Không thấy hết các loại lỗi vì job stream chỉ phản ánh lỗi của job | Cao | Xác minh giả định A2, A3. Bổ sung nguồn incident từ cluster. |
| Worker không đi qua platform làm flight recorder thiếu dữ liệu | Trung bình | Xác nhận giả định A1. Nếu có ngoại lệ, ghi rõ giới hạn. |
| LLM đoán sai hoặc bịa | Cao | Findings và Evidence ID bắt buộc, kiểm tra đầu ra, allowlist, Policy Gate, xác minh, người duyệt. |
| Rò rỉ dữ liệu nhạy cảm | Cao | Che dữ liệu, model cục bộ, audit, kiểm thử bước che. |
| Chi phí và độ trễ LLM | Trung bình | Catalog trước, cache, ngân sách token, degraded mode. |
| Thiếu dữ liệu lịch sử để phát hiện kẹt bất thường (không có Prometheus) | Trung bình | Tự lưu bảng thống kê tổng hợp (mục 8.10). |
| Hành vi lỗi im lặng (A5) chưa được kiểm chứng | Trung bình | Tự tái hiện trước khi dùng làm kịch bản C. |
| Phạm vi quá lớn so với thời gian đồ án | Trung bình | Chia giai đoạn, cắt Phase 3 trước. |

---

## 20. Câu hỏi mở: agent phải hỏi chủ dự án

Các quyết định sau ảnh hưởng kiến trúc. **Không tự quyết khi chưa có câu trả lời.**

1. Phiên bản Zeebe/Camunda đang dùng là gì (Zeebe độc lập hay Orchestration Cluster)? Hướng giải quyết license khi public là gì?
2. Lỗi không thuộc job (incident mapping, điều kiện) sẽ lấy qua đường nào: API của cluster hay exporter?
3. Worker dùng SDK do dự án tự viết, hay dùng client có sẵn với WebSocket là lớp trung gian? Mọi worker có bắt buộc đi qua platform không?
4. Cơ sở dữ liệu của platform hiện là gì? Có sẵn cơ chế migration, audit, phân quyền chưa?
5. Nhà cung cấp LLM mặc định và model cục bộ ưu tiên?
6. Remediation chạy ngay như một workflow trên Zeebe, hay bắt đầu bằng máy trạng thái nội bộ (mục 12)?
7. Kênh thông báo ưu tiên: Slack, Teams, email hay webhook tổng quát?
8. Ngôn ngữ giao diện và ngôn ngữ đầu ra của LLM (tiếng Việt, tiếng Anh hay cả hai)?
9. Quỹ thời gian còn lại và phạm vi nào có thể cắt?

---

## 21. Tài liệu tham khảo

Các nguồn đã dùng để hình thành ý tưởng (agent nên đọc nguồn gốc khi cần, vì nội dung có thể đã thay đổi):

- Camunda, "What's different in the Orchestration Cluster in Camunda 8.8": https://camunda.com/blog/2025/11/whats-different-orchestration-cluster-camunda-88/
- Camunda 8.9 release notes (agentic orchestration, MCP, A2A, kiểm thử AI agent): https://docs.camunda.io/docs/reference/announcements-release-notes/890/890-release-notes/
- Camunda, khái niệm incident: https://docs.camunda.io/docs/components/concepts/incidents/
- Camunda, "Licensing Update for Camunda 8 Self-Managed": https://camunda.com/blog/2024/04/licensing-update-camunda-8-self-managed/
- Kestra blueprint mô tả trường hợp worker crash khiến job bị giao lại liên tục mà không có incident (bên thứ ba, cần tự xác minh): https://kestra.io/blueprints/camunda-job-worker-contract-and-retry-backoff-gate
- Self-Healing Agentic Orchestrators (benchmark chèn lỗi, baseline retry-only): https://arxiv.org/abs/2606.01416
- Graph-Based Self-Healing Tool Routing (giảm gọi LLM bằng cách chỉ dùng LLM khi không có đường đi khả thi): https://arxiv.org/abs/2603.01548
- Self-healing pipeline cho dbt (chẩn đoán bằng metadata ngữ cảnh, kho tri thức các mẫu lỗi đã biết): https://www.paradime.io/guides/dbt-self-healing-pipeline-ai-agents
- Temporal, tài liệu về replay và versioning (tham khảo cho hướng mở rộng về an toàn khi thay đổi quy trình): https://docs.temporal.io/develop/java/versioning

---

*Hết tài liệu. Khi có thay đổi quyết định, hãy cập nhật các nhãn [CHỐT], [GIẢ ĐỊNH], [GỢI Ý] và mục 20 tương ứng.*
