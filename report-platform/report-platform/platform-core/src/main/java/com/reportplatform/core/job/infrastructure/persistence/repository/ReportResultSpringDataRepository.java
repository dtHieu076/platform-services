package com.reportplatform.core.job.infrastructure.persistence.repository;

import com.reportplatform.core.job.infrastructure.persistence.entity.ReportResultJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ReportResultSpringDataRepository extends JpaRepository<ReportResultJpaEntity, UUID> {
    Optional<ReportResultJpaEntity> findByJobId(UUID jobId);
}
