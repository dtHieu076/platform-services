package com.reportplatform.core.reportdefinition.infrastructure.persistence.repository;

import com.reportplatform.core.reportdefinition.infrastructure.persistence.entity.ReportDefinitionJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ReportDefinitionSpringDataRepository extends JpaRepository<ReportDefinitionJpaEntity, UUID> {
    Optional<ReportDefinitionJpaEntity> findByTenantIdAndReportCode(UUID tenantId, String reportCode);
    boolean existsByTenantIdAndReportCode(UUID tenantId, String reportCode);
}
