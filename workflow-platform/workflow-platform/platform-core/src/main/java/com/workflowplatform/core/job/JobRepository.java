package com.workflowplatform.core.job;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository for the jobs shadow table (UC-24, UC-32, UC-60 -> UC-64).
 * Standard CRUD + Specification for dynamic list filters, plus a custom
 * fragment for DTO mapping, bulk transitions and reporting aggregation.
 */
public interface JobRepository extends JpaRepository<JobEntity, UUID>,
        JpaSpecificationExecutor<JobEntity>, JobRepositoryCustom {

    Optional<JobEntity> findByZeebeJobKey(long zeebeJobKey);

    java.util.List<JobEntity> findByProcessInstanceIdAndStatusIn(UUID processInstanceId,
            java.util.List<String> statuses);

    // Chốt chặn bảo vệ (Safety Guard) đếm số Job đang lock của một service
    long countByLockedByServiceIdAndStatus(UUID lockedByServiceId, String status);
}
