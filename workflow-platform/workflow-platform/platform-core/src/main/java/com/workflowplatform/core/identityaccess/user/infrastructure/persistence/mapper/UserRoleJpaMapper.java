package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.mapper;

import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.entity.UserRoleJpaEntity;
import java.util.UUID;

public final class UserRoleJpaMapper { public UserRoleJpaEntity toEntity(UUID userId, String roleName) { UserRoleJpaEntity e=new UserRoleJpaEntity(); e.setUserId(userId); e.setRoleName(roleName); return e; } }
