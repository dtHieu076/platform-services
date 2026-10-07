package com.workflowplatform.core.processinstance.infrastructure.integration;

import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.ProcessDefinitionSpringDataRepository;
import com.workflowplatform.core.processinstance.application.port.out.ProcessDefinitionLookupPort;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.Objects;
import java.util.UUID;

public final class ProcessDefinitionLookupAdapter implements ProcessDefinitionLookupPort {

  private static final String ACTIVE_STATUS = "active";

  private final ProcessDefinitionSpringDataRepository repository;

  public ProcessDefinitionLookupAdapter(ProcessDefinitionSpringDataRepository repository) {
    this.repository = Objects.requireNonNull(repository, "repository");
  }

  @Override
  public DefinitionInfo requireActiveByProcessKey(UUID environmentId, String processKey) {
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(processKey, "processKey");

    var entity =
        repository
            .findByEnvironmentIdAndBpmnProcessIdAndArchivedAtIsNull(environmentId, processKey)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.PROCESS_NOT_FOUND,
                        "Process definition not found for key: " + processKey));

    boolean active = ACTIVE_STATUS.equalsIgnoreCase(entity.getStatus());

    return new DefinitionInfo(
        entity.getId(),
        entity.getBpmnProcessId(),
        entity.getName(),
        entity.getLatestVersion(),
        active,
        entity.getOwnerTeamId());
  }
}
