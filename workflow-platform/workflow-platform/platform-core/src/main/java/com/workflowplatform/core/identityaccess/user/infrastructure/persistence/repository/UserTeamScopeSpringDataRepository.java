package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.repository;

import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.entity.UserTeamScopeJpaEntity;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface UserTeamScopeSpringDataRepository extends JpaRepository<UserTeamScopeJpaEntity, UUID> {
 @Query("select s.teamId from UserTeamScopeJpaEntity s where s.userId = :userId") Set<UUID> findTeamIdsByUserId(@Param("userId") UUID userId);
 void deleteByUserId(UUID userId);
}
