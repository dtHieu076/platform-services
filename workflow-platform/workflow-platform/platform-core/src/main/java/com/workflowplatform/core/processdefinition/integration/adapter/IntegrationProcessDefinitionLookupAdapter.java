package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.integration.integration.port.ProcessDefinitionLookupPort;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionEntity;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionRepository;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IntegrationProcessDefinitionLookupAdapter implements ProcessDefinitionLookupPort {

  private final ProcessDefinitionRepository repository;

  @Override
  public Optional<ProcessDefinitionSummary> findById(UUID processDefinitionId) {
    if (processDefinitionId == null) return Optional.empty();
    return repository.findById(processDefinitionId).map(this::toSummary);
  }

  @Override
  public Map<UUID, ProcessDefinitionSummary> findAllByIds(Collection<UUID> ids) {
    if (ids == null || ids.isEmpty()) return Map.of();
    return repository.findAllById(ids).stream()
        .collect(Collectors.toMap(ProcessDefinitionEntity::getId, this::toSummary, (a, b) -> a));
  }

  private ProcessDefinitionSummary toSummary(ProcessDefinitionEntity e) {
    return new ProcessDefinitionSummary(
        e.getId(), e.getBpmnProcessId(), e.getName(), e.getLatestVersion(), e.getStatus());
  }
}
