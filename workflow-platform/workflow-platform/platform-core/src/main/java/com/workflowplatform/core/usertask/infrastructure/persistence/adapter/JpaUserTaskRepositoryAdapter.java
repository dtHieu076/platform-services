package com.workflowplatform.core.usertask.infrastructure.persistence.adapter;

import com.workflowplatform.core.usertask.application.port.out.UserTaskRepositoryPort;
import com.workflowplatform.core.usertask.domain.model.UserTask;
import com.workflowplatform.core.usertask.infrastructure.persistence.mapper.UserTaskJpaMapper;
import com.workflowplatform.core.usertask.infrastructure.persistence.repository.UserTaskSpringDataRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public final class JpaUserTaskRepositoryAdapter implements UserTaskRepositoryPort {

  private final UserTaskSpringDataRepository repository;
  private final UserTaskJpaMapper mapper;

  @Override
  public Optional<UserTask> findById(UUID environmentId, UUID userTaskId) {
    return repository.findByIdAndEnvironmentId(userTaskId, environmentId).map(mapper::toDomain);
  }

  @Override
  public Optional<UserTask> findByZeebeUserTaskKey(UUID environmentId, Long zeebeUserTaskKey) {
    return repository
        .findByEnvironmentIdAndZeebeUserTaskKey(environmentId, zeebeUserTaskKey)
        .map(mapper::toDomain);
  }

  @Override
  public UserTask save(UserTask userTask) {
    return mapper.toDomain(repository.save(mapper.toEntity(userTask)));
  }
}
