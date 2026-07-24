package com.reportplatform.core.consumer.application.port.out;

import com.reportplatform.core.consumer.domain.model.Consumer;
import com.reportplatform.core.consumer.domain.model.ConsumerCode;
import com.reportplatform.core.consumer.domain.model.ConsumerId;
import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.util.Optional;

public interface ConsumerRepository {
    Optional<Consumer> findById(ConsumerId id);
    Optional<Consumer> findByApiKeyPrefix(ApiKeyPrefix prefix);
    boolean existsByTenantAndCode(TenantId tenantId, ConsumerCode code);
    Consumer save(Consumer consumer);
}
