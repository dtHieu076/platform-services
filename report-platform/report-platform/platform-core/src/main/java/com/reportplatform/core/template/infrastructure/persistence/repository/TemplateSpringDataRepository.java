package com.reportplatform.core.template.infrastructure.persistence.repository;

import com.reportplatform.core.template.infrastructure.persistence.entity.TemplateJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TemplateSpringDataRepository extends JpaRepository<TemplateJpaEntity, UUID> {
    Optional<TemplateJpaEntity> findByIdAndTenantId(UUID id, UUID tenantId);
    Optional<TemplateJpaEntity> findByTenantIdAndTemplateCode(UUID tenantId, String templateCode);
    boolean existsByTenantIdAndTemplateCode(UUID tenantId, String templateCode);
}
