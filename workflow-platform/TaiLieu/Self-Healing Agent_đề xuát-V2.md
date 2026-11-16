# BÁO CÁO CHIẾN LƯỢC: TỪ "3 AGENT" SANG "AGENT PLATFORM"

*Tư cách: chuyên gia product & kiến trúc, sau khi tiếp thu đánh giá từ cả hai góc nhìn và đối chiếu trực tiếp với codebase.*

---

## PHẦN I — CHẨN ĐOÁN HIỆN TRẠNG

### 1. Verdict từng agent

**Incident Agent — Tài sản quý chưa khai thác.**
Đây là agent duy nhất có đủ vòng lặp: detect → investigate → plan → act → verify → report. Runtime thật (session manager, policy gate, action registry, approval flow, criteria gate). Nhưng ba lỗ hổng khiến output kém: pipeline input sai lệch (worker resolution trả rỗng, job metadata và worker log pre-load luôn rỗng), nhiều adapter action là placeholder trả UUID giả, và không có UI nào để user thấy agent đã làm gì. Kết quả: user không biết agent đã chạy, và khi chạy thì chất lượng phụ thuộc vào loại failure — chỉ JOB_FAILED đơn giản là hoạt động tốt.

**BPMN Agent — Đúng vấn đề, sai trigger, sai framing.**
Anti-pattern rules hiện tại (thiếu correlation key, thiếu default flow, thiếu retry) là kiến thức cơ bản mà Camunda Modeler đã cảnh báo sẵn. User dùng design tool chuyên nghiệp sẽ thấy "agent không nói gì mới". Trong khi đó, phần thực sự có giá trị nằm ở chỗ khác: khi deploy fail, Zeebe trả error message cryptic, LLM giải thích được — nhưng nó bị chôn trong một page review riêng thay vì nhét vào chính modal deploy error. Tỷ lệ giá trị/công sức đang bị đảo ngược: 90% giá trị nằm ở 10% scope.

**Performance Agent — Feature chết từ ngày đầu, không phải vì thuật toán.**
Thuật toán đa tín hiệu + tương quan topology là cách tiếp cận đúng. Nhưng cold start 72 giờ + 20 bucket baseline khiến startup phải chờ vài ngày mới thấy output. Detector chỉ fire khi coherent anomaly (nhiều z-score cao cùng lúc) — nghĩa là trend tăng dần trong nhiều ngày không bao giờ được surface. Empty state khi không có anomaly không giải thích được là "đang học" hay "hỏng". Ba điều này cộng lại: user vào lần đầu thấy trang trống, kết luận tính năng chết, không quay lại.

### 2. Ba nguyên nhân gốc

**Nguyên nhân 1 — Agent im lặng khi không có sự kiện.**
Agent hoạt động event-driven. Không có event → không có gì trên UI → user thấy empty state → tưởng hỏng. Trong khi đó, các trạng thái "đang quét", "đang học baseline", "đã kiểm tra X phút trước, không có gì bất thường" đều là **thông tin có giá trị** nhưng không được surface. Đây là lý do lớn nhất khiến agent trông "chưa hoàn thiện" trong mắt user dù runtime đã ổn.

**Nguyên nhân 2 — Pipeline input có bug âm thầm.**
Nhiều thành phần trong evidence pipeline trả rỗng thay vì báo lỗi. LLM nhận context thiếu data nhưng không được nói "context thiếu" — nó tiếp tục phân tích và trả kết quả trông có vẻ hợp lý nhưng sai hướng. Đây là dạng hỏng nguy hiểm hơn crash, vì nó làm user mất niềm tin một khi phát hiện. Đồng thời, một số action adapter vẫn là placeholder (bulk retry, migrate instances, suspend running instances) — tức là agent có thể "thành công" giả trên một số path mà không thực sự làm gì.

**Nguyên nhân 3 — Framing capability thay vì outcome.**
Documentation, empty state, và cả cách đặt tên feature đều đang kể "agent có thể làm X". Nhưng thứ user trả tiền không phải "có thể làm X" — đó là "đã làm X giúp tôi hôm qua, tiết kiệm Y giờ". Sự khác biệt này nhỏ về câu chữ nhưng là toàn bộ khác biệt giữa "feature nice-to-have" và "feature must-have". Hiện tại chưa có bất kỳ chỗ nào trong hệ thống trả lời được câu hỏi "tháng này agent tiết kiệm cho tôi bao nhiêu".

### 3. Định vị lại chiến lược

Ba thông điệp cần thay đổi cách nghĩ trước khi làm bất kỳ dòng code nào:

**Thông điệp 1 — Runtime là moat, ba agent là demo của runtime đó.**
Cái khó xây không phải ba agent. Cái khó là session management có plan + compaction + lease, policy gate phân tầng L0/L1/L2, approval flow có HMAC signature, criteria gate chống LLM hallucinate "xong rồi", playbook learning từ ca resolve thành công, và full trace cho compliance. Runtime này đã ở mức production-ish. Ba agent chỉ là proof of concept. Khi nói với enterprise, phải định vị là "agent runtime đã được kiểm chứng qua 3 use case production", không phải "chúng tôi có 3 agent".

**Thông điệp 2 — Bán outcome, không bán capability.**
"Agent có thể retry incident" — user đáp: "Camunda Operate cũng có nút retry, tôi tự bấm được". "Tuần này agent tự xử lý 12 incidents, 8 cái không cần human touch, tiết kiệm 6.5 giờ on-call" — user đáp: "Nếu tháng nào cũng vậy thì tôi cắt được nửa on-call rotation". Cùng một năng lực, hai cách kể, hai mức giá trị cảm nhận khác nhau hoàn toàn.

**Thông điệp 3 — Agent tốt là agent không cần bật.**
Agent không phải một trang riêng user phải mở. Agent là **lớp thông tin phủ lên mọi screen**: khi user mở incident, họ thấy agent đã triage gì; khi mở process, họ thấy agent đang theo dõi element nào; khi deploy fail, họ thấy nút "giải thích lỗi này". Ambient intelligence, không phải destination page. Đây là thay đổi về **kiến trúc thông tin** trước khi thay đổi về code.

---

## PHẦN II — CẢI TIẾN BACKEND

Nhóm theo mục đích, không theo timeline. Nhưng có thứ tự phụ thuộc — ghi rõ ở đầu mỗi nhóm.

### NHÓM A — Sửa nền tảng (BLOCKING)
*Không được surface bất cứ thứ gì lên UI trước khi nhóm này xong. Nếu show trước, sẽ quảng cáo chính cái bug.*

**A1. Sửa input pipeline của Incident Agent.**
Đây là việc quan trọng nhất trong toàn bộ danh sách. Ba lỗ hổng:
- Worker resolution trả về rỗng thay vì worker thực. Silence signal extractor và worker silent detector không bao giờ thấy worker — không báo lỗi, chỉ trả empty. LLM nhận context không có worker và kết luận sai hướng. Cần populate thật từ registry.
- Worker log và job metadata trong failure context luôn rỗng. LLM phải gọi tool on-demand, nhưng nếu worker đã offline thì tool không lấy được gì và LLM không có manh mối. Cần pre-load log của job fail gần nhất trước khi gọi LLM.
- Lịch sử failure trên cùng element không được query trong context. Agent không biết "element này fail lần thứ 5 trong tuần". Cần thêm query này.

**A2. Hoàn thiện các adapter placeholder.**
Ba adapter trả UUID giả cần được wire thật: bulk retry qua background job, migrate instances, suspend running instances khi archive. Đây không chỉ là vấn đề "chưa xong" — agent có thể báo "thành công" trong khi không làm gì, phá niềm tin một khi user phát hiện.

**A3. Đo lường ROI (thêm field vào agent session).**
Đây là điều cả hai reviewer trước đều nói "cần có metric" nhưng không ai chỉ ra cụ thể. Cần thêm vào session:
- Số phút manual estimate (heuristic theo loại failure và số instance)
- Số lần human touch (đếm approval, human answer, manual resolve)
- Số action agent tự chạy thành công không cần can thiệp

Ba con số này là nền tảng để tính "tiết kiệm X giờ on-call" — con số CFO đọc được. Không có nó, không bán được gói VIP.

### NHÓM B — Instrumentation & artifact
*Điều kiện: nhóm A đã xong. Artifact chỉ có giá trị khi nội dung chứa nó đúng.*

**B1. Post-incident report generator.**
Sau khi session complete, sinh một document markdown/HTML gồm: timeline (started, detected, resolved, duration), root cause, actions taken với policy decision cho từng cái, verification results, follow-up recommendations. Lưu vào DB, có endpoint export. Đây là artifact tangible để user copy vào Slack/email — CEO đọc 30 giây là hiểu, không cần biết "agent runtime" là gì.

**B2. Agent trace exporter.**
Endpoint trả về full session trace theo thứ tự step, đủ thông tin để FE render chain-of-thought: model turn content, tool call với args, tool result, policy decision với reason, evidence refs, criteria results. Đây là dữ liệu đã có trong DB nhưng chưa có endpoint clean để FE dùng. Cần đảm bảo trace phản ánh **đúng** những gì đã xảy ra (bao gồm cả các denied action), không chỉ happy path.

### NHÓM C — Demo infrastructure
*Điều kiện: chạy song song được với nhóm A/B. Đây là "bánh mì kẹp" cho sales, không phải hạ tầng chính.*

**C1. Demo data seeder.**
Một profile riêng seed: 2-3 environment giả, 4-5 process definition với BPMN đa dạng, 20-30 process instance trong đó 3-5 đang fail, 50-80 job record với error messages đa dạng (timeout, type mismatch, worker offline, third-party 500), 20+ stat bucket cho mỗi element để có baseline performance, vài change event (deploy, config change), 2-3 incident đã resolve sẵn để có playbook. Mục đích: khi demo, mở app ra thấy ngay hoạt động, không phải setup 30 phút.

**C2. Deterministic model adapter cho demo.**
Một adapter thay thế LLM gateway trong demo mode, trả response scripted theo từng scenario. Lý do: pitch sẽ chạy nhiều lần, không thể để Groq trả lời khác nhau mỗi lần hoặc timeout giữa lúc demo. Đây là đầu tư nhỏ nhưng giảm rủi ro demo gãy rất lớn.

**C3. Seeded historical timeline.**
Ngoài instance hiện tại, seed thêm activity 7-14 ngày trước để performance baseline có sẵn khi demo. Không có cái này, performance agent vẫn hiện "đang học" trong demo — mất toàn bộ giá trị pitch.

### NHÓM D — Reframe 2 agent yếu
*Điều kiện: độc lập với A/B/C. Có thể làm cuối.*

**D1. BPMN Agent → chuyển thành "Deploy Error Assistant" + "Batch BPMN Audit".**

Hai việc tách biệt:
- **Error Assistant (primary value):** Giữ duy nhất phần error intake — khi deploy fail, LLM giải thích error message của Zeebe bằng tiếng Việt, kèm suggested patch dạng text. Bỏ auto-patch khỏi flow chính (quá rủi ro, user không tin), bỏ page review riêng.
- **Batch Audit (secondary value):** Thêm action "Audit toàn bộ BPMN" ở list page — scan tất cả version đang active, trả về top rủi ro runtime. Reframe ngôn ngữ từ "anti-pattern" (nghe như code review) sang "production risk" (nghe như tôi quan tâm vận hành). Ví dụ: "Token có thể treo khi gateway không match", "Incident storm nếu service task fail vì không retry".

**D2. Performance Agent → chuyển thành "Ambient Diagnosis".**

Bốn thay đổi:
- **Hạ cold start:** Giảm learning window từ 72 giờ xuống 6-12 giờ, giảm min bucket từ 20 xuống 6. Với startup, 6-12 giờ là đủ để có signal thô.
- **Đổi điều kiện fire:** Hiện tại chỉ fire khi coherent anomaly (nhiều z-score cao cùng lúc). Cần thêm **trend-based trigger**: p95 tăng >20% trong 24 giờ so với 7 ngày trước → fire mềm (không phải alert, mà là "xu hướng"). Đây là loại suy giảm phổ biến nhất ở startup, hiện tại bị bỏ qua hoàn toàn.
- **Static insight generator (không cần baseline):** Thêm ba loại insight không cần learning window: element có retry rate cao nhất tuần này, worker online nhưng không pick job nào trong 7 ngày, element không có job nào trong 14 ngày nhưng BPMN vẫn active. Những cái này có ngay từ ngày 1, không phụ thuộc cold start.
- **Trend data cho mọi element:** Không chỉ hiện insight khi có anomaly. Luôn hiện trend (p95, throughput, retry) cho mọi element có baseline. Detector dùng z-score để **alert**, không dùng để quyết định **hiển thị**.

### NHÓM E — Cross-agent intelligence
*Điều kiện: nhóm A/B/D xong. Đây là bước nâng cao, không bắt buộc cho MVP nhưng tạo khác biệt lớn.*

Agent hiện tại chạy song song, không nói chuyện với nhau. Giá trị agentic lớn nhất nằm ở **correlation** — không phải từng agent giỏi hơn, mà là từ ba agent ghép lại thành một bức tranh.

Ba thay đổi:
- **Performance insight query failures:** Khi tạo performance insight cho một element, query failures 30 ngày qua trên cùng element đó. Nếu có, thêm vào topology context. UI sẽ hiện "Pattern này trùng incident #abc123 2 tháng trước — chạy lại playbook?"
- **Incident agent query performance:** Khi investigate một failure, query xem element đó có performance anomaly đang mở không. Nếu có, đưa vào briefing. Agent sẽ biết "đây không phải lỗi cô lập, element này đang degrade 3 ngày nay".
- **BPMN agent query incidents:** Khi review BPMN, query xem các element trong BPMN có incident history không. Rule "service task thiếu retry" sẽ mạnh hơn nhiều khi kèm "element này đã fail 12 lần trong 30 ngày".

---

## PHẦN III — CẢI TIẾN FRONTEND

### NHÓM A — Surface agent đang làm gì
*Điều kiện: BE nhóm A + B2 (trace exporter) xong.*

**A1. Agent Trace Timeline (component trung tâm).**

Đây là component quan trọng nhất của toàn bộ FE work. Render session trace dạng chat-like nhưng theo cấu trúc:
- Model reasoning turns (agent đang nghĩ gì)
- Tool calls (gọi tool nào, args gì)
- Tool results (evidence trả về)
- Policy decisions (AUTO/APPROVAL/DENY + lý do, có highlight màu)
- Plan updates (khi agent replan)
- Criteria check results (verify pass/fail)
- Final report

Cho phép collapse từng block. Trạng thái chờ approval có action button inline (Approve/Reject). Đây là "chain-of-thought visualization" — user không cần tin agent mù quáng, họ **thấy** agent làm việc, thấy cả những lần agent bị deny, thấy agent đổi plan khi gặp trở ngại.

**A2. Agent Presence Bar (chỉ build sau khi BE nhóm A xong).**

Bar cố định trên Selfhealing area: "Đang quan sát: X element · Y failure đang mở · quét lần cuối Z giây trước". Trạng thái lấy từ health endpoint. Mục đích: user luôn thấy agent "đang ở đó" kể cả khi không có sự kiện. Đây là cách chống empty state hiệu quả nhất.

Quan trọng: bar này chỉ honest khi BE nhóm A xong. Nếu build trước, nó sẽ hiện "0 worker đang theo dõi" — quảng cáo bug thay vì che bug.

**A3. Shadow mode view.**

Với các failure chưa đủ điều kiện trigger agent (chưa cấu hình LLM provider, severity thấp), vẫn hiển thị "Agent đề xuất (shadow): đây là những gì agent sẽ làm nếu được chạy". User thấy giá trị trước khi cấu hình. BE cần shadow-evaluate (read-only) — chưa có sẵn, cần thêm.

### NHÓM B — Surface kết quả (artifact)
*Điều kiện: BE nhóm B xong.*

**B1. Post-incident report view.**

Hiển thị report dưới dạng document (không phải JSON). Action: copy to clipboard, download markdown, share link. Đây là artifact để user mang đi chỗ khác — Slack, email, ticket Jira. Chính là thứ bán được VIP.

**B2. Deploy error assistant inline.**

Trong modal deploy error hiện tại, thêm nút "Giải thích lỗi này" thay vì user phải đọc stack trace Zeebe. Click → panel expand hiển thị: LLM explanation bằng tiếng Việt, suggested fix dạng text (không phải auto-patch — user copy thủ công vào Modeler). Đây là 10% công sức, 90% giá trị của BPMN agent.

**B3. Performance insight inline.**

Bỏ trang "Performance Insights" riêng. Thay bằng:
- Process Detail: card nhỏ "Agent đang theo dõi X element. 1 anomaly, 2 learning"
- Instance Detail: nếu instance chậm so với baseline, banner nhỏ "Instance này chậm hơn baseline 3x. [Xem]"
- Click "Xem" → hiện panel correlation: "P95 tăng sau deploy #42 lúc 12:15 hôm qua"

### NHÓM C — Trust journey
*Điều kiện: BE nhóm A xong. Có thể làm song song nhóm B.*

**C1. Autonomy progression UI.**

Hiện tại autonomy level L0/L1/L2 là config ẩn trong settings, 95% user để mặc định. Cần đưa lên thành journey hiển thị:

Bốn giai đoạn:
1. **Quan sát** — agent phân tích, không act. User thấy agent "định làm gì".
2. **Đề xuất** — agent đề xuất, user approve từng cái. User thấy agent "đề xuất tốt".
3. **Tự động có duyệt** — agent tự chạy LOW risk, HIGH risk cần approve. User thấy agent "không bất ngờ".
4. **Tự động** — agent tự chạy khi khớp playbook đã duyệt. User thấy "tiết kiệm thời gian".

Hiển thị progression bar, trạng thái hiện tại, và nút "Nâng lên bước tiếp" với preview tác động. Trust đến từ **trải nghiệm qua thời gian**, không phải config — nhưng config phải được product hóa thành journey để user đi qua đúng các bước.

### NHÓM D — Bán hàng & compliance
*Điều kiện: BE nhóm A3 (ROI instrumentation) xong.*

**D1. ROI Dashboard (cho CTO).**

Trang tổng hợp: "Tháng này: X incidents, Y auto-resolved (Z%), trung bình resolve trong T giây, ước tính tiết kiệm H giờ on-call". Breakdown theo action type, theo severity, theo process. Export được PDF. Đây là con số CFO đọc được, là câu trả lời cho "nếu mua VIP tháng sau tiết kiệm bao nhiêu".

**D2. Audit Export (cho compliance).**

Trang filter session theo env/time/outcome/action type. Export CSV/PDF với đầy đủ trace: ai approve cái gì, khi nào, với policy decision gì, verify bằng criteria nào. Đây là thứ compliance officer cần để ký off — và là thứ enterprise không thể thiếu.

**D3. Home aggregate card.**

Trên dashboard chính, một card nhỏ: "Tuần này: 12 incidents auto-resolved · 3 element degrade · 8 BPMN rủi ro · 45 phút on-call tiết kiệm". Đây là cái đầu tiên user thấy khi login — không phải empty state. Nó trả lời câu hỏi "agent đã làm gì cho tôi" trong 5 giây.

---

## PHẦN IV — ĐO LƯỜNG THÀNH CÔNG

Ba nhóm metric để biết mình đang đi đúng hướng.

**Metric kỹ thuật (BE):**
- Tỷ lệ session có input pipeline integrity (worker resolution non-empty) — phải > 90%
- Tỷ lệ session có full trace export được — phải 100%
- Tỷ lệ auto-resolved incidents — mục tiêu > 50% (so với baseline hiện tại)
- Report generation success rate — phải > 95%

**Metric UX (FE):**
- Time from login đến khi user thấy "agent đã làm gì" — phải < 10 giây
- Tỷ lệ session có user expand trace (engagement signal) — phải > 30%
- Tỷ lệ report được copy/share — phải > 20%
- NPS sau demo với ops engineer — mục tiêu > 40

**Metric kinh doanh (quan trọng nhất):**
- On-call hours saved per month — con số này trả lời được "có nên mua VIP không"
- Cost per incident (before/after) — dùng để tính ROI
- Tỷ lệ incidents không cần human touch — con số "agent tự lo được bao nhiêu"
- "Nếu không có agent sáng mai dậy lúc mấy giờ" — câu hỏi này trả lời được bằng ba con số trên

---

## PHẦN V — NGUYÊN TẮC THIẾT KẾ (CHECKLIST BẮT BUỘC)

Mọi feature mới từ giờ phải pass 5 câu hỏi này trước khi ship. Không pass — không ship.

1. **Có surface agent đang làm gì trong vòng 10 giây user mở app không?**
   Nếu user phải click 3 lần mới thấy agent — fail.

2. **Có artifact tangible không?**
   Agent chạy xong có sinh ra thứ gì user copy/mang đi được không (report, link, export)? Nếu chỉ có JSON trong DB — fail.

3. **Có metric nói "tiết kiệm X" không?**
   Feature này đóng góp vào con số ROI nào? Nếu không đo được — fail.

4. **Có chạy được khi không có sự kiện không?**
   Khi 0 incident, 0 anomaly, 0 deploy — user thấy gì? Nếu thấy empty state vô nghĩa — fail.

5. **Có honest về giới hạn không?**
   Khi agent skip (không có LLM, không đủ baseline, bị deny) — user có biết không? Nếu skip trong im lặng — fail.

Năm nguyên tắc này quan trọng hơn bất kỳ code nào. Áp dụng chúng vào việc quyết định build gì tiếp theo. Một feature pass cả 5 sẽ tự động là "agentic" trong mắt user. Một feature fail câu 4 hoặc 5 sẽ luôn cảm giác "chưa hoàn thiện" bất kể code bên trong tốt đến đâu.

---

## KẾT LUẬN

Bạn không thiếu agent. Bạn không thiếu AI. Bạn không thiếu kiến trúc.

Bạn đang có **runtime tốt nhưng chưa có story**. Story đúng không bắt đầu từ "agent có thể làm gì". Nó bắt đầu từ "incident #1234 hôm qua" — và kết thúc bằng "agent xử lý trong 90 giây, đây là trace, đây là report, đây là 4 giờ on-call tiết kiệm tháng này".

Ba việc cần làm ngay, không phải làm tuần sau:
1. **Fix input pipeline** (BE nhóm A) — không fix, mọi thứ khác chỉ là trang trí.
2. **Instrument ROI** (BE A3) — không có số, không bán được VIP.
3. **Post-incident report + trace UI** (BE B + FE A1) — đây là artifact chứng minh story.

Ba việc còn lại (demo mode, reframe 2 agent, trust journey, ROI dashboard, audit export) là **để hoàn thiện pitch** — nhưng ba việc đầu tiên là **để pitch trung thực**.

Câu hỏi cuối cùng để bạn tự trả lời: **"Nếu ngày mai một CTO hỏi 'show tôi xem agent đã tiết kiệm gì cho tôi tháng này', tôi có mở được một màn hình trả lời trong 30 giây không?"**

Nếu có — ship. Nếu chưa — đó là việc ưu tiên số một. Mọi thứ khác đợi.