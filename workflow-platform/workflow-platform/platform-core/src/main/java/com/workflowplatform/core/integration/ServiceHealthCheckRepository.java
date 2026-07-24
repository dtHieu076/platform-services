package com.workflowplatform.core.integration;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface ServiceHealthCheckRepository extends JpaRepository<ServiceHealthCheckEntity, UUID> {

    List<ServiceHealthCheckEntity> findByServiceIdOrderByCheckedAtDesc(UUID serviceId);

    @Modifying
    @Query("DELETE FROM ServiceHealthCheckEntity h WHERE h.checkedAt < :retentionThreshold")
    int deleteExpiredHealthChecks(@Param("retentionThreshold") Instant retentionThreshold);
}