package com.reportplatform.core.job.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.reportplatform.core.job.entity.ReportResultEntity;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface ReportResultRepository extends JpaRepository<ReportResultEntity, UUID> {

    Optional<ReportResultEntity> findByJobId(UUID jobId);

    @Modifying
    @Query("UPDATE ReportResultEntity rr SET rr.status = 'EXPIRED' WHERE rr.ttlExpiresAt < :now")
    void markExpired(@Param("now") Instant now);
}
