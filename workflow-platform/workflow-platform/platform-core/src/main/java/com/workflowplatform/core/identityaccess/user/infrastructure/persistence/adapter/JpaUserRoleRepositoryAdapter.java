package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.adapter;

import com.workflowplatform.core.identityaccess.user.application.port.out.UserRoleRepositoryPort;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.mapper.UserRoleJpaMapper;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.repository.UserRoleSpringDataRepository;
import java.util.*;

public final class JpaUserRoleRepositoryAdapter implements UserRoleRepositoryPort { private final UserRoleSpringDataRepository repo; private final UserRoleJpaMapper mapper; public JpaUserRoleRepositoryAdapter(UserRoleSpringDataRepository repo, UserRoleJpaMapper mapper) { this.repo=repo; this.mapper=mapper; } public Set<String> findRoleNamesByUserId(UUID userId) { return repo.findRoleNamesByUserId(userId); } public void replaceRoles(UUID userId, Set<String> roles) { repo.deleteByUserId(userId); roles.forEach(r -> repo.save(mapper.toEntity(userId, r))); } public boolean hasRole(UUID userId, String roleName) { return repo.existsByUserIdAndRoleName(userId, roleName); } public long countActiveUsersWithRole(String roleName) { return repo.countActiveUsersWithRole(roleName); } }
