package com.workflowplatform.core.selfhealing.pipeline.detection.detector;

import com.workflowplatform.core.incident.entity.IncidentEntity;
import com.workflowplatform.core.incident.repository.IncidentRepository;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceEntity;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceRepository;
import com.workflowplatform.core.selfhealing.domain.enums.FailureSeverity;
import com.workflowplatform.core.selfhealing.domain.enums.FailureType;
import com.workflowplatform.core.selfhealing.domain.vo.DetectionSignal;
import com.workflowplatform.core.selfhealing.pipeline.detection.SignalDetector;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IncidentDetector implements SignalDetector {

  private final IncidentRepository incidents;
  private final ProcessInstanceRepository instances;

  @Override
  public FailureType type() {
    return FailureType.INCIDENT;
  }

  @Override
  public List<DetectionSignal> detect(UUID environmentId, Instant since) {
    if (environmentId == null || since == null) return List.of();

    // 1. Query incidents (giữ nguyên logic từ JpaIncidentSourceAdapter)
    Specification<IncidentEntity> spec =
        (root, cq, cb) -> {
          Subquery<UUID> piSub = cq.subquery(UUID.class);
          Root<ProcessInstanceEntity> pi = piSub.from(ProcessInstanceEntity.class);
          piSub.select(pi.get("id")).where(cb.equal(pi.get("environmentId"), environmentId));
          return cb.and(
              cb.equal(cb.lower(root.get("status")), "open"),
              cb.greaterThan(root.get("createdAt"), since),
              root.get("processInstanceId").in(piSub));
        };
    List<IncidentEntity> open = incidents.findAll(spec);
    if (open.isEmpty()) return List.of();

    // 2. Batch query process_instances
    Set<UUID> piIds =
        open.stream()
            .map(IncidentEntity::getProcessInstanceId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    Map<UUID, ProcessInstanceEntity> piById =
        piIds.isEmpty()
            ? Map.of()
            : instances.findAllById(piIds).stream()
                .collect(Collectors.toMap(ProcessInstanceEntity::getId, Function.identity()));

    // 3. Map thẳng sang DetectionSignal (bỏ lớp trung gian OpenIncidentSignal)
    return open.stream()
        .map(i -> toSignal(environmentId, i, piById.get(i.getProcessInstanceId())))
        .toList();
  }

  private DetectionSignal toSignal(UUID envId, IncidentEntity i, ProcessInstanceEntity pi) {
    Map<String, Object> evidence =
        Map.of(
            "incidentId",
            i.getId(),
            "retryAttempts",
            i.getRetryAttempts() == null ? 0 : i.getRetryAttempts());
    return new DetectionSignal(
        FailureType.INCIDENT,
        envId,
        i.getProcessInstanceId(),
        pi == null ? null : pi.getProcessDefinitionId(),
        pi == null ? null : pi.getProcessVersion(),
        i.getElementId(),
        null, // topicName luôn null
        i.getIncidentMessage(),
        i.getIncidentType(),
        FailureSeverity.HIGH,
        i.getIncidentType(),
        evidence,
        i.getCreatedAt());
  }
}
