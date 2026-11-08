package com.workflowplatform.core.identityaccess.organization.repository;

import com.workflowplatform.core.identityaccess.organization.entity.OrganizationEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationRepository extends JpaRepository<OrganizationEntity, UUID> {

    Optional<OrganizationEntity> findByIdAndDeletedAtIsNull(UUID id);

    Optional<OrganizationEntity> findBySlugIgnoreCaseAndDeletedAtIsNull(String slug);

    boolean existsBySlugIgnoreCaseAndDeletedAtIsNull(String slug);

    List<OrganizationEntity> findAllByIdInAndDeletedAtIsNull(Collection<UUID> ids);

    long countByDeletedAtIsNull();
}