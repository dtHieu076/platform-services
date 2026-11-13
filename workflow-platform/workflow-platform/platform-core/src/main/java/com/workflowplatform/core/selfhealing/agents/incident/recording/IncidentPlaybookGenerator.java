package com.workflowplatform.core.selfhealing.agents.incident.recording;

import com.workflowplatform.core.selfhealing.domain.agent.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.agent.entity.AgentStepEntity;
import com.workflowplatform.core.selfhealing.domain.agent.enums.AgentOutcome;
import com.workflowplatform.core.selfhealing.domain.agent.enums.AgentSessionStatus;
import com.workflowplatform.core.selfhealing.domain.agent.enums.StepType;
import com.workflowplatform.core.selfhealing.domain.catalog.entity.ErrorCatalogEntryEntity;
import com.workflowplatform.core.selfhealing.domain.catalog.vo.IncidentPlaybook;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureFindingEntity;
import com.workflowplatform.core.selfhealing.domain.incident.entity.RemediationRunEntity;
import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureSeverity;
import com.workflowplatform.core.selfhealing.repository.AgentSessionRepository;
import com.workflowplatform.core.selfhealing.repository.AgentStepRepository;
import com.workflowplatform.core.selfhealing.repository.ErrorCatalogEntryRepository;
import com.workflowplatform.core.selfhealing.repository.FailureFindingRepository;
import com.workflowplatform.core.selfhealing.repository.RemediationRunRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Sinh một playbook có cấu trúc từ một sự cố đã RESOLVED_VERIFIED và ghi thành catalog suggestion
 * chờ duyệt.
 *
 * <p>Khác {@code CatalogSuggestionWorker} cũ (thụ động — chỉ đọc {@code
 * reportJson.catalogSuggestion} khi LLM tự nguyện khai báo), generator này <b>luôn</b> sinh từ dữ
 * liệu thực đã ghi ({@code agent_steps} + {@code remediation_runs}). Nhờ vậy mọi ca resolve thành
 * công đều có playbook, không phụ thuộc việc LLM có gọi {@code finish} với field suggestion hay
 * không.
 *
 * <p>Ba lớp điều kiện để một failure đáng sinh suggestion:
 *
 * <ol>
 *   <li>Có ít nhất 1 action step thực thi thành công (SUCCEEDED/VERIFIED).
 *   <li>Confidence ≥ ngưỡng cấu hình.
 *   <li>Chưa có suggestion PENDING/APPROVED cùng scope — tránh spam sau khi user đã duyệt.
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IncidentPlaybookGenerator {

  private final AgentSessionRepository sessions;
  private final AgentStepRepository steps;
  private final FailureFindingRepository findings;
  private final RemediationRunRepository runs;
  private final ErrorCatalogEntryRepository catalog;
  private final ClockPort clock;

  @Value("${platform.selfhealing.suggestion.min-confidence:0.5}")
  private double minConfidence;

  /**
   * Sinh suggestion nếu đủ điều kiện. Trả về UUID của catalog entry vừa tạo, hoặc empty nếu skip
   * (đã log lý do).
   */
  public Optional<UUID> generateFor(FailureEntity failure) {
    AgentSessionEntity session =
        sessions
            .findFirstByFailureIdAndStatusInOrderByCreatedAtDesc(
                failure.getId(), List.of(AgentSessionStatus.COMPLETED))
            .filter(s -> s.getOutcome() == AgentOutcome.RESOLVED_VERIFIED)
            .orElse(null);
    if (session == null) return Optional.empty();
    if (session.getReportJson() == null) return Optional.empty();

    List<AgentStepEntity> stepList = steps.findBySessionIdOrderBySeqAsc(session.getId());
    List<FailureFindingEntity> findingList =
        findings.findByFailureIdOrderByCreatedAtAsc(failure.getId());
    Map<String, RemediationRunEntity> runsById = loadRunsForSteps(stepList);

    IncidentPlaybook playbook =
        IncidentPlaybook.from(failure, session, stepList, findingList, runsById, clock.now());

    if (playbook.steps().isEmpty()) {
      log.debug("playbook_skip reason=NO_STEPS failureId={}", failure.getId());
      return Optional.empty();
    }
    if (playbook.confidence() < minConfidence) {
      log.debug(
          "playbook_skip reason=LOW_CONFIDENCE failureId={} conf={} threshold={}",
          failure.getId(),
          playbook.confidence(),
          minConfidence);
      return Optional.empty();
    }
    if (catalog.existsPendingOrApprovedForScope(
        failure.getEnvironmentId(),
        failure.getProcessDefinitionId(),
        failure.getJobType(),
        playbook.code())) {
      log.debug(
          "playbook_skip reason=DUPLICATE_SCOPE failureId={} code={}",
          failure.getId(),
          playbook.code());
      return Optional.empty();
    }

    ErrorCatalogEntryEntity entity =
        ErrorCatalogEntryEntity.createPlaybookSuggestion(
            failure.getEnvironmentId(),
            playbook.code(),
            failure.getProcessDefinitionId(),
            failure.getJobType(),
            playbook.matchConditions(),
            playbook.businessMeaning(),
            parseSeverity(playbook.severity()),
            playbook.handlingPlan(),
            playbook.toMap(),
            clock.now());

    UUID id = catalog.save(entity).getId();
    log.info(
        "playbook_generated failureId={} sessionId={} code={} confidence={} steps={}"
            + " verifications={}",
        failure.getId(),
        session.getId(),
        playbook.code(),
        playbook.confidence(),
        playbook.steps().size(),
        playbook.verification().size());
    return Optional.of(id);
  }

  /** Pre-load run entities để tra cứu outcome thật của từng {@code execute_action}. */
  private Map<String, RemediationRunEntity> loadRunsForSteps(List<AgentStepEntity> stepList) {
    Set<UUID> runIds = new HashSet<>();
    for (AgentStepEntity s : stepList) {
      if (s.getType() != StepType.TOOL_RESULT
          || !"execute_action".equals(s.getToolName())
          || s.getToolResultJson() == null) {
        continue;
      }
      Object raw = s.getToolResultJson().get("runId");
      if (raw == null) continue;
      try {
        runIds.add(UUID.fromString(String.valueOf(raw)));
      } catch (IllegalArgumentException ignored) {
      }
    }
    if (runIds.isEmpty()) return Map.of();
    return runs.findAllById(runIds).stream()
        .collect(Collectors.toMap(r -> r.getId().toString(), r -> r));
  }

  private static FailureSeverity parseSeverity(String raw) {
    if (raw == null || raw.isBlank()) return FailureSeverity.MEDIUM;
    try {
      return FailureSeverity.valueOf(raw.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException ex) {
      return FailureSeverity.MEDIUM;
    }
  }
}
