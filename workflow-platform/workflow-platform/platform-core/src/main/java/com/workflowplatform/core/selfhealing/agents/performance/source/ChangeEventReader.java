package com.workflowplatform.core.selfhealing.agents.performance.source;

import com.workflowplatform.core.selfhealing.domain.platform.entity.ChangeEventEntity;
import com.workflowplatform.core.selfhealing.repository.ChangeEventRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChangeEventReader {

  private final ChangeEventRepository changeEvents;

  public List<ChangeEventView> readForElement(
      UUID environmentId,
      String elementId,
      String processKey,
      Instant changePoint,
      Duration window) {
    Instant from = changePoint.minus(window);
    Instant to = changePoint.plus(window);
    return changeEvents
        .findByEnvironmentIdAndChangedAtBetweenOrderByChangedAtAsc(environmentId, from, to)
        .stream()
        .map(this::toView)
        .toList();
  }

  private ChangeEventView toView(ChangeEventEntity e) {
    Map<String, Object> diff = e.getDiffSummaryJson() == null ? Map.of() : e.getDiffSummaryJson();
    UUID processDefinitionId = parseUuid(diff.get("processDefinitionId"));
    String topicId = parseString(diff.get("topicId"));
    String workerId = parseString(diff.get("workerId"));
    if (workerId == null && "WORKER_VERSION_CHANGED".equals(e.getEventType().name())) {
      workerId = e.getTargetId();
    }
    String workerVersion = parseString(diff.get("newVersion"));
    return new ChangeEventView(
        e.getId(),
        e.getEventType().name(),
        e.getChangedAt(),
        processDefinitionId,
        parseString(diff.get("processKey")),
        topicId,
        workerId,
        workerVersion);
  }

  private static UUID parseUuid(Object o) {
    if (o == null) return null;
    try {
      return UUID.fromString(String.valueOf(o));
    } catch (Exception e) {
      return null;
    }
  }

  private static String parseString(Object o) {
    return o == null ? null : String.valueOf(o);
  }

  public record ChangeEventView(
      UUID id,
      String changeType,
      Instant occurredAt,
      UUID processDefinitionId,
      String processKey,
      String topicId,
      String workerId,
      String workerVersion) {}
}
