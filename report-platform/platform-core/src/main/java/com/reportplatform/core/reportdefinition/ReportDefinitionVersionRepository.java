package com.reportplatform.core.reportdefinition;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReportDefinitionVersionRepository extends JpaRepository<ReportDefinitionVersionEntity, UUID> {

    @Query("SELECT v FROM ReportDefinitionVersionEntity v WHERE v.reportDefinition.id = :defId AND v.status = 'ACTIVE'")
    Optional<ReportDefinitionVersionEntity> findActiveByDefinitionId(@Param("defId") UUID defId);

    @Query("SELECT v FROM ReportDefinitionVersionEntity v WHERE v.reportDefinition.id = :defId AND v.versionNumber = :version")
    Optional<ReportDefinitionVersionEntity> findByDefinitionAndVersion(@Param("defId") UUID defId, @Param("version") String version);

    boolean existsByReportDefinitionIdAndVersionNumber(UUID defId, String versionNumber);
}
