package com.workflowplatform.core.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Set;
import java.util.UUID;

/** Repository for user_roles (UC-49). */
public interface UserRoleRepository extends JpaRepository<UserRoleEntity, UUID> {

    @Query("SELECT ur.roleName FROM UserRoleEntity ur WHERE ur.userId = :userId")
    Set<String> findRoleNamesByUserId(@Param("userId") UUID userId);

    @Modifying
    @Query("DELETE FROM UserRoleEntity ur WHERE ur.userId = :userId")
    void deleteByUserId(@Param("userId") UUID userId);
}
