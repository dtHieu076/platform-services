package com.reportplatform.core.consumer.infrastructure.persistence.repository;

import com.reportplatform.core.consumer.application.port.out.ConsumerRepository;
import com.reportplatform.core.consumer.domain.model.Consumer;
import com.reportplatform.core.consumer.domain.model.ConsumerCode;
import com.reportplatform.core.consumer.domain.model.ConsumerId;
import com.reportplatform.core.consumer.infrastructure.persistence.mapper.ConsumerJpaMapper;
import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.util.Objects;
import java.util.Optional;

public final class ConsumerRepositoryAdapter implements ConsumerRepository {

    private final ConsumerSpringDataRepository springData;

    public ConsumerRepositoryAdapter(ConsumerSpringDataRepository sd) {
        this.springData = Objects.requireNonNull(sd);
    }

    @Override public Optional<Consumer> findById(ConsumerId id) {
        return springData.findById(id.value()).map(ConsumerJpaMapper::toDomain);
    }
    @Override public Optional<Consumer> findByApiKeyPrefix(ApiKeyPrefix prefix) {
        return springData.findByApiKeyPrefix(prefix.value()).map(ConsumerJpaMapper::toDomain);
    }
    @Override public boolean existsByTenantAndCode(TenantId tid, ConsumerCode c) {
        return springData.existsByTenantIdAndConsumerCode(tid.value(), c.value());
    }
    @Override public Consumer save(Consumer c) {
        return ConsumerJpaMapper.toDomain(springData.save(ConsumerJpaMapper.toJpa(c)));
    }
}
