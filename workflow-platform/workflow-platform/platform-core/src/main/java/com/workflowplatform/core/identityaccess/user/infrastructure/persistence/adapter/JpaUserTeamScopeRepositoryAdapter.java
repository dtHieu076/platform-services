package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.adapter;

import com.workflowplatform.core.identityaccess.user.application.port.out.UserTeamScopeRepositoryPort;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.mapper.UserTeamScopeJpaMapper;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.repository.UserTeamScopeSpringDataRepository;
import java.util.*;

public final class JpaUserTeamScopeRepositoryAdapter implements UserTeamScopeRepositoryPort { private final UserTeamScopeSpringDataRepository repo; private final UserTeamScopeJpaMapper mapper; public JpaUserTeamScopeRepositoryAdapter(UserTeamScopeSpringDataRepository repo, UserTeamScopeJpaMapper mapper) { this.repo=repo; this.mapper=mapper; } public Set<UUID> findTeamIdsByUserId(UUID userId) { return repo.findTeamIdsByUserId(userId); } public void replaceTeamScopes(UUID userId, Set<UUID> teamIds) { repo.deleteByUserId(userId); teamIds.forEach(t -> repo.save(mapper.toEntity(userId, t))); } }
