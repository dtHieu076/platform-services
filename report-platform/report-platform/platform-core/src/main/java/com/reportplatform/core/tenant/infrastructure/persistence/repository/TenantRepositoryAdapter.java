package com.reportplatform.core.tenant.infrastructure.persistence.repository;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.tenant.application.port.out.TenantRepository;
import com.reportplatform.core.tenant.domain.model.Tenant;
import com.reportplatform.core.tenant.domain.model.TenantCode;
import com.reportplatform.core.tenant.infrastructure.persistence.entity.TenantJpaEntity;
import com.reportplatform.core.tenant.infrastructure.persistence.mapper.TenantJpaMapper;

import java.util.Objects;
import java.util.Optional;

/**
 * §6 R9: Adapter implements Port. Wired qua wiring/TenantAdapterConfig.
 * KHÔNG có annotation @Repository — @Bean khai báo tường minh.
 */
public final class TenantRepositoryAdapter implements TenantRepository {

    private final TenantSpringDataRepository springData;

    public TenantRepositoryAdapter(TenantSpringDataRepository springData) {
        this.springData = Objects.requireNonNull(springData, "springData");
    }

    @Override
    public Optional<Tenant> findById(TenantId id) {
        return springData.findById(id.value()).map(TenantJpaMapper::toDomain);
    }

    @Override
    public Optional<Tenant> findByCode(TenantCode code) {
        return springData.findByTenantCode(code.value()).map(TenantJpaMapper::toDomain);
    }

    @Override
    public boolean existsByCode(TenantCode code) {
        return springData.existsByTenantCode(code.value());
    }

    @Override
    public Tenant save(Tenant tenant) {
        TenantJpaEntity toSave = TenantJpaMapper.toJpa(tenant);
        TenantJpaEntity saved = springData.save(toSave);
        return TenantJpaMapper.toDomain(saved);
    }
}
