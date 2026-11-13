# Đánh giá cấu trúc thư mục selfhealing & Đề xuất chuẩn hóa cho mở rộng

## 1. Đánh giá cấu trúc hiện tại

### 1.1. Nhận định tổng quan

Cấu trúc hiện tại **không sai** — nó phản ánh đúng một hệ thống **một agent duy nhất** (incident response). Với phạm vi hiện tại, cấu trúc này hoạt động tốt và dễ hiểu.

Vấn đề không phải là "cấu trúc sai" mà là **cấu trúc được thiết kế cho một agent, không phải cho nền tảng nhiều agent**. Khi mở rộng sang A1/A2/B1 như báo cáo đề xuất, cấu trúc này sẽ **vỡ ở 4 điểm cụ thể**.

### 1.2. Điểm mạnh cần giữ

- **Phân lớp rõ ràng:** controller → service → repository → entity, tuân thủ layered architecture chuẩn
- **`integration/` được nhóm theo external system** (joblifecycle, processinstance, statbucket, workersession, notification) — pattern tốt, giữ nguyên
- **`domain/` tách entity / enums / vo** — đúng hướng, chỉ cần chia nhỏ thêm
- **`pipeline/` gom business flow của agent** (agent, context, detection, recording, remediation, triage) — hợp lý cho một agent
- **`repository/specification/`** — pattern tốt cho query động

### 1.3. Bốn điểm sẽ vỡ khi mở rộng

#### Điểm vỡ 1 — `pipeline/` không mô tả được agent thứ hai

Hiện tại `pipeline/` = "pipeline của agent xử lý failure". Khi thêm BPMN Review Agent:

- `pipeline/detection/detector/` sẽ chứa cả `JobFailedDetector` (incident) lẫn `BpmnDeployDetector` (bpmn) — chung folder, khác mục đích
- `pipeline/agent/tool/` sẽ chứa cả `FailureReadTools` (incident) lẫn `BpmnTools` (bpmn) — chung folder, khác ngữ cảnh sử dụng
- `pipeline/remediation/` sẽ chứa cả `RemediationOrchestrator` (incident, có write) lẫn `BpmnSuggestionOrchestrator` (bpmn, chỉ read + suggest) — chung folder, khác risk profile

**Hệ quả:** thêm agent thứ 2 phải sửa code agent thứ 1 (vì dùng chung folder) → dễ gây regression, khó review diff, khó rollback.

#### Điểm vỡ 2 — `domain/entity/` phình to

Hiện tại 16 entity trong một folder. Sau khi thêm:

| Agent mới         | Entity mới                                            |
| ------------------ | ------------------------------------------------------ |
| BPMN Review        | `BpmnReviewFindingEntity`, `BpmnAntiPatternEntity` |
| Performance Watch  | `PerformanceInsightEntity`                           |
| Playbook Generator | `PlaybookDraftEntity`                                |
| Plan (đã thêm)  | `AgentPlanEntity`                                    |

→ 22 entity trong một folder. Không catastrophic nhưng khó scan, khó biết entity nào thuộc subdomain nào.

#### Điểm vỡ 3 — `service/impl/` và `service/` phình to

Hiện tại 9 service. Sau khi thêm 3 agent → 12+ service. Chưa catastrophic nhưng sẽ khó khi tìm "service nào thuộc agent BPMN".

#### Điểm vỡ 4 — `AgentRunner` gắn chặt với incident agent

`AgentRunner.java` hiện tại giả định:

- Có `FailureEntity` (BPMN Review không có failure, có deploy event)
- Có `writeCount`, `maxWrites`, `RemediationOrchestrator` (BPMN Review chỉ suggest, không write)
- Session-based lifecycle có lease (Performance Watch là scheduled, không có session)

**Hệ quả:** không thể tái sử dụng `AgentRunner` cho agent mới. Nếu nhồi agent mới vào → `AgentRunner` đầy `if (agentType == ...)` → nát.

### 1.4. Kết luận đánh giá

**Cần điều chỉnh** — nhưng chỉ cần điều chỉnh **2 chỗ cốt lõi**:

1. Tách `pipeline/` thành `core/` (hạ tầng dùng chung) + `agents/` (mỗi agent một folder)
2. Tách `domain/` theo subdomain (incident / bpmn / performance / catalog / agent / platform)

Các tầng khác (`service/`, `repository/`, `dto/`, `controller/`) **chưa cần tách ngay** — có thể để phẳng thêm 1-2 agent nữa, khi nào chạm ngưỡng 15+ file mới tách.

---

## 2. Đề xuất cấu trúc có quy tắc

### 2.1. Cấu trúc đích

```
selfhealing/
│
├── core/                              ← Hạ tầng dùng chung, KHÔNG có logic agent cụ thể
│   ├── config/                        (SelfHealingProperties, SelfHealingConfig)
│   ├── agent-runtime/                 (AgentSessionManager, AgentPromptBuilder, CaseMemory)
│   ├── llm/                           (LlmGateway, LlmProviderResolver, LlmProtocolResolver, SpringAiModelAdapter)
│   ├── tool/                          (AgentTool interface, ToolRegistry base, ToolOutputFilter)
│   ├── criteria/                      (CriteriaLibrary, FinishGate)
│   ├── policy/                        (PolicyGate — đa hình cho mọi agent)
│   ├── action/                        (ActionDefinition, ActionRegistry, ExecuteActionTool base)
│   └── runner/                        (AgentRunner core — chỉ phần lifecycle chung)
│
├── agents/                            ← Mỗi agent là 1 vertical slice độc lập
│   │
│   ├── incident/                      ← Incident Response Agent (hiện tại)
│   │   ├── detector/                  (JobFailedDetector, IncidentDetector, StuckDetector, WorkerSilentDetector)
│   │   ├── triage/                    (FailureTriageWorker, CatalogMatchService)
│   │   ├── context/                   (EvidenceExtractors: TypeDrift, ChangeCorrelation, ...)
│   │   ├── tool/                      (FailureReadTools, InstanceReadTools, JobWorkerReadTools, ControlTools)
│   │   ├── action/                    (ActionExecutors: retry, update_var, terminate, move_token, webhook)
│   │   ├── runner/                    (IncidentAgentRunner — wrap core runner với incident config)
│   │   └── recording/                 (CatalogSuggestionWorker, StatBucketRecorder, ChangeEventRecorder)
│   │
│   ├── bpmn-review/                   ← BPMN Design Review Agent (mới — A1)
│   │   ├── detector/                  (BpmnDeployDetector, BpmnDraftSaveDetector)
│   │   ├── rules/                     (Anti-pattern rules engine)
│   │   ├── tool/                      (ParseBpmnTool, ListAntiPatternsTool, SearchSimilarBpmnTool, DiffBpmnTool)
│   │   ├── action/                    (SuggestBpmnPatchAction)
│   │   └── runner/                    (BpmnReviewRunner — lifecycle riêng, không dùng core runner)
│   │
│   └── performance/                   ← Performance Anomaly Watch Agent (mới — A2)
│       ├── detector/                  (BaselineAnomalyDetector)
│       ├── analyzer/                  (ChangeCorrelationAnalyzer)
│       ├── tool/                      (ReadBaselineTool, CompareTrendTool, ListRecentChangesTool)
│       ├── action/                    (SuggestRollbackAction)
│       └── runner/                    (PerformanceRunner — scheduled, không session)
│
├── domain/                            ← Domain entity, chia theo bounded context
│   ├── incident/                      (FailureEntity, FindingEntity, RemediationRunEntity, ApprovalTokenEntity, FailureTransitionEntity, ...)
│   ├── bpmn/                          (BpmnReviewFindingEntity, BpmnAntiPatternEntity)
│   ├── performance/                   (PerformanceInsightEntity)
│   ├── catalog/                       (ErrorCatalogEntryEntity)
│   ├── agent/                         (AgentSessionEntity, AgentStepEntity, AgentPlanEntity — dùng chung mọi agent)
│   └── platform/                      (LlmProviderConfigEntity, ChangeEventEntity, StatBucketEntity, JobRecordEntity, WorkerLogBundleEntity)
│
├── integration/                       ← Giữ nguyên + thêm bpmn/
│   ├── joblifecycle/
│   ├── notification/
│   ├── processinstance/
│   ├── statbucket/
│   ├── workersession/
│   └── bpmn/                          (NEW — BPMN parser adapter)
│
├── api/                               ← HTTP layer (giữ phẳng, có thể tách sau)
│   ├── controller/
│   ├── dto/
│   │   └── request/, response/, mapper/
│   └── (specification nếu cần)
│
├── repository/                        ← Data access (giữ phẳng ban đầu)
│   ├── specification/
│   └── *Repository.java
│
└── service/                           ← Application service (giữ phẳng ban đầu)
    └── impl/
```

### 2.2. Tám quy tắc bắt buộc

Đây là phần quan trọng nhất — **quy tắc** để tương lai không rối.

#### Quy tắc 1 — Agent-first vertical slicing

Mỗi agent là một **vertical slice độc lập** dưới `agents/{agent-name}/`. Thêm agent mới = tạo folder mới, **không sửa code agent cũ**.

Nếu phải sửa agent cũ để thêm agent mới → đó là dấu hiệu thiết kế sai, cần đưa phần chung lên `core/`.

#### Quy tắc 2 — `core/` chỉ chứa hạ tầng dùng chung thực sự

Chỉ được đặt vào `core/` khi thỏa **cả hai** điều kiện:

- Được ≥ 2 agent sử dụng
- Không chứa business logic của agent nào (chỉ chứa cơ chế, không chứa policy)

Ví dụ:

- `PolicyGate` → `core/` (mọi agent đều cần evaluate risk)
- `BpmnAntiPatternRules` → **KHÔNG** vào `core/` (chỉ BPMN agent dùng)

#### Quy tắc 3 — Domain split theo bounded context

Mỗi subdomain lớn có folder riêng dưới `domain/`. Trong mỗi folder có `entity/`, `enums/`, `vo/` nếu cần.

Entity dùng chung nhiều agent (AgentSession, AgentStep, AgentPlan) → `domain/agent/`.

#### Quy tắc 4 — Trigger thuộc về agent

Detector/trigger của agent nào nằm trong `agents/{agent}/detector/` của agent đó. Không đặt trigger BPMN vào folder detector incident.

#### Quy tắc 5 — Tool và Action thuộc về agent

Tool read/write của agent nào nằm trong `agents/{agent}/tool/` và `agents/{agent}/action/`. Chỉ `AgentTool` interface, `ToolRegistry` base, `ToolOutputFilter` ở `core/tool/`.

#### Quy tắc 6 — Runner: dùng chung hoặc riêng

- Agent follow **incident lifecycle** (session-based, có lease, có write): wrap `core/runner/AgentRunnerCore`
- Agent có **lifecycle khác** (scheduled, stateless, pure analysis): viết runner riêng trong `agents/{agent}/runner/`

Ví dụ: BPMN Review Agent chạy một lần rồi xong → runner riêng, không dùng `core/runner/`.
Performance Watch Agent chạy theo cron → runner riêng.

#### Quy tắc 7 — Khi thêm agent mới, đánh giá lại `core/`

Sau khi thêm agent thứ 2, xem có pattern chung nào nên đưa lên `core/` không. Nhưng **không đưa lên trước** khi có agent thứ 2 — vì đưa sớm dễ trừu tượng hóa sai.

Nguyên tắc: **Rule of Three** — chỉ trừu tượng hóa khi có ≥ 3 chỗ dùng giống nhau. Với 2 agent, chấp nhận duplicate một ít còn hơn trừu tượng hóa sai.

#### Quy tắc 8 — Layering trong mỗi context

`api/controller/`, `service/`, `repository/`, `dto/` giữ phẳng ban đầu. Khi chạm ngưỡng **15+ file trong một folder**, mới tách theo subdomain (giống `domain/`).

Ngưỡng 15 không phải tuyệt đối — nhưng có ngưỡng rõ ràng tốt hơn "tách khi thấy cần".

### 2.3. Ví dụ áp dụng quy tắc khi thêm A1

Khi bắt đầu A1 (BPMN Design Review):

**Bước 1 — Tạo folder agent**

```
agents/bpmn-review/
  ├── detector/BpmnDeployDetector.java
  ├── rules/BpmnAntiPatternRule.java
  ├── rules/rules/MissingRetryConfigRule.java
  ├── rules/rules/UnboundMessageEventRule.java
  ├── tool/ParseBpmnTool.java
  ├── tool/ListAntiPatternsTool.java
  ├── action/SuggestBpmnPatchAction.java
  └── runner/BpmnReviewRunner.java
```

**Bước 2 — Tạo domain**

```
domain/bpmn/
  ├── entity/BpmnReviewFindingEntity.java
  └── enums/AntiPatternSeverity.java
```

**Bước 3 — Thêm integration adapter**

```
integration/bpmn/
  ├── BpmnParserPort.java
  └── CamundaBpmnParserAdapter.java
```

**Bước 4 — Thêm controller/dto/service/repository** (giữ phẳng)

```
api/controller/BpmnReviewController.java
api/dto/response/BpmnReviewFindingResponse.java
service/BpmnReviewService.java
service/impl/BpmnReviewServiceImpl.java
repository/BpmnReviewFindingRepository.java
```

**Bước 5 — Kiểm tra:** KHÔNG sửa file nào trong `agents/incident/`, `domain/incident/`, `domain/agent/`, hay `core/`. Nếu phải sửa → có vấn đề, đưa lên review.

## 4. Tóm lại

**Trả lời câu hỏi:** Có, cần điều chỉnh — nhưng **chỉ 2 chỗ cốt lõi** (`pipeline/` → `core/` + `agents/`, và `domain/` → subdomain). Các tầng khác chưa cần.

**Quy tắc cốt lõi:** 8 quy tắc ở mục 2.2. Quy tắc quan trọng nhất là **Quy tắc 1** — thêm agent mới không được sửa code agent cũ.

**Thời điểm làm:** Bước 1 (tách `pipeline/`) nên làm **ngay bây giờ**, trước khi bắt đầu A1. Đây là refactor cơ học, không đổi logic, chỉ move file. Nếu đợi đến lúc thêm A1 mới refactor → phải sửa code incident cùng lúc với thêm code bpmn → dễ vỡ, khó review.

**Rủi ro nếu không làm:** sau 3 agent, cấu trúc sẽ không còn khả năng mở rộng — đúng như bạn lo ngại.
