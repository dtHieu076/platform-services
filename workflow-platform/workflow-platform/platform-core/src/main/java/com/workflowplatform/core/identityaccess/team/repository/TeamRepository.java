package com.workflowplatform.core.identityaccess.team.repository;

import com.workflowplatform.core.identityaccess.team.entity.TeamEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TeamRepository
        extends JpaRepository<TeamEntity, UUID>, JpaSpecificationExecutor<TeamEntity> {

    boolean existsByName(String name);

    boolean existsByNameAndOrganizationId(String name, UUID organizationId);

    Optional<TeamEntity> findByName(String name);

    Optional<TeamEntity> findByIdAndDeletedAtIsNull(UUID id);

    Optional<TeamEntity> findByIdAndOrganizationIdAndDeletedAtIsNull(UUID id, UUID organizationId);

    List<TeamEntity> findAllByOrganizationIdAndDeletedAtIsNull(UUID organizationId);

    @Query("""
            SELECT t FROM TeamEntity t
            WHERE t.deletedAt IS NULL
              AND (:organizationId IS NULL OR t.organizationId = :organizationId)
              AND (
                  :search IS NULL
                  OR LOWER(t.name) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(t.displayName) LIKE LOWER(CONCAT('%', :search, '%'))
              )
            """)
    Page<TeamEntity> searchActive(
            @Param("organizationId") UUID organizationId,
            @Param("search") String search,
            Pageable pageable);
}