package com.workflowplatform.core.processinstance.integration.adapter;

import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionRepository;
import com.workflowplatform.core.processinstance.integration.port.ProcessDefinitionLookupPort;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProcessDefinitionLookupAdapter implements ProcessDefinitionLookupPort {

  private static final String ACTIVE_STATUS = "active";

  private final ProcessDefinitionRepository repository;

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

  @Override
  public Optional<DefinitionInfo> findByProcessKey(UUID environmentId, String processKey) {
    if (environmentId == null || processKey == null || processKey.isBlank()) {
      return Optional.empty();
    }
    return repository
        .findByEnvironmentIdAndBpmnProcessIdAndArchivedAtIsNull(environmentId, processKey)
        .map(
            entity ->
                new DefinitionInfo(
                    entity.getId(),
                    entity.getBpmnProcessId(),
                    entity.getName(),
                    entity.getLatestVersion(),
                    ACTIVE_STATUS.equalsIgnoreCase(entity.getStatus()),
                    entity.getOwnerTeamId()));
  }
}
