package com.workflowplatform.core.processinstance.infrastructure.persistence.adapter;

import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceElementRepositoryPort;
import com.workflowplatform.core.processinstance.domain.model.ProcessInstanceElement;
import com.workflowplatform.core.processinstance.infrastructure.persistence.mapper.ProcessInstanceElementJpaMapper;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.ProcessInstanceElementSpringDataRepository;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class JpaProcessInstanceElementRepositoryAdapter
    implements ProcessInstanceElementRepositoryPort {

  private final ProcessInstanceElementSpringDataRepository repository;
  private final ProcessInstanceElementJpaMapper mapper;

  public JpaProcessInstanceElementRepositoryAdapter(
      ProcessInstanceElementSpringDataRepository repository,
      ProcessInstanceElementJpaMapper mapper) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.mapper = Objects.requireNonNull(mapper, "mapper");
  }

  @Override
  public List<ProcessInstanceElement> findByProcessInstanceId(UUID processInstanceId) {
    return repository.findByProcessInstanceIdOrderByActivatedAtAsc(processInstanceId).stream()
        .map(mapper::toDomain)
        .toList();
  }

  @Override
  public List<ProcessInstanceElement> findActiveByProcessInstanceId(UUID processInstanceId) {
    return repository.findByProcessInstanceIdAndState(processInstanceId, "active").stream()
        .map(mapper::toDomain)
        .toList();
  }

  @Override
  public Optional<ProcessInstanceElement> findByElementInstanceKey(Long elementInstanceKey) {
    if (elementInstanceKey == null) return Optional.empty();
    return repository.findByElementInstanceKey(elementInstanceKey).map(mapper::toDomain);
  }

  @Override
  public ProcessInstanceElement save(ProcessInstanceElement element) {
    return mapper.toDomain(repository.save(mapper.toEntity(element)));
  }
}
