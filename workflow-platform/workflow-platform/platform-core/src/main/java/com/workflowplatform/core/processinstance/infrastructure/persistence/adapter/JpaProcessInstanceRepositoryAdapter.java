package com.workflowplatform.core.processinstance.infrastructure.persistence.adapter;

import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceRepositoryPort;
import com.workflowplatform.core.processinstance.domain.model.ProcessInstance;
import com.workflowplatform.core.processinstance.infrastructure.persistence.mapper.ProcessInstanceJpaMapper;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.ProcessInstanceSpringDataRepository;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaProcessInstanceRepositoryAdapter implements ProcessInstanceRepositoryPort {
  private final ProcessInstanceSpringDataRepository repo;
  private final ProcessInstanceJpaMapper mapper;

  public Optional<ProcessInstance> findById(UUID id) {
    return repo.findById(id).map(mapper::toDomain);
  }

  public Optional<ProcessInstance> findByIdAndEnvironment(UUID id, UUID environmentId) {
    return repo.findByIdAndEnvironmentId(id, environmentId).map(mapper::toDomain);
  }

  public Optional<ProcessInstance> findByZeebeProcessInstanceKey(Long zeebeKey) {
    return repo.findByZeebeProcessInstanceKey(zeebeKey).map(mapper::toDomain);
  }

  public ProcessInstance save(ProcessInstance instance) {
    return mapper.toDomain(repo.save(mapper.toEntity(instance)));
  }
}
