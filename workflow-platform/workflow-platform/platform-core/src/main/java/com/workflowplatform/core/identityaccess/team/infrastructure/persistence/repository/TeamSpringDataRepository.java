package com.workflowplatform.core.identityaccess.team.infrastructure.persistence.repository;

import com.workflowplatform.core.identityaccess.team.infrastructure.persistence.entity.TeamJpaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface TeamSpringDataRepository extends JpaRepository<TeamJpaEntity, UUID>, JpaSpecificationExecutor<TeamJpaEntity> {

    boolean existsByName(String name);

    Optional<TeamJpaEntity> findByName(String name);

    @Query("SELECT t FROM TeamJpaEntity t WHERE (:includeDeleted = true OR t.deletedAt IS NULL) " +
           "AND (:search IS NULL OR LOWER(t.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(t.displayName) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<TeamJpaEntity> searchTeams(@Param("search") String search, @Param("includeDeleted") boolean includeDeleted, Pageable pageable);
}
