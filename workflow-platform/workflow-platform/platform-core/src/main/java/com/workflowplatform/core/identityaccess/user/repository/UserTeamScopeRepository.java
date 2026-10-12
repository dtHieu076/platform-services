package com.workflowplatform.core.identityaccess.user.repository;

import com.workflowplatform.core.identityaccess.user.entity.UserTeamScopeEntity;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserTeamScopeRepository extends JpaRepository<UserTeamScopeEntity, UUID> {

  @Query("select s.teamId from UserTeamScopeEntity s where s.userId = :userId")
  Set<UUID> findTeamIdsByUserId(@Param("userId") UUID userId);

  void deleteByUserId(UUID userId);

  default void replaceTeamScopes(UUID userId, Set<UUID> teamIds) {
    deleteByUserId(userId);
    teamIds.forEach(t -> save(UserTeamScopeEntity.create(userId, t)));
  }
}
