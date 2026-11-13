package com.workflowplatform.core.selfhealing.agents.bpmnreview.context;

import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.incident.enums.ClassificationSource;
import com.workflowplatform.core.selfhealing.repository.FailureRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Duration;
import java.time.Instant;
import java.util.AbstractMap;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

/*
Tìm các failure (JOB_FAILED/INCIDENT/STUCK) trong 30 ngày gần nhất
trên cùng (environmentId, processDefinitionId, elementIds)
*/

@Component
@RequiredArgsConstructor
public class HistoricalFailureHintResolver {

  private static final int LOOKBACK_DAYS = 30;
  private static final int MIN_HITS = 2;
  private static final int MAX_HINTS = 20;

  private final FailureRepository failures;
  private final ClockPort clock;

  public List<HistoricalFailureHint> resolve(
      UUID environmentId, UUID processDefinitionId, List<String> elementIds) {
    if (elementIds == null
        || elementIds.isEmpty()
        || environmentId == null
        || processDefinitionId == null) return List.of();
    Instant since = clock.now().minus(Duration.ofDays(LOOKBACK_DAYS));

    Specification<FailureEntity> spec =
        (root, cq, cb) ->
            cb.and(
                cb.equal(root.get("environmentId"), environmentId),
                cb.equal(root.get("processDefinitionId"), processDefinitionId),
                root.get("elementId").in(elementIds),
                cb.greaterThan(root.get("detectedAt"), since),
                cb.isNotNull(root.get("elementId")),
                cb.isNotNull(root.get("errorCode")),
                // chỉ đếm failure do hệ thống phát hiện. Bỏ MANUAL để
                // tránh nhiễu từ case operator đã điều chỉnh phân loại / đóng thủ công.
                cb.or(
                    cb.isNull(root.get("classificationSource")),
                    cb.notEqual(root.get("classificationSource"), ClassificationSource.MANUAL)));

    // Gộp một lần: count + lastSeen theo (elementId, errorCode).
    Map<Map.Entry<String, String>, GroupStats> stats =
        failures.findAll(spec).stream()
            .collect(
                Collectors.groupingBy(
                    f -> new AbstractMap.SimpleEntry<>(f.getElementId(), f.getErrorCode()),
                    Collectors.collectingAndThen(
                        Collectors.toList(), HistoricalFailureHintResolver::toGroupStats)));

    return stats.entrySet().stream()
        .filter(e -> e.getValue().count() >= MIN_HITS)
        .map(e ->
            new HistoricalFailureHint(
                e.getKey().getKey(),
                e.getKey().getValue(),
                e.getValue().count(),
                e.getValue().lastSeenAt()))
        // sort theo tín hiệu (count desc, recency desc) rồi cap.
        .sorted(
            Comparator.comparingLong(HistoricalFailureHint::count)
                .reversed()
                .thenComparing(
                    HistoricalFailureHint::lastSeenAt,
                    Comparator.nullsLast(Comparator.reverseOrder())))
        .limit(MAX_HINTS)
        .toList();
  }

  private static GroupStats toGroupStats(List<FailureEntity> list) {
    Instant lastSeen =
        list.stream()
            .map(FailureEntity::getDetectedAt)
            .filter(Objects::nonNull)
            .max(Comparator.naturalOrder())
            .orElse(null);
    return new GroupStats(list.size(), lastSeen);
  }

  public record HistoricalFailureHint(
      String elementId, String errorCode, long count, Instant lastSeenAt) {}

  private record GroupStats(long count, Instant lastSeenAt) {}
}
