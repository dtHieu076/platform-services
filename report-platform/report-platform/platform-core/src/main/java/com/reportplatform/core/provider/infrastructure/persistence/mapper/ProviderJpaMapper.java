package com.reportplatform.core.provider.infrastructure.persistence.mapper;

import com.reportplatform.core.provider.domain.model.ApiKeyHash;
import com.reportplatform.core.provider.domain.model.CallbackUrl;
import com.reportplatform.core.provider.domain.model.Provider;
import com.reportplatform.core.provider.domain.model.ProviderCode;
import com.reportplatform.core.provider.domain.model.ProviderId;
import com.reportplatform.core.provider.domain.model.ProviderStatus;
import com.reportplatform.core.provider.domain.model.RetryBackoffStrategy;
import com.reportplatform.core.provider.domain.model.RetryPolicy;
import com.reportplatform.core.provider.infrastructure.persistence.entity.ProviderJpaEntity;
import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;
import com.reportplatform.core.shared.domain.vo.TenantId;

public final class ProviderJpaMapper {
    private ProviderJpaMapper() {}

    public static ProviderJpaEntity toJpa(Provider p) {
        ProviderJpaEntity e = new ProviderJpaEntity();
        e.setId(p.id().value());
        e.setTenantId(p.tenantId().value());
        e.setProviderCode(p.providerCode().value());
        e.setName(p.name());
        e.setDescription(p.description());
        e.setApiKeyHash(p.apiKeyHash().value());
        e.setApiKeyPrefix(p.apiKeyPrefix().value());
        RetryPolicy rp = p.retryPolicy();
        e.setRetryStrategy(rp.strategy().name());
        e.setRetryMaxAttempts(rp.maxAttempts());
        e.setRetryInitialDelayMs(rp.initialDelayMs());
        e.setRetryMaxDelayMs(rp.maxDelayMs());
        e.setCallbackUrl(p.callbackUrl().map(CallbackUrl::value).orElse(null));
        e.setStatus(p.status().name());
        return e;
    }

    public static Provider toDomain(ProviderJpaEntity e) {
        RetryPolicy policy = new RetryPolicy(
                RetryBackoffStrategy.valueOf(e.getRetryStrategy()),
                e.getRetryMaxAttempts(),
                e.getRetryInitialDelayMs(),
                e.getRetryMaxDelayMs()
        );
        return Provider.reconstitute(
                ProviderId.of(e.getId()),
                TenantId.of(e.getTenantId()),
                ProviderCode.of(e.getProviderCode()),
                e.getName(), e.getDescription(),
                ApiKeyHash.of(e.getApiKeyHash()),
                ApiKeyPrefix.of(e.getApiKeyPrefix()),
                policy,
                e.getCallbackUrl() == null ? null : CallbackUrl.of(e.getCallbackUrl()),
                ProviderStatus.valueOf(e.getStatus())
        );
    }
}
