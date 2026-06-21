package com.reportplatform.core.sharepermission;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SharePermissionRepository extends JpaRepository<ReportSharePermissionEntity, UUID> {

    @Query("SELECT sp FROM ReportSharePermissionEntity sp WHERE sp.ownerTenant.id = :ownerId AND sp.targetTenant.id = :targetId AND sp.reportCode = :reportCode")
    Optional<ReportSharePermissionEntity> findByOwnerTargetAndReportCode(
            @Param("ownerId") UUID ownerId,
            @Param("targetId") UUID targetId,
            @Param("reportCode") String reportCode);

    boolean existsByOwnerTenantIdAndTargetTenantIdAndReportCode(UUID ownerId, UUID targetId, String reportCode);

    @Query("SELECT CASE WHEN COUNT(sp) > 0 THEN true ELSE false END FROM ReportSharePermissionEntity sp WHERE sp.ownerTenant.id = :ownerId AND sp.targetTenant.id = :targetId AND sp.reportCode = :reportCode AND (sp.expiresAt IS NULL OR sp.expiresAt > CURRENT_TIMESTAMP)")
    boolean checkCrossTenantAccess(@Param("ownerId") UUID ownerId, @Param("targetId") UUID targetId, @Param("reportCode") String reportCode);
}
