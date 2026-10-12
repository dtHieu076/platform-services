package com.workflowplatform.core.processinstance.integration.adapter;

import com.workflowplatform.core.incident.entity.IncidentEntity;
import com.workflowplatform.core.incident.repository.IncidentRepository;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceIncidentResponse;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Cross-module: query incident data cho process instance detail + history. */
@Component
@RequiredArgsConstructor
public class IncidentQueryAdapter {

  private static final String OPEN_STATUS = "open";

  private final IncidentRepository repository;

  public List<ProcessInstanceIncidentResponse> openIncidents(UUID processInstanceId) {
    return repository.findByProcessInstanceIdAndStatus(processInstanceId, OPEN_STATUS).stream()
        .map(this::toOpenIncidentResponse)
        .toList();
  }

  public long countOpenIncidents(UUID processInstanceId) {
    return repository.countByProcessInstanceIdAndStatus(processInstanceId, OPEN_STATUS);
  }

  /** Dùng cho history — trả entity (giống code cũ JpaProcessInstanceHistoryQueryAdapter). */
  public List<IncidentEntity> findByProcessInstanceIdAndElementInstanceKeyIn(
      UUID processInstanceId, Collection<Long> elementInstanceKeys) {
    return repository.findByProcessInstanceIdAndElementInstanceKeyIn(
        processInstanceId, elementInstanceKeys);
  }

  private ProcessInstanceIncidentResponse toOpenIncidentResponse(IncidentEntity e) {
    return new ProcessInstanceIncidentResponse(
        e.getId(), e.getIncidentType(), e.getIncidentMessage(), e.getStatus(), e.getCreatedAt());
  }
}
