package com.reportplatform.core.reportdefinition.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.reportplatform.core.reportdefinition.entity.ReportDefinitionVersionEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReportDefinitionVersionRepository extends JpaRepository<ReportDefinitionVersionEntity, UUID> {

    @Query("SELECT v FROM ReportDefinitionVersionEntity v WHERE v.reportDefinition.id = :defId AND v.status = 'ACTIVE'")
    Optional<ReportDefinitionVersionEntity> findActiveByDefinitionId(@Param("defId") UUID defId);

    @Query("SELECT v FROM ReportDefinitionVersionEntity v WHERE v.reportDefinition.id = :defId AND v.versionNumber = :version")
    Optional<ReportDefinitionVersionEntity> findByDefinitionAndVersion(@Param("defId") UUID defId,
            @Param("version") String version);

    boolean existsByReportDefinitionIdAndVersionNumber(UUID defId, String versionNumber);

    @Query("SELECT v FROM ReportDefinitionVersionEntity v WHERE v.reportDefinition.id = :defId ORDER BY v.createdAt DESC")
    List<ReportDefinitionVersionEntity> findByReportDefinitionId(@Param("defId") UUID defId);
}