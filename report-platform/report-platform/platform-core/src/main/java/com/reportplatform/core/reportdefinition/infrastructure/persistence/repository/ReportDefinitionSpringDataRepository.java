package com.reportplatform.core.reportdefinition.infrastructure.persistence.repository;
import com.reportplatform.core.reportdefinition.infrastructure.persistence.entity.ReportDefinitionJpaEntity;

import io.lettuce.core.dynamic.annotation.Param;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
public interface ReportDefinitionSpringDataRepository extends JpaRepository<ReportDefinitionJpaEntity, UUID> {
    Optional<ReportDefinitionJpaEntity> findByIdAndTenantId(UUID id, UUID tenantId);
    Optional<ReportDefinitionJpaEntity> findByTenantIdAndReportCode(UUID tenantId, String reportCode);
    boolean existsByTenantIdAndReportCode(UUID tenantId, String reportCode);
    long countByTenantId(UUID tenantId);
    /**
     * US-047 S3: số Definition (distinct) có ÍT NHẤT một version tham chiếu templateId.
     * Dùng cho TemplateDependencyContributor để chặn xoá cứng template còn được dùng.
     */
    @Query("SELECT COUNT(DISTINCT v.definition.id) "
            + "FROM ReportDefinitionVersionJpaEntity v WHERE v.templateId = :templateId")
    long countDefinitionsReferencingTemplate(@Param("templateId") UUID templateId);
}
