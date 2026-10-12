package com.workflowplatform.core.backgroundjob.repository;

import com.workflowplatform.core.backgroundjob.entity.BackgroundJobEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface BackgroundJobRepository
    extends JpaRepository<BackgroundJobEntity, UUID>,
        JpaSpecificationExecutor<BackgroundJobEntity> {

  List<BackgroundJobEntity> findByJobTypeAndStatusOrderByCreatedAtAsc(
      String jobType, String status);

  default Optional<BackgroundJobEntity> findFirstQueued(String jobType) {
    return findByJobTypeAndStatusOrderByCreatedAtAsc(jobType, "queued").stream().findFirst();
  }
}
