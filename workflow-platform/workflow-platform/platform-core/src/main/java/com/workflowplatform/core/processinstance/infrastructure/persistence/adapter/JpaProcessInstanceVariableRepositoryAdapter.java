package com.workflowplatform.core.processinstance.infrastructure.persistence.adapter;

import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceVariableRepositoryPort;
import com.workflowplatform.core.processinstance.domain.model.ProcessInstanceVariable;
import com.workflowplatform.core.processinstance.infrastructure.persistence.mapper.ProcessInstanceVariableJpaMapper;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.ProcessInstanceVariableSpringDataRepository;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class JpaProcessInstanceVariableRepositoryAdapter
    implements ProcessInstanceVariableRepositoryPort {

  private final ProcessInstanceVariableSpringDataRepository repository;
  private final ProcessInstanceVariableJpaMapper mapper;

  public JpaProcessInstanceVariableRepositoryAdapter(
      ProcessInstanceVariableSpringDataRepository repository,
      ProcessInstanceVariableJpaMapper mapper) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.mapper = Objects.requireNonNull(mapper, "mapper");
  }

  @Override
  public List<ProcessInstanceVariable> findByProcessInstanceId(UUID processInstanceId) {
    return repository.findByProcessInstanceId(processInstanceId).stream()
        .map(mapper::toDomain)
        .toList();
  }

  @Override
  public Optional<ProcessInstanceVariable> findByNameAndScope(
      UUID processInstanceId, String name, Long scopeElementInstanceKey) {
    if (processInstanceId == null || name == null) return Optional.empty();
    return repository
        .findByProcessInstanceIdAndVariableNameAndScopeElementInstanceKey(
            processInstanceId, name, scopeElementInstanceKey)
        .map(mapper::toDomain);
  }

  @Override
  public ProcessInstanceVariable save(ProcessInstanceVariable variable) {
    return mapper.toDomain(repository.save(mapper.toEntity(variable)));
  }
}
