package com.workflowplatform.core.processinstance.infrastructure.integration;

import com.workflowplatform.core.incident.infrastructure.persistence.entity.IncidentJpaEntity;
import com.workflowplatform.core.incident.infrastructure.persistence.repository.IncidentSpringDataRepository;
import com.workflowplatform.core.processinstance.application.port.out.IncidentQueryPort;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceIncidentView;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IncidentQueryAdapter implements IncidentQueryPort {

  private static final String OPEN_STATUS = "open";

  private final IncidentSpringDataRepository repository;

  @Override
  public List<ProcessInstanceIncidentView> openIncidents(UUID processInstanceId) {
    return repository.findByProcessInstanceIdAndStatus(processInstanceId, OPEN_STATUS).stream()
        .map(this::toView)
        .toList();
  }

  @Override
  public long countOpenIncidents(UUID processInstanceId) {
    return repository.countByProcessInstanceIdAndStatus(processInstanceId, OPEN_STATUS);
  }

  private ProcessInstanceIncidentView toView(IncidentJpaEntity e) {
    return new ProcessInstanceIncidentView(
        e.getId(), e.getIncidentType(), e.getIncidentMessage(), e.getStatus(), e.getCreatedAt());
  }
}
