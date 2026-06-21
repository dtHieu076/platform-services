package com.reportplatform.core.admin;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AdminUserRepository extends JpaRepository<AdminUserEntity, UUID> {

    Optional<AdminUserEntity> findByUsernameAndStatus(String username, AdminUserEntity.AdminStatus status);

    Optional<AdminUserEntity> findByUsername(String username);
}
