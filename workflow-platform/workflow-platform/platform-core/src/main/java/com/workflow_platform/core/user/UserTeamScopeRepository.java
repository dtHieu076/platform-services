package com.workflow_platform.core.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public interface UserTeamScopeRepository extends JpaRepository<UserTeamScopeEntity, UUID> {
    List<UserTeamScopeEntity> findByUserIdAndRevokedAtIsNull(UUID userId);
}
