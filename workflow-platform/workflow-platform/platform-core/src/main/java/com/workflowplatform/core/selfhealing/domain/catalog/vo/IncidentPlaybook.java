package com.workflowplatform.core.selfhealing.domain.catalog.vo;

import com.workflowplatform.core.selfhealing.domain.agent.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.agent.entity.AgentStepEntity;
import com.workflowplatform.core.selfhealing.domain.agent.enums.AgentOutcome;
import com.workflowplatform.core.selfhealing.domain.agent.enums.StepType;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureFindingEntity;
import com.workflowplatform.core.selfhealing.domain.incident.entity.RemediationRunEntity;
import com.workflowplatform.core.selfhealing.domain.incident.enums.RemediationStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Structured runbook sinh deterministic từ một sự cố đã RESOLVED_VERIFIED.
 *
 * <p>Nguyên tắc: mọi bước (steps) và tiêu chí (verification) được rút từ dữ liệu thực đã ghi trong
 * {@code agent_steps} và {@code remediation_runs}. Narrative (businessMeaning, rootCause.summary)
 * có thể lấy từ reportJson của LLM nhưng chỉ là enrichment — không dùng để quyết định steps. Nhờ
 * vậy playbook có thể tái thực thi mà không cần LLM.
 *
 * <p>Confidence là điểm deterministic, không do LLM bịa. Caller dùng {@link #confidence()} để quyết
 * định có đáng lưu thành catalog suggestion hay không.
 */
public record IncidentPlaybook(
    String version,
    String generatedBy,
    Instant generatedAt,
    SourceFailure sourceFailure,
    SourceSession sourceSession,
    Map<String, Object> matchConditions,
    RootCause rootCause,
    List<Step> steps,
    List<Verification> verification,
    double confidence,
    List<String> confidenceReasons,
    String code,
    String businessMeaning,
    String severity,
    String handlingPlan) {

  public static final String CURRENT_VERSION = "1.0";
  public static final String GENERATOR_ID = "INCIDENT_PLAYBOOK_GENERATOR";

  public IncidentPlaybook {
    version = version == null ? CURRENT_VERSION : version;
    generatedBy = generatedBy == null ? GENERATOR_ID : generatedBy;
    matchConditions = matchConditions == null ? Map.of() : Map.copyOf(matchConditions);
    steps = steps == null ? List.of() : List.copyOf(steps);
    verification = verification == null ? List.of() : List.copyOf(verification);
    confidenceReasons = confidenceReasons == null ? List.of() : List.copyOf(confidenceReasons);
  }

  public record SourceFailure(
      UUID failureId,
      String fingerprint,
      String errorCode,
      String normalizedMessage,
      UUID processDefinitionId,
      Integer processDefinitionVersion,
      String elementId,
      String jobType,
      Instant resolvedAt) {}

  public record SourceSession(
      UUID sessionId,
      String outcome,
      Instant startedAt,
      Instant endedAt,
      long mttrSeconds,
      int stepCount,
      int writeCount) {}

  public record RootCause(String summary, List<String> evidenceRefs, int evidenceCount) {
    public RootCause {
      evidenceRefs = evidenceRefs == null ? List.of() : List.copyOf(evidenceRefs);
    }
  }

  public record Step(
      int order,
      String tool,
      String actionType,
      Map<String, Object> params,
      String policyDecision,
      String approvalOutcome,
      String result,
      String evidenceRef) {
    public Step {
      params = params == null ? Map.of() : Map.copyOf(params);
    }
  }

  public record Verification(String type, Map<String, Object> args, String outcome) {
    public Verification {
      args = args == null ? Map.of() : Map.copyOf(args);
    }
  }

  /**
   * Build playbook từ dữ liệu gốc. Gọi {@link #steps()} để kiểm tra — nếu rỗng thì caller không nên
   * persist (không có hành động thực thi được).
   *
   * @param runsById map runId → run để tra cứu outcome thật của {@code execute_action}. Caller chịu
   *     trách nhiệm load — tránh VO phụ thuộc repository.
   */
  public static IncidentPlaybook from(
      FailureEntity failure,
      AgentSessionEntity session,
      List<AgentStepEntity> sessionSteps,
      List<FailureFindingEntity> findings,
      Map<String, RemediationRunEntity> runsById,
      Instant now) {

    Map<String, Object> report =
        session.getReportJson() == null ? Map.of() : session.getReportJson();

    String code = deriveCode(failure, report);
    String businessMeaning = deriveBusinessMeaning(failure, report);
    String severity = deriveSeverity(failure, report);

    List<Step> steps = extractSteps(sessionSteps, runsById);
    List<Verification> verification = extractVerification(sessionSteps);
    RootCause rootCause = extractRootCause(report, findings);
    String handlingPlan = deriveHandlingPlan(report, steps);

    SourceFailure sourceFailure =
        new SourceFailure(
            failure.getId(),
            failure.getFingerprint(),
            failure.getErrorCode(),
            failure.getNormalizedMessage(),
            failure.getProcessDefinitionId(),
            failure.getProcessDefinitionVersion(),
            failure.getElementId(),
            failure.getJobType(),
            failure.getResolvedAt());

    SourceSession sourceSession =
        new SourceSession(
            session.getId(),
            session.getOutcome() == null ? "UNKNOWN" : session.getOutcome().name(),
            session.getStartedAt(),
            session.getEndedAt(),
            computeMttrSeconds(session),
            session.getStepCount(),
            session.getWriteCount());

    Map<String, Object> matchConditions = buildMatchConditions(failure, code);
    Confidence conf = computeConfidence(session, rootCause, steps, verification);

    return new IncidentPlaybook(
        CURRENT_VERSION,
        GENERATOR_ID,
        now,
        sourceFailure,
        sourceSession,
        matchConditions,
        rootCause,
        steps,
        verification,
        conf.value(),
        conf.reasons(),
        code,
        businessMeaning,
        severity,
        handlingPlan);
  }

  /** Serialize thành JSONB-friendly map — shape phẳng, không null value. */
  public Map<String, Object> toMap() {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("version", version);
    m.put("generatedBy", generatedBy);
    m.put("generatedAt", String.valueOf(generatedAt));
    m.put("code", code);
    m.put("severity", severity);
    m.put("businessMeaning", businessMeaning);
    m.put("handlingPlan", handlingPlan);
    m.put("matchConditions", matchConditions);

    m.put(
        "sourceFailure",
        Map.of(
            "failureId", String.valueOf(sourceFailure.failureId()),
            "fingerprint", safe(sourceFailure.fingerprint()),
            "errorCode", safe(sourceFailure.errorCode()),
            "normalizedMessage", safe(sourceFailure.normalizedMessage()),
            "processDefinitionId", safe(sourceFailure.processDefinitionId()),
            "processDefinitionVersion",
                sourceFailure.processDefinitionVersion() == null
                    ? 0
                    : sourceFailure.processDefinitionVersion(),
            "elementId", safe(sourceFailure.elementId()),
            "jobType", safe(sourceFailure.jobType()),
            "resolvedAt", safe(sourceFailure.resolvedAt())));

    m.put(
        "sourceSession",
        Map.of(
            "sessionId", String.valueOf(sourceSession.sessionId()),
            "outcome", safe(sourceSession.outcome()),
            "startedAt", safe(sourceSession.startedAt()),
            "endedAt", safe(sourceSession.endedAt()),
            "mttrSeconds", sourceSession.mttrSeconds(),
            "stepCount", sourceSession.stepCount(),
            "writeCount", sourceSession.writeCount()));

    m.put(
        "rootCause",
        Map.of(
            "summary", safe(rootCause.summary()),
            "evidenceRefs", rootCause.evidenceRefs(),
            "evidenceCount", rootCause.evidenceCount()));

    m.put(
        "steps",
        steps.stream()
            .map(s ->
                Map.of(
                    "order", s.order(),
                    "tool", safe(s.tool()),
                    "actionType", safe(s.actionType()),
                    "params", s.params(),
                    "policyDecision", safe(s.policyDecision()),
                    "approvalOutcome", safe(s.approvalOutcome()),
                    "result", safe(s.result()),
                    "evidenceRef", safe(s.evidenceRef())))
            .toList());

    m.put(
        "verification",
        verification.stream()
            .map(v ->
                Map.of(
                    "type", safe(v.type()),
                    "args", v.args(),
                    "outcome", safe(v.outcome())))
            .toList());

    m.put("confidence", confidence);
    m.put("confidenceReasons", confidenceReasons);
    return m;
  }

  // ── extraction ──

  /**
   * Rút các bước hành động thực thi được từ session.
   *
   * <p>Chỉ include {@code execute_action} có run outcome là SUCCEEDED hoặc VERIFIED — loại bỏ các
   * action thất bại giữa chừng. Approval outcome phân loại qua {@code run.policyDecision} (AUTO vs
   * NEED_APPROVAL).
   */
  private static List<Step> extractSteps(
      List<AgentStepEntity> steps, Map<String, RemediationRunEntity> runsById) {

    List<Step> out = new ArrayList<>();
    int order = 0;

    for (AgentStepEntity s : steps) {
      if (s.getType() != StepType.TOOL_RESULT
          || !"execute_action".equals(s.getToolName())
          || s.getToolResultJson() == null) {
        continue;
      }

      Map<String, Object> result = s.getToolResultJson();
      Object rawRunId = result.get("runId");
      if (rawRunId == null) continue;

      RemediationRunEntity run = runsById.get(String.valueOf(rawRunId));
      if (run == null) continue;
      if (run.getStatus() != RemediationStatus.SUCCEEDED
          && run.getStatus() != RemediationStatus.VERIFIED) {
        continue;
      }

      String actionType =
          result.get("actionType") != null
              ? String.valueOf(result.get("actionType"))
              : (s.getToolArgsJson() == null
                  ? "unknown"
                  : strOf(s.getToolArgsJson(), "actionType", "unknown"));

      Map<String, Object> params =
          s.getToolArgsJson() != null && s.getToolArgsJson().get("params") instanceof Map<?, ?> p
              ? castMap(p)
              : Map.of();

      String approvalOutcome =
          switch (String.valueOf(run.getPolicyDecision())) {
            case "AUTO" -> "AUTO";
            case "NEED_APPROVAL" -> "APPROVED";
            default -> "UNKNOWN";
          };

      out.add(
          new Step(
              ++order,
              "execute_action",
              actionType,
              params,
              s.getPolicyDecision(),
              approvalOutcome,
              "success",
              s.getEvidenceRef()));
    }

    return out;
  }

  private static List<Verification> extractVerification(List<AgentStepEntity> steps) {
    AgentStepEntity lastCheck = null;
    for (AgentStepEntity s : steps) {
      if (s.getType() == StepType.TOOL_RESULT && "check_success_criteria".equals(s.getToolName())) {
        lastCheck = s;
      }
    }
    if (lastCheck == null || lastCheck.getToolResultJson() == null) return List.of();

    Object rawResults = lastCheck.getToolResultJson().get("results");
    if (!(rawResults instanceof List<?> list)) return List.of();

    List<Verification> out = new ArrayList<>();
    for (Object item : list) {
      if (!(item instanceof Map<?, ?> m)) continue;
      String type = strOf(m, "type", "");
      Map<String, Object> args = m.get("args") instanceof Map<?, ?> a ? castMap(a) : Map.of();
      String outcome = strOf(m, "outcome", "UNKNOWN");
      out.add(new Verification(type, args, outcome));
    }
    return out;
  }

  private static RootCause extractRootCause(
      Map<String, Object> report, List<FailureFindingEntity> findings) {

    String summary = "";
    List<String> refs = new ArrayList<>();

    if (report.get("rootCause") instanceof Map<?, ?> rc) {
      summary = strOf(rc, "summary", "");
      Object evidenceRaw = rc.get("evidenceRefs");
      if (evidenceRaw instanceof List<?> l) {
        l.forEach(x -> refs.add(String.valueOf(x)));
      }
    }

    for (FailureFindingEntity f : findings) {
      if (f.getEvidenceId() != null && !refs.contains(f.getEvidenceId())) {
        refs.add(f.getEvidenceId());
      }
    }

    if (summary.isBlank() && !findings.isEmpty()) {
      StringBuilder sb = new StringBuilder();
      for (int i = 0; i < Math.min(3, findings.size()); i++) {
        if (i > 0) sb.append("; ");
        sb.append(findings.get(i).getContent());
      }
      summary = sb.toString();
    }

    return new RootCause(summary, refs, refs.size());
  }

  // ── derivation ──

  private static String deriveCode(FailureEntity failure, Map<String, Object> report) {
    if (report.get("catalogSuggestion") instanceof Map<?, ?> cs) {
      String code = strOf(cs, "code", "").trim();
      if (!code.isEmpty()) return code;
    }
    if (failure.getErrorCode() != null && !failure.getErrorCode().isBlank()) {
      return failure.getErrorCode();
    }
    String type = failure.getType() == null ? "FAILURE" : failure.getType().name();
    String elem = failure.getElementId() == null ? "" : "_" + failure.getElementId();
    String fp = "";
    if (failure.getFingerprint() != null) {
      fp =
          "_"
              + failure
                  .getFingerprint()
                  .substring(0, Math.min(8, failure.getFingerprint().length()));
    }
    return type + elem + fp;
  }

  private static String deriveBusinessMeaning(FailureEntity failure, Map<String, Object> report) {
    if (report.get("catalogSuggestion") instanceof Map<?, ?> cs) {
      String bm = strOf(cs, "businessMeaning", "").trim();
      if (!bm.isEmpty()) return bm;
    }
    if (report.get("summary") != null) {
      String s = String.valueOf(report.get("summary")).trim();
      if (!s.isEmpty()) return s;
    }
    return failure.getNormalizedMessage() == null ? "" : failure.getNormalizedMessage();
  }

  private static String deriveSeverity(FailureEntity failure, Map<String, Object> report) {
    if (report.get("catalogSuggestion") instanceof Map<?, ?> cs) {
      String s = strOf(cs, "severity", "").trim();
      if (!s.isEmpty()) return s.toUpperCase(Locale.ROOT);
    }
    return failure.getSeverity() == null ? "MEDIUM" : failure.getSeverity().name();
  }

  private static String deriveHandlingPlan(Map<String, Object> report, List<Step> steps) {
    if (report.get("catalogSuggestion") instanceof Map<?, ?> cs) {
      String hp = strOf(cs, "handlingPlan", "").trim();
      if (!hp.isEmpty()) return hp;
    }
    if (steps.isEmpty()) return "";
    StringBuilder sb = new StringBuilder();
    for (Step s : steps) {
      if (sb.length() > 0) sb.append("; ");
      sb.append(s.order()).append(". ").append(s.actionType());
      if (!s.params().isEmpty()) {
        sb.append("(").append(String.join(",", s.params().keySet())).append(")");
      }
    }
    return sb.toString();
  }

  private static Map<String, Object> buildMatchConditions(FailureEntity failure, String code) {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put(
        "errorCodeEquals",
        failure.getErrorCode() != null && !failure.getErrorCode().isBlank()
            ? failure.getErrorCode()
            : code);
    if (failure.getJobType() != null && !failure.getJobType().isBlank()) {
      m.put("jobTypeEquals", failure.getJobType());
    }
    return Map.copyOf(m);
  }

  // ── scoring ──

  private record Confidence(double value, List<String> reasons) {}

  /**
   * Confidence deterministic — không phụ thuộc LLM. Kết quả chỉ dùng để quyết định có đáng lưu
   * suggestion hay không (dưới ngưỡng = skip). Floor 0.3 để tránh giá trị âm vô lý.
   */
  private static Confidence computeConfidence(
      AgentSessionEntity session,
      RootCause rootCause,
      List<Step> steps,
      List<Verification> verification) {

    double c = 1.0;
    List<String> reasons = new ArrayList<>();

    if (session.getOutcome() != AgentOutcome.RESOLVED_VERIFIED) {
      c -= 0.3;
      reasons.add("outcome=" + session.getOutcome());
    }
    if (steps.isEmpty()) {
      c -= 0.4;
      reasons.add("no_action_steps");
    }
    if (rootCause.evidenceCount() < 2) {
      c -= 0.1;
      reasons.add("low_evidence=" + rootCause.evidenceCount());
    }
    if (session.getTransientFailures() > 0) {
      c -= 0.1;
      reasons.add("transient_failures=" + session.getTransientFailures());
    }

    String summary = rootCause.summary();
    String lower = summary == null ? "" : summary.toLowerCase(Locale.ROOT);
    if (lower.isBlank() || lower.contains("chưa xác định") || lower.contains("unknown")) {
      c -= 0.1;
      reasons.add("weak_narrative");
    }

    if (verification.isEmpty()) {
      c -= 0.2;
      reasons.add("no_verification");
    } else if (!verification.stream().allMatch(v -> "PASS".equals(v.outcome()))) {
      c -= 0.15;
      reasons.add("verification_partial");
    } else {
      reasons.add("verification_all_pass");
    }

    return new Confidence(Math.max(0.3, Math.min(1.0, c)), reasons);
  }

  private static long computeMttrSeconds(AgentSessionEntity session) {
    if (session.getStartedAt() == null || session.getEndedAt() == null) return 0L;
    return Math.max(
        0L, Duration.between(session.getStartedAt(), session.getEndedAt()).getSeconds());
  }

  // ── util ──

  private static String safe(Object v) {
    return v == null ? "" : String.valueOf(v);
  }

  /**
   * Đọc String từ map wildcard — Java không cho {@code getOrDefault(String, String)} trên {@code
   * Map<?, ?>} vì capture conversion. Helper này giải quyết mà không cần cast mất an toàn.
   */
  private static String strOf(Map<?, ?> m, String key, String def) {
    if (m == null) return def;
    Object v = m.get(key);
    return v == null ? def : String.valueOf(v);
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> castMap(Map<?, ?> m) {
    return (Map<String, Object>) m;
  }
}
