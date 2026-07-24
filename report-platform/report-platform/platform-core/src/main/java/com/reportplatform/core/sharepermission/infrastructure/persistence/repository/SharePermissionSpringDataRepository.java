package com.reportplatform.core.sharepermission.infrastructure.persistence.repository;

import com.reportplatform.core.sharepermission.infrastructure.persistence.entity.SharePermissionJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SharePermissionSpringDataRepository extends JpaRepository<SharePermissionJpaEntity, UUID> {
    Optional<SharePermissionJpaEntity> findByGranteeTenantIdAndDefinitionIdAndStatus(
            UUID granteeTenantId, UUID definitionId, String status);
}
