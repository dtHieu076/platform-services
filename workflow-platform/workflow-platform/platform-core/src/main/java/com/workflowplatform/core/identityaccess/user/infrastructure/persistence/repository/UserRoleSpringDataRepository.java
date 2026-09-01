package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.repository;

import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.entity.UserRoleJpaEntity;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface UserRoleSpringDataRepository extends JpaRepository<UserRoleJpaEntity, UUID> {
 @Query("select r.roleName from UserRoleJpaEntity r where r.userId = :userId") Set<String> findRoleNamesByUserId(@Param("userId") UUID userId);
 void deleteByUserId(UUID userId);
 boolean existsByUserIdAndRoleName(UUID userId, String roleName);
 @Query("select count(distinct u.id) from UserJpaEntity u join UserRoleJpaEntity r on r.userId = u.id where r.roleName = :roleName and u.deletedAt is null and u.status = 'active'") long countActiveUsersWithRole(@Param("roleName") String roleName);
}
