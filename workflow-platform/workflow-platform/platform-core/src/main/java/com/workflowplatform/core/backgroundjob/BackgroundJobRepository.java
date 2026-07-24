package com.workflowplatform.core.backgroundjob;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/** Repository for background_jobs (UC-10, UC-28, UC-46, UC-58 async job tracking). */
public interface BackgroundJobRepository extends JpaRepository<BackgroundJobEntity, UUID> {

    List<BackgroundJobEntity> findByStatusOrderByCreatedAtAsc(String status);

    List<BackgroundJobEntity> findByJobTypeAndStatus(String jobType, String status);
}
