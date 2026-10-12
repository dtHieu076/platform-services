package com.workflowplatform.core.topic.repository;

import com.workflowplatform.core.topic.entity.TopicEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface TopicRepository
    extends JpaRepository<TopicEntity, UUID>, JpaSpecificationExecutor<TopicEntity> {

  Optional<TopicEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);

  Optional<TopicEntity> findByEnvironmentIdAndName(UUID environmentId, String name);

  boolean existsByEnvironmentIdAndNameAndIdNot(UUID environmentId, String name, UUID id);
}
