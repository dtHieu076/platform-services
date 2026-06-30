package com.workflow_platform.core.task;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExternalTaskRepository extends JpaRepository<ExternalTaskEntity, UUID> {
    Optional<ExternalTaskEntity> findByCamundaTaskId(String camundaTaskId);
    List<ExternalTaskEntity> findByTopicIdAndStatus(UUID topicId, String status);
    List<ExternalTaskEntity> findByProcessInstanceId(UUID processInstanceId);
    List<ExternalTaskEntity> findByLockedByServiceIdAndStatus(UUID lockedByServiceId, String status);
}
