package com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.adapter;

import com.workflowplatform.core.identityaccess.authentication.application.mapper.SsoConfigurationViewMapper;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.SsoConfigurationRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.view.SsoConfigurationView;
import com.workflowplatform.core.identityaccess.authentication.domain.model.SsoConfiguration;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.mapper.SsoConfigurationJpaMapper;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.repository.SsoConfigurationSpringDataRepository;
import java.util.Optional;

public final class JpaSsoConfigurationRepositoryAdapter implements SsoConfigurationRepositoryPort {
    private final SsoConfigurationSpringDataRepository repo; private final SsoConfigurationJpaMapper mapper; private final SsoConfigurationViewMapper viewMapper;
    public JpaSsoConfigurationRepositoryAdapter(SsoConfigurationSpringDataRepository repo, SsoConfigurationJpaMapper mapper, SsoConfigurationViewMapper viewMapper) { this.repo=repo; this.mapper=mapper; this.viewMapper=viewMapper; }
    public Optional<SsoConfiguration> findCurrent() { return repo.findFirstByOrderByUpdatedAtDesc().map(mapper::toDomain); }
    public SsoConfiguration save(SsoConfiguration configuration) { return mapper.toDomain(repo.save(mapper.toEntity(configuration))); }
    public SsoConfigurationView view() { return findCurrent().map(viewMapper::toView).orElse(new SsoConfigurationView(false,false,"oidc",null,null)); }
}
