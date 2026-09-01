package com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.adapter;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.SsoLoginStateRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.domain.model.SsoLoginState;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.mapper.SsoLoginStateJpaMapper;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.repository.SsoLoginStateSpringDataRepository;
import java.time.Instant;
import java.util.Optional;

public final class JpaSsoLoginStateRepositoryAdapter implements SsoLoginStateRepositoryPort {
    private final SsoLoginStateSpringDataRepository repo; private final SsoLoginStateJpaMapper mapper; public JpaSsoLoginStateRepositoryAdapter(SsoLoginStateSpringDataRepository repo, SsoLoginStateJpaMapper mapper) { this.repo=repo; this.mapper=mapper; }
    public void save(SsoLoginState state) { repo.save(mapper.toEntity(state)); } public Optional<SsoLoginState> findByState(String state) { return repo.findByState(state).map(mapper::toDomain); } public void deleteByState(String state) { repo.deleteByState(state); } public int deleteExpired(Instant now) { repo.deleteByExpiresAtBefore(now); return 0; }
}
