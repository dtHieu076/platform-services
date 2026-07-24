package com.reportplatform.core.provider.infrastructure.persistence.repository;

import com.reportplatform.core.provider.application.port.out.ProviderRepository;
import com.reportplatform.core.provider.domain.model.Provider;
import com.reportplatform.core.provider.domain.model.ProviderCode;
import com.reportplatform.core.provider.domain.model.ProviderId;
import com.reportplatform.core.provider.infrastructure.persistence.mapper.ProviderJpaMapper;
import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.util.Objects;
import java.util.Optional;

public final class ProviderRepositoryAdapter implements ProviderRepository {

    private final ProviderSpringDataRepository springData;

    public ProviderRepositoryAdapter(ProviderSpringDataRepository sd) {
        this.springData = Objects.requireNonNull(sd);
    }

    @Override public Optional<Provider> findById(ProviderId id) {
        return springData.findById(id.value()).map(ProviderJpaMapper::toDomain);
    }
    @Override public Optional<Provider> findByApiKeyPrefix(ApiKeyPrefix prefix) {
        return springData.findByApiKeyPrefix(prefix.value()).map(ProviderJpaMapper::toDomain);
    }
    @Override public boolean existsByTenantAndCode(TenantId tid, ProviderCode c) {
        return springData.existsByTenantIdAndProviderCode(tid.value(), c.value());
    }
    @Override public Provider save(Provider p) {
        return ProviderJpaMapper.toDomain(springData.save(ProviderJpaMapper.toJpa(p)));
    }
}
