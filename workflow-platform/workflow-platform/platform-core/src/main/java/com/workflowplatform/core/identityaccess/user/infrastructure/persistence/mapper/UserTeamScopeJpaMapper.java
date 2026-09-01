package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.mapper;

import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.entity.UserTeamScopeJpaEntity;
import java.util.UUID;

public final class UserTeamScopeJpaMapper { public UserTeamScopeJpaEntity toEntity(UUID userId, UUID teamId) { UserTeamScopeJpaEntity e=new UserTeamScopeJpaEntity(); e.setUserId(userId); e.setTeamId(teamId); return e; } }
