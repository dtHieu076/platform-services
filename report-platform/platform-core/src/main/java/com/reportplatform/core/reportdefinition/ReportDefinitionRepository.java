package com.reportplatform.core.reportdefinition;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReportDefinitionRepository extends JpaRepository<ReportDefinitionEntity, UUID> {

    @Query("SELECT rd FROM ReportDefinitionEntity rd WHERE rd.tenant.id = :tenantId AND rd.reportCode = :reportCode")
    Optional<ReportDefinitionEntity> findByTenantAndCode(@Param("tenantId") UUID tenantId, @Param("reportCode") String reportCode);

    boolean existsByTenantIdAndReportCode(UUID tenantId, String reportCode);

    @Query("SELECT CASE WHEN COUNT(rd) > 0 THEN true ELSE false END FROM ReportDefinitionEntity rd WHERE rd.tenant.id = :tenantId AND rd.status = 'ACTIVE'")
    boolean existsActiveByTenant(@Param("tenantId") UUID tenantId);
}
