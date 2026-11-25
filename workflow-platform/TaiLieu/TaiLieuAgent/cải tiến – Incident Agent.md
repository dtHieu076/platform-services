# **Báo cáo đề xuất cải tiến – Incident Agent Context & Cost Management**

## **1. Mục tiêu**

Cải tiến cơ chế quản lý Context của Incident Agent nhằm giảm chi phí LLM trên mỗi Incident Session, hạn chế context phình to qua nhiều vòng Tool Calling, nhưng vẫn bảo toàn khả năng ghi nhớ tiến trình điều tra và đưa ra quyết định chính xác.

Định hướng tham khảo cách các coding agent như Claude Code và Codex quản lý lịch sử hội thoại, context window, compaction và truy xuất dữ liệu theo nhu cầu.

## **2. Vấn đề hiện tại**

Theo thiết kế Incident Agent đã phân tích, mỗi vòng gọi LLM đều dựng lại request từ System Prompt, Failure Briefing, lịch sử Agent, Plan và Tool Specifications.

Điều này tạo ra ba vấn đề:

| Vấn đề                                    | Tác động                                                   |
| ----------------------------------------- | ---------------------------------------------------------- |
| Lịch sử hội thoại tiếp tục được gửi lại   | Input token và chi phí có thể tăng theo số vòng lặp        |
| Compaction chủ yếu xử lý Tool Result cũ   | MODEL_TURN cũ vẫn có thể làm context tăng                  |
| Chưa quản lý ngân sách token toàn request | Không kiểm soát chặt tổng context thực tế được gửi đến LLM |

Hệ thống đã có nền tảng ban đầu: lưu lịch sử, nén một phần Tool Result, lưu Evidence và thống kê prompt/completion/cached tokens. Vì vậy, đây là bài toán **nâng cấp cơ chế quản lý context hiện có**, không phải xây dựng lại Agent.

## **3. Tham khảo kiến trúc Claude Code và Codex**

Không nên chỉ tham khảo cách hai sản phẩm nén lịch sử. Điểm đáng học là cách họ thiết kế toàn bộ vòng đời Context.

| Hệ thống        | Cơ chế đáng tham khảo                                                                 | Bài học cho Incident Agent                                             |
| --------------- | ------------------------------------------------------------------------------------- | ---------------------------------------------------------------------- |
| **Claude Code** | Prompt Caching, sắp xếp nội dung ổn định trước nội dung biến động, compaction lịch sử | Tối ưu cache hit và thay lịch sử cũ bằng bản tóm tắt                   |
| **Codex**       | Tự động compaction khi vượt ngưỡng context; thay input cũ bằng context đã compact     | Có ngưỡng compaction rõ ràng và cơ chế tiếp tục session sau compaction |

Anthropic công bố rằng Claude Code tổ chức prompt theo thứ tự System Prompt và Tools ổn định, sau đó mới đến context dự án và hội thoại. Họ cũng theo dõi cache hit rate như một chỉ số vận hành quan trọng.&#x20;

OpenAI mô tả Codex sử dụng cơ chế compaction tự động khi vượt ngưỡng, thay thế input cũ bằng một danh sách context nhỏ hơn để tiếp tục công việc.&#x20;

**Định hướng áp dụng:** học nguyên lý và kiến trúc, không nhất thiết sao chép cách triển khai riêng của từng nhà cung cấp.

## **4. Phạm vi cải tiến đề xuất**

Tôi đề xuất chia thành 5 hạng mục:

| Hạng mục           | Nội dung cải tiến                                                                   | Ưu tiên |
| ------------------ | ----------------------------------------------------------------------------------- | ------- |
| Context Compaction | Nén cả MODEL_TURN cũ và TOOL_RESULT cũ thành Conversation Summary có cấu trúc       | P0      |
| Prompt Caching     | Sắp xếp lại prompt theo stable prefix, hỗ trợ cache theo khả năng của từng provider | P0      |
| Context Budget     | Quản lý ngân sách token trên toàn request, không chỉ lịch sử                        | P0      |
| Evidence Retrieval | Dùng Evidence Store để truy xuất lại dữ liệu khi cần, không đưa toàn bộ vào context | P1      |
| Cost Management    | Thống kê chi phí theo request, session, model và provider                           | P1      |

### **4.1. Conversation Summary**

Khi context vượt ngưỡng, Agent cần tạo bản tóm tắt chứa:

- Failure và phạm vi ảnh hưởng.
- Những giả thuyết đã kiểm tra và kết luận.
- Findings và Evidence References.
- Các Tool đã gọi và kết quả quan trọng.
- Các Action đã thực hiện và kết quả.
- Plan hiện tại và trạng thái từng bước.
- Trạng thái chờ Human hoặc Approval.
- Những vấn đề chưa giải quyết.

Sau đó:

- Thay thế lịch sử cũ trong context bằng Summary.
- Giữ một số lượt gần nhất nguyên vẹn.
- Không xóa lịch sử gốc trong Database để phục vụ Audit và truy vết.
- Cho phép Agent gọi `read_evidence` khi cần thông tin chi tiết.

### **4.2. Prompt Caching**

Cố định thứ tự prompt:

1. System Prompt.
2. Tool Specifications ổn định.
3. Các hướng dẫn cố định của Agent.
4. Failure Briefing.
5. Conversation Summary.
6. Recent Conversation và trạng thái hiện tại.

Không thay đổi nội dung prefix không cần thiết giữa các vòng gọi. Với từng provider, adapter phải hỗ trợ cơ chế cache phù hợp; không giả định tất cả provider có cùng cách hoạt động.

### **4.3. Context Budget**

Thiết lập ngân sách riêng cho:

- System Prompt và Tool Specifications.
- Failure Briefing và Summary.
- Recent Conversation.
- Tool Results.
- Phần dự phòng cho request và output.

Khi gần vượt ngân sách, Agent phải compaction hoặc loại bỏ dữ liệu không còn cần thiết trước khi gọi LLM.

### **4.4. Cost Management**

Theo dõi riêng:

- Uncached Input Tokens.
- Cached Input Tokens.
- Cache Creation / Write Tokens nếu provider cung cấp.
- Output Tokens.
- Chi phí thực tế theo bảng giá và model tại thời điểm gọi.

Không sử dụng tổng `tokensPrompt` làm chi phí trực tiếp vì token cache có thể có đơn giá khác.

## **5. Phạm vi file và thành phần cần tác động**

Đây là phạm vi dự kiến, chưa phải danh sách file thay đổi cuối cùng.

| Thành phần                                       | Vai trò cải tiến                                            |
| ------------------------------------------------ | ----------------------------------------------------------- |
| `agents/incident/prompt/AgentPromptBuilder.java` | Context assembly, compaction và summary                     |
| `agents/incident/runner/AgentRunner.java`        | Kiểm soát ngân sách, kích hoạt compaction và ghi nhận usage |
| `core/llm/AgentModelPort.java`                   | Chuẩn hóa thông tin usage và khả năng provider              |
| `core/llm/SpringAiModelAdapter.java`             | Prompt caching và lấy usage chi tiết                        |
| `core/agentruntime/AgentSessionManager.java`     | Quản lý token budget và trạng thái compaction               |
| `domain/agent/entity/AgentSessionEntity.java`    | Lưu trạng thái context và usage nếu cần mở rộng             |
| `domain/platform/entity/LlmCallLogEntity.java`   | Lưu usage và chi phí theo từng request                      |
| `core/config/SelfHealingProperties.java`         | Cấu hình context budget, compaction và cost limit           |

Không cần cải cách lại các Read Tools, Write Tools, PolicyGate hay RemediationOrchestrator trong đợt này. Chúng không phải trọng tâm của bài toán.

## **6. Tiêu chí nghiệm thu**

Sau cải tiến, cần kiểm chứng được:

1. Lịch sử dài không làm context tăng vô hạn.
2. MODEL_TURN cũ được nén, không chỉ TOOL_RESULT.
3. Agent vẫn tiếp tục điều tra chính xác sau compaction.
4. Stable prefix được giữ nhất quán để tối ưu Prompt Cache.
5. Có thể xác định chính xác chi phí của từng request và toàn bộ Incident Session.
6. Có giới hạn chi phí để tránh Agent gọi LLM không kiểm soát.
7. Database vẫn lưu đầy đủ lịch sử phục vụ Audit.

## **7. Kết luận và định hướng triển khai**

Đề xuất thực hiện

- **Giai đoạn 1 – Context & Cost Core:** Conversation Summary, compaction toàn diện, stable prefix, context budget và thống kê usage.
- **Giai đoạn 2 – Optimization:** Evidence Retrieval nâng cao, model routing và tối ưu chi phí theo độ phức tạp của Incident.

**Nguyên tắc quan trọng:** Không đánh đổi khả năng điều tra của Agent để tiết kiệm token. Mục tiêu là giảm lượng context dư thừa, giữ lại thông tin có giá trị và tận dụng cache đúng cách.

Đây nên được xem là một cải tiến kiến trúc cấp production cho Incident Agent, thay vì chỉ điều chỉnh một vài tham số compaction.

**Tài liệu tham khảo**

1. [Anthropic – Lessons from Building Claude Code: Prompt Caching Is Everything](https://claude.com/blog/lessons-from-building-claude-code-prompt-caching-is-everything?mibextid=uythkb\&utm_source=chatgpt.com).
2. [OpenAI – Unrolling the Codex Agent Loop](https://openai.com/index/unrolling-the-codex-agent-loop/?trk=public_post_comment-text\&utm_source=chatgpt.com).
3. [OpenAI – Prompt Caching Documentation](https://developers.openai.com/api/docs/guides/prompt-caching?utm_source=chatgpt.com).
4. [Anthropic – Compaction Overview](https://platform.claude.com/docs/en/build-with-claude/compaction?selectaccount=true\&utm_source=chatgpt.com).

**Căn cứ code hiện tại:** `AgentPromptBuilder` đang giữ 3 Tool Results gần nhất, dùng `historyBudgetTokens` mặc định 6.000 và compaction dựa trên ước lượng MODEL_TURN cùng TOOL_RESULT; `AgentRunner` dựng lại messages từ lịch sử và gửi cùng tool specifications ở từng lượt gọi.&#x20;
