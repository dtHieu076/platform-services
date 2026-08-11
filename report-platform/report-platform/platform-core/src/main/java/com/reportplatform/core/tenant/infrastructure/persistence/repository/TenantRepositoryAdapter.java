// platform-core/src/main/java/com/reportplatform/core/tenant/infrastructure/persistence/repository/TenantRepositoryAdapter.java
package com.reportplatform.core.tenant.infrastructure.persistence.repository;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.tenant.application.port.out.TenantRepository;
import com.reportplatform.core.tenant.domain.exception.DuplicateTenantCodeException;
import com.reportplatform.core.tenant.domain.exception.TenantConcurrentModificationException;
import com.reportplatform.core.tenant.domain.model.Tenant;
import com.reportplatform.core.tenant.domain.model.TenantCode;
import com.reportplatform.core.tenant.infrastructure.persistence.entity.TenantJpaEntity;
import com.reportplatform.core.tenant.infrastructure.persistence.mapper.TenantJpaMapper;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;

import java.util.Objects;
import java.util.Optional;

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
        Optional<TenantJpaEntity> existing = springData.findById(tenant.id().value());

        if (existing.isPresent()) {
            // UPDATE: chép state lên entity MANAGED (giữ version từ DB) → @Version bắt
            // xung đột 2 Admin đồng thời: UPDATE ... WHERE version=? (US-05 concurrency).
            TenantJpaEntity managed = existing.get();
            TenantJpaMapper.applyMutableState(managed, tenant);
            try {
                TenantJpaEntity saved = springData.saveAndFlush(managed);
                return TenantJpaMapper.toDomain(saved);
            } catch (OptimisticLockingFailureException ex) {
                throw new TenantConcurrentModificationException(tenant.id());
            }
        }

        // INSERT: tenant mới (US-04)
        try {
            TenantJpaEntity saved = springData.saveAndFlush(TenantJpaMapper.toJpa(tenant));
            return TenantJpaMapper.toDomain(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateTenantCodeException(tenant.tenantCode());
        }
    }
}
