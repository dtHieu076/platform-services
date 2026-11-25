
# TUYÊN BỐ TÍNH NĂNG — PERFORMANCE ANOMALY WATCH AGENT (A2)

**Dự án:** Workflow Platform — Self-Healing Agent
**Tính năng:** A2 — Performance Anomaly Watch
**Loại sản phẩm:** Tính năng nghiên cứu khoa học (research-grade feature)
**Trạng thái:** Tuyên bố thiết kế — xương sống cho triển khai
**Ngày:** 11/11/2026
**Căn cứ:** Báo cáo “Self-Healing Agent_đề xuất.md”, tài liệu “cấu trúc thư mục selfhealing & Đề xuất.md”, và hai vòng thảo luận thiết kế đa tín hiệu

---

## Lời mở

Tài liệu này là **tuyên bố ràng buộc** cho tính năng A2. Mọi quyết định thiết kế, mọi file được thêm/sửa, mọi đặc tả chi tiết trong quá trình triển khai **phải truy vết được** về một điều khoản trong tuyên bố này. Nếu một quyết định triển khai không truy vết được, quyết định đó hoặc sai, hoặc tuyên bố này thiếu — và tuyên bố phải được sửa trước, không phải code trước.

Tuyên bố được viết để **đứng vững trước phản biện khoa học**: mỗi tuyên bố đóng góp đều có dạng kiểm chứng được, mỗi tuyên bố phạm vi đều có dạng phản chứng được.

---

## Điều 1 — Tuyên bố định danh

**A2 là một agent giám sát hiệu năng workflow theo lịch, phát hiện suy giảm hiệu năng của BPMN element thông qua đa tín hiệu, chẩn đoán loại suy giảm dựa trên taxonomy ánh xạ pattern tín hiệu × loại thay đổi hệ thống, và chỉ sinh insight khi có đồng thời bằng chứng hiệu năng đa chiều và tương quan nhân quả với thay đổi gần đây; khi thiếu một trong hai, A2 im lặng và ghi audit.**

Ba mệnh đề trong định danh này là ba ràng buộc không thể thương lượng:

1. **Đa tín hiệu** — A2 không phải single-metric alert. Nó đọc ≥3 tín hiệu lõi và yêu cầu đồng thời bất thường.
2. **Chẩn đoán, không chỉ cảnh báo** — output của A2 là `DiagnosisType` có cấu trúc, không phải narrative tự do.
3. **Im lặng là hành vi hợp lệ** — A2 không có nghĩa vụ phải nói. Nó chỉ nói khi thỏa điều kiện kép ở Điều 5.

A2 **không** là: threshold alert có LLM wrapper; dashboard thông minh hơn; chatbot hỏi đáp về hiệu năng; công cụ tự động rollback.

---

## Điều 2 — Tuyên bố phạm vi

### 2.1. Trong phạm vi

| Khía cạnh                          | Phạm vi                                                                                                                            |
| ------------------------------------ | ----------------------------------------------------------------------------------------------------------------------------------- |
| **Đối tượng giám sát**   | BPMN element (service task, user task, gateway, event) trong process definition đang active                                        |
| **Tín hiệu đọc**           | Latency (p95, p99), throughput, retry rate, activation latency, worker heartbeat jitter, worker concurrency utilization             |
| **Nguồn dữ liệu**           | `StatBucket`, `JobRecord`, `WorkerSession`, `ChangeEvent`, topic config repository, BPMN definition                         |
| **Đối tượng tương quan** | Change event ở ba tầng: element (deploy BPMN), topic (config thay đổi), worker (version/resource thay đổi)                    |
| **Output**                     | `PerformanceInsight` có cấu trúc: `DiagnosisType`, `signalBreakdown`, `topologyContext`, evidence links, narrative ngắn |
| **Action**                     | Duy nhất `SuggestRollbackAction` — tạo suggestion có cấu trúc, không mutate instance                                       |
| **Trigger**                    | Scheduled (mặc định 15–30 phút), không phải failure                                                                          |
| **Người dùng tương tác** | Insight feed, audit view, feedback trên insight (USEFUL / FALSE_ALARM / ACKNOWLEDGED / DISMISSED)                                  |

### 2.2. Ngoài phạm vi (ràng buộc phủ định)

A2 **không được** làm những điều sau, kể cả khi thấy hữu ích:

1. **Không mutate process instance** — không retry, không update variable, không terminate, không move token.
2. **Không act lên Worker, Topic config, hay Environment** — chỉ READ (xem Điều 6).
3. **Không tự động rollback** — chỉ đề xuất.
4. **Không dùng LLM để phát hiện anomaly** — detection và diagnosis là deterministic (xem Điều 5).
5. **Không sinh insight khi thiếu bằng chứng kép** — im lặng là mặc định, không phải ngoại lệ.
6. **Không mở rộng sang process chưa có baseline** — cold start không phải lý do để hạ ngưỡng.
7. **Không thay thế `StuckDetector`** — hai cơ chế bổ sung, không loại trừ.

### 2.3. Ranh giới với các agent khác

| Agent                                | Ranh giới với A2                                                                                                                                                                                      |
| ------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Incident Agent                       | Incident chữa triệu chứng sau failure; A2 phát hiện xu hướng trước failure. A2 có thể phát hiện element đang chậm dần — incident agent chỉ biết khi job đã fail. Không gọi nhau. |
| BPMN Review Agent (A1)               | A1 đọc BPMN tĩnh (design-time); A2 đọc hành vi runtime. A2 có thể cung cấp dữ liệu “element nào hay chậm” để A1 ưu tiên review, nhưng tích hợp này ngoài phạm vi A2.           |
| Config Drift Agent (A3, tương lai) | A2 đọc topic config như change event source; A3 sẽ chủ động so sánh config snapshot. A2 dọn pipeline đọc cho A3, nhưng không làm thay A3.                                                 |

---

## Điều 3 — Tuyên bố đóng góp khoa học

Đây là phần quan trọng nhất của tuyên bố. Mỗi đóng góp phải **phát biểu được**, **kiểm chứng được**, và **phản chứng được**.

### Đóng góp 1 — Multi-signal anomaly schema cho workflow performance

**Phát biểu:** Suy giảm hiệu năng workflow không phải hiện tượng một chiều. Ba tầng tín hiệu — latency (p95, p99), throughput (jobs completed / window), reliability (retry rate) — cùng nhau phân biệt được bốn pattern suy giảm cơ bản (chậm nhẹ, nghẽn tài nguyên, suy giảm có lỗi, lỗi tiềm ẩn) mà single-metric p95 không phân biệt được.

**Kiểm chứng:** Trên cùng tập dữ liệu, so sánh precision/recall của multi-signal detector với single-metric p95 detector. Giả thuyết: multi-signal có precision cao hơn ở cùng recall, đặc biệt ở vùng “p95 tăng nhưng không có suy giảm thực”.

**Phản chứng:** Nếu multi-signal không cải thiện precision/recall so với single-metric trên dữ liệu thực, đóng góp này bị bác.

### Đóng góp 2 — Diagnosis taxonomy

**Phát biểu:** Có một ánh xạ có thể định nghĩa được giữa (pattern đa tín hiệu) × (loại change event tương quan) → (loại suy giảm). Ánh xạ này là tri thức miền được mã hóa, không phải suy luận LLM tự do.

Các `DiagnosisType` được tuyên bố:

- `RESOURCE_CONTENTION` — latency ↑, throughput ↓, worker jitter ↑, tương quan worker version change
- `LOGIC_REGRESSION` — latency ↑, throughput ↓, retry ~, tương quan process definition deploy
- `CONFIG_MISMATCH` — latency ↑, retry ↑, tương quan topic retry config change
- `CAPACITY_SHORTAGE` — activation latency ↑, throughput ↓, tương quan worker down/scale down
- `TRAFFIC_SHIFT` — p99 ↑ mạnh, p95 nhẹ, throughput ~ hoặc ↑, không có change event tương quan → suppress
- `UNKNOWN` — có anomaly đa tín hiệu nhưng không khớp taxonomy; ghi audit, không sinh insight

**Kiểm chứng:** Đo accuracy của `DiagnosisType` so với root cause thực tế (ground truth từ post-mortem hoặc label thủ công trên tập validation).

**Phản chứng:** Nếu accuracy của taxonomy không cao hơn “luôn đoán UNKNOWN” một cách có ý nghĩa thống kê, đóng góp này bị bác.

### Đóng góp 3 — Topology-weighted correlation

**Phát biểu:** Correlation score giữa anomaly và change event phải phản ánh khoảng cách nhân quả trong topology element → topic → worker. Change event ở tầng gần element hơn (qua topology) có trọng số cao hơn, và loại change event phải khớp với loại element bị ảnh hưởng.

**Kiểm chứng:** So sánh lead time (thời gian từ change event đến insight) và false positive rate giữa topology-weighted correlation và correlation phẳng (chỉ dựa trên khoảng cách thời gian).

**Phản chứng:** Nếu topology-weighted correlation không cải thiện lead time hoặc false positive rate, đóng góp này bị bác.

### Đóng góp 4 — Selective insight generation

**Phát biểu:** Việc yêu cầu đồng thời (a) đa tín hiệu coherent và (b) tương quan nhân quả đủ mạnh làm giảm false positive rate đáng kể so với threshold alert, trong khi vẫn giữ được recall ở mức chấp nhận được cho các suy giảm thực sự.

**Kiểm chứng:** Đo acceptance rate người dùng (tỉ lệ insight được đánh dấu USEFUL / tổng insight sinh ra) so với threshold alert đơn thuần. Ngưỡng kỳ vọng: acceptance rate > 60% (theo tiêu chí đánh giá trong báo cáo gốc).

**Phản chứng:** Nếu acceptance rate ≤ 60% sau giai đoạn thử nghiệm, hoặc nếu recall thấp đến mức bỏ sót suy giảm nghiêm trọng, đóng góp này bị bác.

### Câu phát biểu tổng hợp (dùng cho paper)

> *“Chúng tôi đề xuất Performance Anomaly Watch Agent — một cơ chế phát hiện và chẩn đoán suy giảm hiệu năng workflow dựa trên đa tín hiệu ba tầng (latency, throughput, reliability), kết hợp topology-weighted correlation tới change events ở mức element, topic và worker, và một diagnosis taxonomy ánh xạ pattern tín hiệu × loại thay đổi hệ thống thành loại suy giảm có cấu trúc. Cơ chế selective insight generation — chỉ sinh chẩn đoán khi có đồng thời bằng chứng hiệu năng đa chiều và tương quan nhân quả — giảm false positive rate so với threshold alert đơn metric, đồng thời tạo ra chẩn đoán loại suy giảm mà single-metric alert không thể tạo ra.”*

---

## Điều 4 — Tuyên bố kiến trúc

### 4.1. Vertical slice độc lập

A2 là một **vertical slice** dưới `agents/performance/`. Mọi thành phần của A2 — detector, signal extractor, analyzer, tool, action, runner — nằm trong slice này. A2 **không được** yêu cầu sửa code của `agents/incident/` hay `agents/bpmn-review/`.

Nếu phát hiện cần sửa code agent khác để A2 hoạt động, đó là **dấu hiệu thiết kế sai** — phải đưa phần chung lên `core/` qua một quyết định thiết kế riêng, có review, không được “vá” tạm.

### 4.2. Ranh giới `core/` vs `agents/performance/`

A2 chỉ được dùng từ `core/` những thứ **thực sự dùng chung** với ≥2 agent:

| Thành phần `core/`                     | A2 dùng cho                                       |
| ------------------------------------------ | -------------------------------------------------- |
| `core/llm/LlmGateway`                    | Viết narrative sau khi gate đã pass             |
| `core/policy/PolicyGate`                 | Evaluate risk của `SuggestRollbackAction`       |
| `core/tool/AgentTool` (interface)        | 3 tool của A2 implement interface này            |
| `core/action/ActionExecutor` (interface) | `SuggestRollbackAction` implement interface này |

A2 **không được** đưa vào `core/`:

- `MultiSignalScorer`, `DiagnosisTaxonomy`, `TopologyResolver`, bất kỳ signal extractor nào — đây là logic riêng của A2.
- Ngưỡng anomaly, trọng số tín hiệu, bảng ánh xạ taxonomy — đây là **tri thức miền của A2**, không phải cơ chế chung.

Khi (và chỉ khi) một agent thứ ba cần cùng cơ chế signal scoring, lúc đó mới xem xét đưa lên `core/` — theo Rule of Three.

### 4.3. Runner riêng, không dùng `core/runner/AgentRunnerCore`

`AgentRunnerCore` phục vụ incident lifecycle: session-based, có lease, có write budget. A2 là scheduled, stateless, không write vào instance. A2 có `PerformanceRunner` riêng trong `agents/performance/runner/`.

### 4.4. Domain split

Toàn bộ entity của A2 nằm trong `domain/performance/`. Không nhồi entity A2 vào `domain/incident/` hay `domain/platform/`.

---

## Điều 5 — Tuyên bố hợp đồng hành vi

Đây là phần định nghĩa **khi nào A2 nói, khi nào A2 im lặng, A2 không bao giờ làm gì**. Đây là hợp đồng mà implementation phải thỏa mãn từng điều.

### 5.1. Điều kiện sinh insight (bắt buộc thỏa cả hai)

A2 sinh `PerformanceInsight` **khi và chỉ khi**:

1. **Điều kiện hiệu năng:** $n_{anom} \geq 2$ tín hiệu đồng thời bất thường (|z| > 2 so với baseline), **hoặc** một tín hiệu có |z| > 4, **hoặc** $n_{anom} \geq 3$ có bao gồm throughput hoặc retry rate.
2. **Điều kiện nhân quả:** tồn tại ít nhất một `ChangeEvent` trong cửa sổ ±60 phút quanh change point ước lượng, đạt correlation score tối thiểu (ngưỡng cấu hình được, mặc định 0.5).

### 5.2. Hành vi khi thiếu một trong hai điều kiện

| Tình huống                                                            | Hành vi A2                                                                            |
| ----------------------------------------------------------------------- | -------------------------------------------------------------------------------------- |
| Anomaly đa tín hiệu, **không** có change event tương quan  | Ghi audit “anomaly without correlated change”, **không** sinh insight         |
| Có change event, **không** có anomaly đa tín hiệu           | Không làm gì (change event là chuyện bình thường)                              |
| Anomaly đơn tín hiệu (chỉ p95 tăng)                               | Ghi audit “WATCH”, **không** sinh insight                                     |
| Anomaly đa tín hiệu + correlation nhưng `DiagnosisType` = UNKNOWN | Ghi audit, **không** sinh insight (taxonomy không khớp = không đủ tự tin) |
| Cold start: baseline < N mẫu                                           | Không chạy element đó, ghi audit “insufficient baseline”                         |

### 5.3. Điều A2 không bao giờ làm

1. Không bao giờ mutate process instance, worker, topic config, hay environment.
2. Không bao giờ gọi LLM trước khi gate deterministic đã pass.
3. Không bao giờ sinh insight trùng lặp cho cùng (element, change event, cửa sổ thời gian) khi insight trước còn ở trạng thái NEW.
4. Không bao giờ hạ ngưỡng để “có gì đó nói” khi thiếu dữ liệu.
5. Không bao giờ tự động thực thi `SuggestRollbackAction` — action này chỉ tạo suggestion.
6. Không bao giờ che giấu việc đã suppress — mọi quyết định suppress đều vào audit log.

### 5.4. Điều kiện idempotency

Mỗi insight có `dedup_key = hash(element_id, change_event_id, time_window_start)`. Nếu insight cùng dedup_key đã tồn tại ở trạng thái `NEW` hoặc `ACKNOWLEDGED`, A2 cập nhật `last_seen_at` và `signal_breakdown` thay vì sinh insight mới.

### 5.5. Điều kiện cập nhật từ feedback

Feedback `FALSE_ALARM` trên một insight làm **tăng ngưỡng** correlation score tối thiểu cho element đó trong các chu kỳ sau (cơ chế học có kiểm soát, không tự động sửa toàn cục). Feedback `USEFUL` làm **giảm nhẹ** ngưỡng. Cơ chế hiệu chỉnh cụ thể được đặc tả trong `PerformanceAgentProperties` và có audit trail — không phải black box.

---

## Điều 6 — Tuyên bố dữ liệu và ranh giới READ/ACT

### 6.1. Bảng ranh giới READ vs ACT (ràng buộc với Trục C)

| Đối tượng Trục C | A2 READ?      | A2 ACT?   | Vai trò trong A2                                                           |
| --------------------- | ------------- | --------- | --------------------------------------------------------------------------- |
| Service / Worker      | ✅ Có        | ❌ Không | Tín hiệu Tầng 2 (heartbeat, concurrency) + change event source (version) |
| Topic config          | ✅ Có        | ❌ Không | Change event source (retry config, concurrency)                             |
| Environment           | ✅ Một phần | ❌ Không | Ngữ cảnh baseline (config snapshot khi so sánh)                          |

A2 **không mở rộng action set**. Action duy nhất vẫn là `SuggestRollbackAction`. Việc đọc Worker và Topic config tạo **pipeline READ** cho Trục C, để khi A3 hoặc agent tương lai muốn ACT, hạ tầng đọc đã có sẵn — nhưng bản thân A2 không ACT.

### 6.2. Ba tầng tín hiệu và vai trò của chúng

| Tầng                | Tín hiệu                                                                               | Tham gia anomaly score? | Tham gia correlation?                                   |
| -------------------- | ---------------------------------------------------------------------------------------- | ----------------------- | ------------------------------------------------------- |
| Tầng 1 (lõi)       | latency_p95, throughput, retry_rate                                                      | ✅ Có                  | ✅ Có (loại tín hiệu là một chiều của taxonomy) |
| Tầng 2 (làm giàu) | latency_p99, activation_latency, worker_heartbeat_jitter, worker_concurrency_utilization | ✅ Có                  | ✅ Có                                                  |
| Tầng 3 (ngữ cảnh) | Topic config state, worker version, environment config                                   | ❌ **Không**     | ✅ Có (là change event source)                        |

**Ràng buộc:** Tín hiệu Tầng 3 **không được** tham gia anomaly score. Lý do: config thay đổi là chuyện bình thường, không phải anomaly. Chỉ khi Tầng 1/2 bất thường và Tầng 3 có thay đổi tương quan, A2 mới nói.

### 6.3. Xử lý tín hiệu thiếu

Khi một tín hiệu không có sẵn (ví dụ `WorkerSession` chưa có heartbeat jitter), A2:

1. Bỏ qua tín hiệu đó trong anomaly score.
2. Ghi audit “partial signal” với danh sách tín hiệu thiếu.
3. **Không** hạ ngưỡng $n_{anom}$ yêu cầu — vẫn cần ≥2 tín hiệu bất thường trong số tín hiệu có sẵn.
4. **Không** sinh insight nếu số tín hiệu có sẵn < 2 (không đủ để đa tín hiệu có ý nghĩa).

---

## Điều 7 — Tuyên bố đánh giá

### 7.1. Metric đánh giá (bắt buộc đo)

| Metric                         | Định nghĩa                                                              | Ngưỡng kỳ vọng                                       | Cách đo                 |
| ------------------------------ | -------------------------------------------------------------------------- | -------------------------------------------------------- | ------------------------- |
| **Precision of insight** | % insight được người dùng đánh dấu USEFUL / tổng insight sinh ra | > 60%                                                    | Feedback người dùng    |
| **Recall of anomaly**    | % suy giảm thực sự (có trong ground truth) được A2 phát hiện      | Cần xác lập trên tập validation                     | So với label thủ công  |
| **Lead time**            | Thời gian từ change event đến khi A2 sinh insight                      | Cần so sánh với threshold alert                       | Timestamp diff            |
| **False positive rate**  | % insight bị đánh dấu FALSE_ALARM / tổng insight                      | < 20%                                                    | Feedback người dùng    |
| **Diagnosis accuracy**   | % insight có `DiagnosisType` khớp root cause thực tế                 | > 70% trên tập validation                              | So với post-mortem label |
| **Silence correctness**  | % lần A2 im lặng mà đúng là không có gì bất thường             | Cần đo để chứng minh im lặng không phải bỏ sót | Audit log + ground truth  |

### 7.2. Thiết kế thí nghiệm so sánh

A2 phải được đánh giá **so với baseline**, không phải trong chân không:

| Baseline                                              | Mục đích                                                             |
| ----------------------------------------------------- | ----------------------------------------------------------------------- |
| Threshold alert đơn metric (p95 > X cố định)     | Chứng minh đa tín hiệu + selective generation cải thiện precision |
| Single-metric + correlation (thiết kế A2 ban đầu) | Chứng minh đa tín hiệu cải thiện diagnosis                        |
| Correlation phẳng (không topology-weighted)         | Chứng minh topology weighting cải thiện lead time và false positive |

### 7.3. Điều kiện dừng (khi nào tuyên bố thất bại)

A2 được tuyên bố **không đạt mục tiêu nghiên cứu** nếu sau giai đoạn thử nghiệm:

1. Precision of insight ≤ 60% trên dữ liệu thực, **hoặc**
2. Diagnosis accuracy ≤ 70% trên tập validation, **hoặc**
3. Không cải thiện precision/recall so với baseline threshold alert đơn metric.

Khi đó, hướng đi là tinh chỉnh taxonomy và trọng số tín hiệu — **không phải** thêm feature mới.

---

## Điều 8 — Tuyên bố rủi ro và giới hạn

### 8.1. Rủi ro kỹ thuật đã biết

| Rủi ro                                           | Giảm thiểu                                                                                                                                  |
| ------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------- |
| Baseline nhiễm anomaly quá khứ                 | Baseline loại trừ cửa sổ đã marked anomaly; baseline theo cùng khung giờ/ngày trong tuần                                            |
| Nhiều element cùng dịch chuyển (cascade)      | Gộp thành insight cấp process nếu ≥3 element cùng process cùng dịch chuyển trong cùng cửa sổ (đặc tả ở `MultiSignalScorer`) |
| Correlation giả do nhiều change event gần nhau | Topology-weighted correlation + yêu cầu loại change event khớp loại element bị ảnh hưởng                                             |
| LLM over-correlate                                | LLM chỉ được gọi sau gate deterministic; narrative không được thêm thông tin ngoài `signalBreakdown` và `topologyContext`    |
| Feedback người dùng thiên lệch               | Hiệu chỉnh chỉ áp dụng cho element cụ thể, không toàn cục; có audit trail                                                          |

### 8.2. Giới hạn khoa học đã biết

1. **Taxonomy là tri thức miền, không phải học tự động.** Đây là lựa chọn có chủ đích — taxonomy học tự động sẽ khó kiểm chứng và khó giải thích. Hướng mở rộng sau này: dùng feedback để tinh chỉnh trọng số trong taxonomy, không thay đổi cấu trúc taxonomy.
2. **Ground truth cho `DiagnosisType` cần xây thủ công.** Đây là chi phí nghiên cứu không thể tránh — không có ground truth thì không có đánh giá khoa học.
3. **A2 không phát hiện suy giảm chưa từng có trong taxonomy.** Nếu một loại suy giảm mới xuất hiện, A2 sẽ ghi audit “UNKNOWN” thay vì đoán. Đây là hành vi đúng — thà im lặng còn hơn đoán sai.
4. **A2 không thay thế observability truyền thống.** Nó bổ sung lớp chẩn đoán, không thay dashboard.

---

## Điều 9 — Tuyên bố lộ trình triển khai

Triển khai A2 được chia thành **bốn giai đoạn**, mỗi giai đoạn có **điều kiện hoàn thành** rõ ràng. Không chuyển giai đoạn khi điều kiện chưa đạt.

### Giai đoạn 0 — Chuẩn bị (trước khi code)

**Điều kiện hoàn thành:**

- Chốt trọng số ban đầu $w_s$ cho từng tín hiệu (expert prior, ghi vào `PerformanceAgentProperties`)
- Chốt bảng ánh xạ `DiagnosisTaxonomy` đầy đủ (5 loại + UNKNOWN)
- Chốt ngưỡng correlation score tối thiểu
- Xác định nguồn ground truth cho đánh giá `DiagnosisType`
- Refactor `pipeline/` → `core/` + `agents/` (theo tài liệu cấu trúc, làm **trước** khi bắt đầu A2)

### Giai đoạn 1 — Signal layer (đọc và tính toán)

**Điều kiện hoàn thành:**

- 6 signal extractor hoạt động, có unit test
- `MultiSignalScorer` tính đúng $z_s$, $n_{anom}$, $S$, phân loại WATCH/STRONG/CRITICAL
- Chạy được trên dữ liệu lịch sử, đối chiếu thủ công với một số cửa sổ đã biết
- Audit log ghi đầy đủ “partial signal”

### Giai đoạn 2 — Correlation và diagnosis (chẩn đoán)

**Điều kiện hoàn thành:**

- `TopologyResolver` xây đúng topology graph element → topic → worker
- `ChangeCorrelationAnalyzer` query change event đa tầng, tính correlation có trọng số topology
- `DiagnosisTaxonomy` ánh xạ đúng pattern → `DiagnosisType`
- Test với dữ liệu lịch sử có change event đã biết, đối chiếu `DiagnosisType` với root cause thực tế

### Giai đoạn 3 — Gate và insight generation (hợp đồng hành vi)

**Điều kiện hoàn thành:**

- `PerformanceAnomalyGate` thỏa **từng điều** trong Điều 5.1, 5.2, 5.3
- Idempotency (Điều 5.4) hoạt động — không sinh insight trùng
- LLM narrative chỉ được gọi sau gate pass, không thêm thông tin ngoài context
- Audit log đầy đủ cho mọi quyết định suppress

### Giai đoạn 4 — Đánh giá và feedback loop

**Điều kiện hoàn thành:**

- Insight feed + audit view + feedback endpoint hoạt động
- Cơ chế hiệu chỉnh từ feedback (Điều 5.5) hoạt động với audit trail
- Chạy thí nghiệm so sánh với 3 baseline ở Điều 7.2
- Đo đủ 6 metric ở Điều 7.1
- Quyết định: tiếp tục tinh chỉnh, hay tuyên bố đạt/không đạt theo Điều 7.3

---

## Điều 10 — Tuyên bố truy vết

Mọi file được thêm/sửa trong quá trình triển khai A2 phải khai báo **truy vết về tuyên bố này**. Ví dụ trong commit message hoặc trong Javadoc đầu file:

- `BaselineAnomalyDetector` → Điều 5.1 (điều kiện hiệu năng), Điều 6.2 (ba tầng tín hiệu)
- `DiagnosisTaxonomy` → Điều 3 (Đóng góp 2), Điều 5.2 (UNKNOWN → suppress)
- `TopologyResolver` → Điều 3 (Đóng góp 3), Điều 6.1 (READ-only Trục C)
- `PerformanceAnomalyGate` → Điều 5.1–5.5 (toàn bộ hợp đồng hành vi)

Nếu một file không truy vết được về điều khoản nào, file đó **không được merge**.

---

## Điều 11 — Tuyên bố bất biến

Ba bất biến sau **không được vi phạm** trong bất kỳ giai đoạn nào, kể cả khi có áp lực deadline hay yêu cầu demo:

1. **Bất biến im lặng:** A2 không bao giờ sinh insight khi thiếu một trong hai điều kiện ở Điều 5.1. Không có ngoại lệ “demo”, “test”, “POC”.
2. **Bất biến READ-only với instance:** A2 không bao giờ mutate process instance. `SuggestRollbackAction` chỉ tạo suggestion có cấu trúc.
3. **Bất biến deterministic trước LLM:** LLM không bao giờ được gọi trước khi gate deterministic đã pass. Detection và diagnosis là deterministic; LLM chỉ diễn giải.

Vi phạm bất biến = tính năng bị tuyên bố **không đạt tiêu chuẩn nghiên cứu**, bất kể metric đánh giá khác.

---

## Kết tuyên bố

Tuyên bố này là **hợp đồng** giữa thiết kế và triển khai. Nó định nghĩa A2 là gì, A2 đóng góp gì, A2 không bao giờ làm gì, và làm sao biết A2 thành công hay thất bại.

Ba câu tóm tắt toàn bộ tuyên bố:

1. **A2 chẩn đoán, không chỉ cảnh báo** — output là `DiagnosisType` có cấu trúc từ taxonomy, không phải narrative tự do.
2. **A2 chỉ nói khi có bằng chứng kép** — đa tín hiệu coherent **và** tương quan nhân quả; thiếu một trong hai thì im lặng và ghi audit.
3. **A2 đọc rộng, không act rộng** — đọc Worker và Topic config để làm tín hiệu và change event, nhưng action duy nhất vẫn là `SuggestRollbackAction`.

Khi có xung đột giữa tuyên bố này và một yêu cầu triển khai cụ thể, **tuyên bố này thắng** cho đến khi tuyên bố được sửa qua một quyết định thiết kế có ghi chép.

---

**Người lập:** Nhóm phát triển Workflow Platform
**Trạng thái:** Tuyên bố thiết kế — hiệu lực từ khi được thông qua
**Tài liệu tham chiếu bắt buộc:** “Self-Healing Agent_đề xuất.md”, “cấu trúc thư mục selfhealing & Đề xuất.md”
