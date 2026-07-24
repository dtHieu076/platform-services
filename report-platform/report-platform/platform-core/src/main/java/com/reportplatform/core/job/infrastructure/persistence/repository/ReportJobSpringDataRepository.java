package com.reportplatform.core.job.infrastructure.persistence.repository;

import com.reportplatform.core.job.infrastructure.persistence.entity.ReportJobJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ReportJobSpringDataRepository extends JpaRepository<ReportJobJpaEntity, UUID> {
}
