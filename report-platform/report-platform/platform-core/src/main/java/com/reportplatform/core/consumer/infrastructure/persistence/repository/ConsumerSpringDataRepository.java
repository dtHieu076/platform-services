package com.reportplatform.core.consumer.infrastructure.persistence.repository;

import com.reportplatform.core.consumer.infrastructure.persistence.entity.ConsumerJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConsumerSpringDataRepository extends JpaRepository<ConsumerJpaEntity, UUID> {
    Optional<ConsumerJpaEntity> findByApiKeyPrefix(String prefix);
    boolean existsByTenantIdAndConsumerCode(UUID tenantId, String consumerCode);

    long countByTenantIdAndStatus(UUID tenantId, String status);

    List<ConsumerJpaEntity> findByTenantIdAndStatus(UUID tenantId, String status);
}