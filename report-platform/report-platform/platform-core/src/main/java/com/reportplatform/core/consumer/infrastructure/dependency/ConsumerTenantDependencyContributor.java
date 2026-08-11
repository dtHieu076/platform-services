package com.reportplatform.core.consumer.infrastructure.dependency;

import com.reportplatform.core.consumer.application.command.DeactivateConsumerCommand;
import com.reportplatform.core.consumer.application.port.in.DeactivateConsumerUseCase;
import com.reportplatform.core.consumer.domain.model.ConsumerStatus;
import com.reportplatform.core.consumer.infrastructure.persistence.entity.ConsumerJpaEntity;
import com.reportplatform.core.consumer.infrastructure.persistence.repository.ConsumerSpringDataRepository;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.tenant.application.port.out.TenantDependencyContributor;
import com.reportplatform.core.tenant.application.port.out.TenantDependencySnapshot;

import java.util.List;
import java.util.Objects;

/**
 * Adapter (consumer.infrastructure) implement port của tenant.
 * describe: đếm consumer ACTIVE của tenant (S4).
 * deactivateActiveFor: cascade qua DeactivateConsumerUseCase để phát event + audit (S5).
 */
public final class ConsumerTenantDependencyContributor implements TenantDependencyContributor {

    private static final String TYPE = "CONSUMER";

    private final ConsumerSpringDataRepository springData;
    private final DeactivateConsumerUseCase deactivateConsumerUseCase;

    public ConsumerTenantDependencyContributor(ConsumerSpringDataRepository springData,
                                               DeactivateConsumerUseCase deactivateConsumerUseCase) {
        this.springData = Objects.requireNonNull(springData, "springData");
        this.deactivateConsumerUseCase = Objects.requireNonNull(deactivateConsumerUseCase, "deactivateConsumerUseCase");
    }

    @Override
    public TenantDependencySnapshot describe(TenantId tenantId) {
        long active = springData.countByTenantIdAndStatus(tenantId.value(), ConsumerStatus.ACTIVE.name());
        return new TenantDependencySnapshot(TYPE, active);
    }

    @Override
    public int deactivateActiveFor(TenantId tenantId) {
        List<ConsumerJpaEntity> actives =
                springData.findByTenantIdAndStatus(tenantId.value(), ConsumerStatus.ACTIVE.name());
        actives.forEach(e ->
                deactivateConsumerUseCase.execute(new DeactivateConsumerCommand(e.getId())));
        return actives.size();
    }
}