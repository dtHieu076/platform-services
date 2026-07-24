package com.reportplatform.core.template.infrastructure.persistence.repository;

import com.reportplatform.core.template.infrastructure.persistence.entity.TemplateJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TemplateSpringDataRepository extends JpaRepository<TemplateJpaEntity, UUID> {
    Optional<TemplateJpaEntity> findByTenantIdAndTemplateCode(UUID tenantId, String templateCode);
    boolean existsByTenantIdAndTemplateCode(UUID tenantId, String templateCode);
}
