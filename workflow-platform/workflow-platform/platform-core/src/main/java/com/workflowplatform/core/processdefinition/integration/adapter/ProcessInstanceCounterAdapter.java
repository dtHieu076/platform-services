package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.incident.repository.IncidentRepository;
import com.workflowplatform.core.processdefinition.integration.ProcessInstanceCounterPort;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceRepository;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProcessInstanceCounterAdapter implements ProcessInstanceCounterPort {

  private static final String RUNNING_STATUS = "running";
  private static final String SUSPENDED_STATUS = "suspended";
  private static final String COMPLETED_STATUS = "completed";
  private static final String OPEN_STATUS = "open";

  private final ProcessInstanceRepository processInstances;
  private final IncidentRepository incidents;

  @Override
  public long countRunningByDefinitionId(UUID processDefinitionId) {
    Objects.requireNonNull(processDefinitionId, "processDefinitionId");
    return processInstances.countByProcessDefinitionIdAndStatus(
        processDefinitionId, RUNNING_STATUS);
  }

  @Override
  public long countSuspendedByDefinitionId(UUID processDefinitionId) {
    Objects.requireNonNull(processDefinitionId, "processDefinitionId");
    return processInstances.countByProcessDefinitionIdAndStatus(
        processDefinitionId, SUSPENDED_STATUS);
  }

  @Override
  public long countOpenIncidentsByDefinitionId(UUID processDefinitionId) {
    Objects.requireNonNull(processDefinitionId, "processDefinitionId");
    return incidents.countByProcessDefinitionIdAndStatus(processDefinitionId, OPEN_STATUS);
  }

  @Override
  public long countCompletedByDefinitionId(UUID processDefinitionId) {
    Objects.requireNonNull(processDefinitionId, "processDefinitionId");
    return processInstances.countByProcessDefinitionIdAndStatus(
        processDefinitionId, COMPLETED_STATUS);
  }
}
