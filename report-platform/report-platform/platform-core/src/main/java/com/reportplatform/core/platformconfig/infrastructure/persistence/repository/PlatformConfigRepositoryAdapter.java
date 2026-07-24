package com.reportplatform.core.platformconfig.infrastructure.persistence.repository;

import com.reportplatform.core.platformconfig.application.port.out.PlatformConfigRepository;
import com.reportplatform.core.platformconfig.domain.model.ConfigKey;
import com.reportplatform.core.platformconfig.domain.model.PlatformConfig;
import com.reportplatform.core.platformconfig.infrastructure.persistence.mapper.PlatformConfigJpaMapper;

import java.util.Objects;
import java.util.Optional;

public final class PlatformConfigRepositoryAdapter implements PlatformConfigRepository {

    private final PlatformConfigSpringDataRepository springData;

    public PlatformConfigRepositoryAdapter(PlatformConfigSpringDataRepository sd) {
        this.springData = Objects.requireNonNull(sd);
    }

    @Override public Optional<PlatformConfig> findByKey(ConfigKey key) {
        return springData.findByConfigKey(key.value()).map(PlatformConfigJpaMapper::toDomain);
    }
    @Override public boolean existsByKey(ConfigKey key) {
        return springData.existsByConfigKey(key.value());
    }
    @Override public PlatformConfig save(PlatformConfig c) {
        return PlatformConfigJpaMapper.toDomain(springData.save(PlatformConfigJpaMapper.toJpa(c)));
    }
}
