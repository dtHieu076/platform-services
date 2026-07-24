package com.workflowplatform.core.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Repository for user_team_scopes (UC-50). */
public interface UserTeamScopeRepository extends JpaRepository<UserTeamScopeEntity, UUID> {

    @Query("SELECT s.teamId FROM UserTeamScopeEntity s WHERE s.userId = :userId")
    Set<UUID> findTeamIdsByUserId(@Param("userId") UUID userId);

    @Query("SELECT s.userId FROM UserTeamScopeEntity s WHERE s.teamId = :teamId")
    List<UUID> findUserIdsByTeamId(@Param("teamId") UUID teamId);

    @Modifying
    @Query("DELETE FROM UserTeamScopeEntity s WHERE s.userId = :userId")
    void deleteByUserId(@Param("userId") UUID userId);
}
