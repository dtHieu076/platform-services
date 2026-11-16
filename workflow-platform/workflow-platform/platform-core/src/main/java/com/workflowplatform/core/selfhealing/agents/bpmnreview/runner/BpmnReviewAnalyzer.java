package com.workflowplatform.core.selfhealing.agents.bpmnreview.runner;

import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher.OutboundWebhookMessage;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionVersionEntity;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionVersionRepository;
import com.workflowplatform.core.selfhealing.agents.bpmnreview.context.HistoricalFailureHintResolver;
import com.workflowplatform.core.selfhealing.agents.bpmnreview.prompt.BpmnReviewPromptBuilder;
import com.workflowplatform.core.selfhealing.agents.bpmnreview.rules.BpmnAntiPatternRuleRegistry;
import com.workflowplatform.core.selfhealing.core.llm.AgentModelPort;
import com.workflowplatform.core.selfhealing.core.llm.LlmProviderResolver;
import com.workflowplatform.core.selfhealing.core.tool.AgentTool;
import com.workflowplatform.core.selfhealing.domain.bpmn.entity.BpmnFindingEntity;
import com.workflowplatform.core.selfhealing.domain.bpmn.entity.BpmnReviewEntity;
import com.workflowplatform.core.selfhealing.domain.bpmn.enums.AntiPatternSeverity;
import com.workflowplatform.core.selfhealing.domain.bpmn.enums.BpmnReviewStatus;
import com.workflowplatform.core.selfhealing.domain.bpmn.enums.BpmnReviewTrigger;
import com.workflowplatform.core.selfhealing.domain.bpmn.vo.AntiPatternDetection;
import com.workflowplatform.core.selfhealing.domain.bpmn.vo.BpmnSnapshot;
import com.workflowplatform.core.selfhealing.domain.platform.entity.LlmProviderConfigEntity;
import com.workflowplatform.core.selfhealing.integration.bpmn.BpmnSnapshotParserPort;
import com.workflowplatform.core.selfhealing.repository.BpmnFindingRepository;
import com.workflowplatform.core.selfhealing.repository.BpmnReviewRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class BpmnReviewAnalyzer {
  private final BpmnReviewRepository reviews;
  private final BpmnFindingRepository findings;
  private final ProcessDefinitionVersionRepository versions;
  private final BpmnSnapshotParserPort parser;
  private final BpmnAntiPatternRuleRegistry rules;
  private final BpmnReviewPromptBuilder prompts;
  private final HistoricalFailureHintResolver historyResolver;
  private final AgentModelPort model;
  private final LlmProviderResolver providerResolver;
  private final ClockPort clock;
  private final TransactionTemplate tx;
  private final OutboundWebhookPublisher outboundWebhookPublisher;

  public void analyze(UUID reviewId) {
    if (!claim(reviewId)) return;
    try {
      doAnalyze(reviewId);
    } catch (Exception ex) {
      log.warn("bpmn_review_analyze_failed reviewId={} error={}", reviewId, ex.getMessage(), ex);
      markFailed(reviewId, shortMessage(ex));
    }
  }

  private boolean claim(UUID reviewId) {
    try {
      Boolean ok =
          tx.execute(status -> {
            BpmnReviewEntity r = reviews.findById(reviewId).orElse(null);
            if (r == null || r.getStatus() != BpmnReviewStatus.PENDING) return false;
            r.start(clock.now());
            reviews.saveAndFlush(r);
            return true;
          });
      return Boolean.TRUE.equals(ok);
    } catch (OptimisticLockingFailureException ex) {
      return false;
    }
  }

  private void doAnalyze(UUID reviewId) {
    BpmnReviewEntity review = reviews.findById(reviewId).orElseThrow();
    String bpmnXml = resolveBpmnXml(review);
    if (bpmnXml == null || bpmnXml.isBlank()) {
      throw new IllegalStateException("BPMN_CONTENT_MISSING_FOR_REVIEW:" + reviewId);
    }
    BpmnSnapshot snapshot = null;
    List<AntiPatternDetection> detections = List.of();
    try {
      snapshot = parser.parse(bpmnXml);
      detections = rules.detectAll(snapshot);
    } catch (RuntimeException parseFail) {
      log.info(
          "bpmn_review_parse_failed reviewId={} trigger={} error={}",
          reviewId,
          review.getTrigger(),
          parseFail.getMessage());
    }
    if (snapshot != null && detections.isEmpty() && !review.getTrigger().hasLlmContext()) {
      completeEmpty(reviewId);
      return;
    }
    List<String> elementIds =
        detections.stream().map(AntiPatternDetection::elementId).distinct().toList();
    var history =
        historyResolver.resolve(
            review.getEnvironmentId(), review.getProcessDefinitionId(), elementIds);
    LlmProviderConfigEntity provider =
        providerResolver
            .findActive(review.getEnvironmentId())
            .orElseThrow(() ->
                new IllegalStateException(
                    "Chưa cấu hình LLM provider cho environment này. "
                        + "Vào Config → LLM Providers để bật agent. "
                        + "(env="
                        + review.getEnvironmentId()
                        + ")"));
    var messages =
        List.of(
            new AgentModelPort.Message(
                "system", prompts.systemPromptForTrigger(review.getTrigger())),
            new AgentModelPort.Message(
                "user",
                prompts.userMessageWithContext(
                    snapshot,
                    detections,
                    history,
                    review.getRawBpmnXml(),
                    review.getErrorContextJson())));
    AgentModelPort.ModelTurn turn =
        model.chat(
            new AgentModelPort.ModelRequest(
                review.getEnvironmentId(),
                provider.getId(),
                messages,
                List.of(prompts.submitAnalysisToolSpecForTrigger(review.getTrigger()))));
    if (turn.toolCalls().isEmpty()) {
      throw new IllegalStateException("LLM_DID_NOT_CALL_SUBMIT_REVIEW_ANALYSIS");
    }
    Map<String, Object> args = turn.toolCalls().get(0).args();
    persistAndComplete(
        reviewId,
        review.getTrigger(),
        detections,
        AgentTool.listMapArg(args, "findings"),
        AgentTool.strArg(args, "summary", ""),
        provider,
        turn);
  }

  private String resolveBpmnXml(BpmnReviewEntity review) {
    if (review.getProcessDefinitionVersionId() != null) {
      return versions
          .findById(review.getProcessDefinitionVersionId())
          .map(ProcessDefinitionVersionEntity::getBpmnContent)
          .orElse(null);
    }
    return review.getRawBpmnXml();
  }

  private void persistAndComplete(
      UUID reviewId,
      BpmnReviewTrigger trigger,
      List<AntiPatternDetection> detections,
      List<Map<String, Object>> rawFindings,
      String summary,
      LlmProviderConfigEntity provider,
      AgentModelPort.ModelTurn turn) {
    Map<String, AntiPatternDetection> byKey =
        detections.stream()
            .collect(
                Collectors.toMap(
                    d -> key(d.spec().ruleId(), d.elementId()), Function.identity(), (a, b) -> a));
    boolean errorFix = trigger.isErrorFix();
    tx.executeWithoutResult(status -> {
      BpmnReviewEntity review = reviews.findById(reviewId).orElseThrow();
      Instant now = clock.now();
      int saved = 0;
      for (Map<String, Object> raw : rawFindings) {
        // Đọc raw một lần — các nhánh dùng chung, tránh lặp strArg nhiều lần.
        String ruleId = AgentTool.strArg(raw, "ruleId", null);
        String elementId = AgentTool.strArg(raw, "elementId", null);
        String title = AgentTool.strArg(raw, "title", "");
        String impact = AgentTool.strArg(raw, "impact", "");
        String patch = AgentTool.strArg(raw, "suggestedPatch", "");
        Double confidence = raw.get("confidence") instanceof Number n ? n.doubleValue() : null;
        int priority = AgentTool.intArg(raw, "priority", 99);
        AntiPatternDetection detection =
            (ruleId == null || elementId == null) ? null : byKey.get(key(ruleId, elementId));
        if (errorFix) {
          // Nhánh 1: error-fix. Severity HIGH bất kể rule metadata. ruleId
          // fallback "ERROR_FIX" để FE phân biệt lỗi cụ thể vs anti-pattern.
          findings.save(
              BpmnFindingEntity.create(
                  reviewId,
                  (ruleId == null || ruleId.isBlank()) ? "ERROR_FIX" : ruleId,
                  AntiPatternSeverity.HIGH,
                  elementId,
                  null,
                  title.isEmpty() ? "Lỗi BPMN" : title,
                  impact,
                  patch,
                  confidence,
                  priority,
                  now));
          saved++;
        } else if (detection != null) {
          // Nhánh 2: khớp rule. Detection là nguồn sự thật về severity +
          // elementName + patch mặc định. LLM chỉ override title/patch khi có
          // nội dung cụ thể hơn (rỗng thì giữ default).
          findings.save(
              BpmnFindingEntity.create(
                  reviewId,
                  ruleId,
                  detection.spec().defaultSeverity(),
                  elementId,
                  detection.elementName(),
                  title.isEmpty() ? detection.spec().title() : title,
                  impact,
                  patch.isEmpty() ? detection.suggestedPatch() : patch,
                  confidence,
                  priority,
                  now));
          saved++;
        } else if (trigger == BpmnReviewTrigger.VALIDATE_WARNING) {
          // Nhánh 3: warning LLM không khớp rule. Vẫn nhận — warning có thể
          // phản ánh soft issue mà rule engine chưa cover. Severity MEDIUM.
          findings.save(
              BpmnFindingEntity.create(
                  reviewId,
                  (ruleId == null || ruleId.isBlank()) ? "VALIDATE_WARNING" : ruleId,
                  AntiPatternSeverity.MEDIUM,
                  elementId,
                  null,
                  title.isEmpty() ? "Cảnh báo BPMN" : title,
                  impact,
                  patch,
                  confidence,
                  priority,
                  now));
          saved++;
        } else {
          // Anti-pattern strict: drop unmatched. Chống LLM bịa ruleId/elementId
          // không có trong snapshot — giữ triết lý "rule engine là nguồn sự thật".
          log.debug("bpmn_review_finding_unmatched ruleId={} elementId={}", ruleId, elementId);
        }
      }
      // Fallback khi LLM không submit finding nào cho error/warning review.
      // Giữ dấu vết để admin biết review đã chạy nhưng không phân tích được.
      if (saved == 0 && trigger.hasLlmContext()) {
        boolean isError = trigger.isErrorFix();
        findings.save(
            BpmnFindingEntity.create(
                reviewId,
                isError ? "ERROR_UNANALYZED" : "WARNING_UNANALYZED",
                isError ? AntiPatternSeverity.HIGH : AntiPatternSeverity.MEDIUM,
                null,
                null,
                isError
                    ? "Agent chưa phân tích được lỗi này"
                    : "Agent chưa phân tích được cảnh báo này",
                extractErrorSummary(review.getErrorContextJson()),
                null,
                null,
                1,
                now));
      }
      review.complete(
          summary,
          provider.getId(),
          provider.getProvider(),
          provider.getModel(),
          turn.promptTokens(),
          turn.completionTokens(),
          now);
      reviews.save(review);
      publishReviewCompleted(review, saved, summary);
    });
  }

  private void publishReviewCompleted(BpmnReviewEntity review, int findingCount, String summary) {
    Instant occurredAt = clock.now();
    UUID sourceEventId = createReviewCompletedSourceEventId(review, occurredAt);
    OutboundWebhookMessage message =
        new OutboundWebhookMessage(
            sourceEventId,
            review.getEnvironmentId(),
            "selfhealing.bpmnreview.completed",
            "1.0",
            review.getId(),
            review.getProcessDefinitionId(),
            null,
            review.getId().toString(),
            buildReviewCompletedPayload(review, findingCount, summary),
            occurredAt);
    try {
      outboundWebhookPublisher.publish(message);
    } catch (RuntimeException exception) {
      log.warn(
          "bpmn_review_publish_failed reviewId={} sourceEventId={} error={}",
          review.getId(),
          sourceEventId,
          exception.getMessage());
    }
  }

  private UUID createReviewCompletedSourceEventId(BpmnReviewEntity review, Instant occurredAt) {
    String source =
        "bpmn-review"
            + "|"
            + review.getEnvironmentId()
            + "|"
            + review.getId()
            + "|"
            + "selfhealing.bpmnreview.completed"
            + "|"
            + occurredAt;
    return UUID.nameUUIDFromBytes(source.getBytes(StandardCharsets.UTF_8));
  }

  private Map<String, Object> buildReviewCompletedPayload(
      BpmnReviewEntity review, int findingCount, String summary) {
    Map<String, Object> payload = new LinkedHashMap<>();
    putIfNotNull(payload, "reviewId", review.getId());
    putIfNotNull(payload, "processDefinitionId", review.getProcessDefinitionId());
    putIfNotNull(payload, "processDefinitionVersionId", review.getProcessDefinitionVersionId());
    putIfNotNull(payload, "versionNumber", review.getVersionNumber());
    putIfNotNull(payload, "trigger", review.getTrigger());
    putIfNotNull(payload, "status", review.getStatus());
    putIfNotBlank(payload, "summary", summary);
    payload.put("findingCount", findingCount);
    return Map.copyOf(payload);
  }

  private void putIfNotNull(Map<String, Object> target, String key, Object value) {
    if (value == null) {
      return;
    }
    if (value instanceof UUID uuid) {
      target.put(key, uuid.toString());
      return;
    }
    if (value instanceof Enum<?> enumValue) {
      target.put(key, enumValue.name());
      return;
    }
    target.put(key, value);
  }

  private void putIfNotBlank(Map<String, Object> target, String key, String value) {
    if (value == null || value.isBlank()) {
      return;
    }
    target.put(key, value.trim());
  }

  private static String extractErrorSummary(Map<String, Object> errorCtx) {
    if (errorCtx == null || errorCtx.isEmpty()) return "Không có error context";
    Object errors = errorCtx.get("errors");
    if (errors instanceof List<?> l && !l.isEmpty()) {
      return String.join("; ", l.stream().map(String::valueOf).toList());
    }
    Object zeebe = errorCtx.get("zeebeError");
    if (zeebe != null) return String.valueOf(zeebe);
    Object parse = errorCtx.get("parseError");
    if (parse != null) return String.valueOf(parse);
    return "Không có chi tiết lỗi";
  }

  private void completeEmpty(UUID reviewId) {
    tx.executeWithoutResult(status -> {
      BpmnReviewEntity review = reviews.findById(reviewId).orElseThrow();
      review.complete("Không phát hiện anti-pattern nào.", null, null, null, 0, 0, clock.now());
      reviews.save(review);
    });
  }

  private void markFailed(UUID reviewId, String reason) {
    tx.executeWithoutResult(status ->
        reviews
            .findById(reviewId)
            .ifPresent(r -> {
              if (!r.getStatus().isTerminal()) {
                r.fail(reason, clock.now());
                reviews.save(r);
              }
            }));
  }

  private static String key(String ruleId, String elementId) {
    return ruleId + "|" + elementId;
  }

  private static String shortMessage(Exception ex) {
    String msg = Objects.toString(ex.getMessage(), ex.getClass().getSimpleName());
    return msg.length() > 500 ? msg.substring(0, 500) : msg;
  }
}
