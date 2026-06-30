package com.workflow_platform.core.job;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface BackgroundJobRepository extends JpaRepository<BackgroundJobEntity, UUID> {
    List<BackgroundJobEntity> findByJobTypeAndStatus(String jobType, String status);
}
