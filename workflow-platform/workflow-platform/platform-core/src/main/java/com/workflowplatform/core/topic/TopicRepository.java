package com.workflowplatform.core.topic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Repository for topics (= Zeebe Job Type registry, UC-30/31/35). */
public interface TopicRepository extends JpaRepository<TopicEntity, UUID>, TopicRepositoryCustom {

    Optional<TopicEntity> findByEnvironmentIdAndName(UUID environmentId, String name);

    List<TopicEntity> findByEnvironmentIdAndNameIn(UUID environmentId, List<String> names);

    Optional<TopicEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);
}
