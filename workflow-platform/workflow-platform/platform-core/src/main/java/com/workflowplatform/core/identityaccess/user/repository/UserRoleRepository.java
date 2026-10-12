package com.workflowplatform.core.identityaccess.user.repository;

import com.workflowplatform.core.identityaccess.user.entity.UserRoleEntity;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRoleRepository extends JpaRepository<UserRoleEntity, UUID> {

  @Query("select r.roleName from UserRoleEntity r where r.userId = :userId")
  Set<String> findRoleNamesByUserId(@Param("userId") UUID userId);

  boolean existsByUserIdAndRoleName(UUID userId, String roleName);

  void deleteByUserId(UUID userId);

  @Query(
      "select count(distinct u.id) from UserEntity u "
          + "join UserRoleEntity r on r.userId = u.id "
          + "where r.roleName = :roleName "
          + "and u.deletedAt is null and u.status = 'active'")
  long countActiveUsersWithRole(@Param("roleName") String roleName);

  default void replaceRoles(UUID userId, Set<String> roleNames) {
    deleteByUserId(userId);
    roleNames.forEach(r -> save(UserRoleEntity.create(userId, r)));
  }

  default boolean hasRole(UUID userId, String roleName) {
    return existsByUserIdAndRoleName(userId, roleName);
  }
}
