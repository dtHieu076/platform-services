package com.reportplatform.core.provider.infrastructure.dependency;

import com.reportplatform.core.provider.application.command.DeactivateProviderCommand;
import com.reportplatform.core.provider.application.port.in.DeactivateProviderUseCase;
import com.reportplatform.core.provider.domain.model.ProviderStatus;
import com.reportplatform.core.provider.infrastructure.persistence.entity.ProviderJpaEntity;
import com.reportplatform.core.provider.infrastructure.persistence.repository.ProviderSpringDataRepository;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.tenant.application.port.out.TenantDependencyContributor;
import com.reportplatform.core.tenant.application.port.out.TenantDependencySnapshot;

import java.util.List;
import java.util.Objects;

public final class ProviderTenantDependencyContributor implements TenantDependencyContributor {

    private static final String TYPE = "PROVIDER";

    private final ProviderSpringDataRepository springData;
    private final DeactivateProviderUseCase deactivateProviderUseCase;

    public ProviderTenantDependencyContributor(ProviderSpringDataRepository springData,
                                               DeactivateProviderUseCase deactivateProviderUseCase) {
        this.springData = Objects.requireNonNull(springData, "springData");
        this.deactivateProviderUseCase = Objects.requireNonNull(deactivateProviderUseCase, "deactivateProviderUseCase");
    }

    @Override
    public TenantDependencySnapshot describe(TenantId tenantId) {
        long active = springData.countByTenantIdAndStatus(tenantId.value(), ProviderStatus.ACTIVE.name());
        return new TenantDependencySnapshot(TYPE, active);
    }

    @Override
    public int deactivateActiveFor(TenantId tenantId) {
        List<ProviderJpaEntity> actives =
                springData.findByTenantIdAndStatus(tenantId.value(), ProviderStatus.ACTIVE.name());
        actives.forEach(e ->
                deactivateProviderUseCase.execute(new DeactivateProviderCommand(e.getId())));
        return actives.size();
    }
}