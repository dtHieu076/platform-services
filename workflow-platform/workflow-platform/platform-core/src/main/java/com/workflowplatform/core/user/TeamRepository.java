package com.workflowplatform.core.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

/** Repository for teams (base scoping unit for UC-08/UC-50). */
public interface TeamRepository extends JpaRepository<TeamEntity, UUID>, JpaSpecificationExecutor<TeamEntity> {

    Optional<TeamEntity> findByName(String name);
}
