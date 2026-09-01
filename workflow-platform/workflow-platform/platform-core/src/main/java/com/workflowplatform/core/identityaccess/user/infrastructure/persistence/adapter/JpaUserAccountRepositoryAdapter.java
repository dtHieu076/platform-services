package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.adapter;

import com.workflowplatform.core.identityaccess.user.application.port.out.UserAccountRepositoryPort;
import com.workflowplatform.core.identityaccess.user.domain.model.UserAccount;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.mapper.UserJpaMapper;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.repository.UserSpringDataRepository;
import java.util.*;

public final class JpaUserAccountRepositoryAdapter implements UserAccountRepositoryPort { private final UserSpringDataRepository repo; private final UserJpaMapper mapper; public JpaUserAccountRepositoryAdapter(UserSpringDataRepository repo, UserJpaMapper mapper) { this.repo=repo; this.mapper=mapper; } public boolean existsByEmail(String email) { return repo.existsByEmail(email); } public Optional<UserAccount> findById(UUID userId) { return repo.findById(userId).map(mapper::toDomain); } public Optional<UserAccount> findByEmail(String email) { return repo.findByEmail(email).map(mapper::toDomain); } public UserAccount save(UserAccount user) { return mapper.toDomain(repo.save(mapper.toEntity(user))); } }
