package com.reportplatform.core.admin.infrastructure.persistence.repository;

import com.reportplatform.core.admin.infrastructure.persistence.entity.AdminJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AdminSpringDataRepository extends JpaRepository<AdminJpaEntity, UUID> {
    Optional<AdminJpaEntity> findByUsername(String username);
    boolean existsByUsername(String username);

    // US-02 G4 — đếm theo role + status (String, khớp cột entity)
    long countByRoleAndStatus(String role, String status);
}
