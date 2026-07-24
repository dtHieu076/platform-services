package com.reportplatform.core.consumer.infrastructure.persistence.mapper;

import com.reportplatform.core.consumer.domain.model.ApiKeyHash;
import com.reportplatform.core.consumer.domain.model.Consumer;
import com.reportplatform.core.consumer.domain.model.ConsumerCode;
import com.reportplatform.core.consumer.domain.model.ConsumerId;
import com.reportplatform.core.consumer.domain.model.ConsumerStatus;
import com.reportplatform.core.consumer.domain.model.WebhookSecretHash;
import com.reportplatform.core.consumer.domain.model.WebhookUrl;
import com.reportplatform.core.consumer.infrastructure.persistence.entity.ConsumerJpaEntity;
import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;
import com.reportplatform.core.shared.domain.vo.TenantId;

public final class ConsumerJpaMapper {
    private ConsumerJpaMapper() {}

    public static ConsumerJpaEntity toJpa(Consumer c) {
        ConsumerJpaEntity e = new ConsumerJpaEntity();
        e.setId(c.id().value());
        e.setTenantId(c.tenantId().value());
        e.setConsumerCode(c.consumerCode().value());
        e.setName(c.name());
        e.setDescription(c.description());
        e.setApiKeyHash(c.apiKeyHash().value());
        e.setApiKeyPrefix(c.apiKeyPrefix().value());
        e.setWebhookUrl(c.webhookUrl().map(WebhookUrl::value).orElse(null));
        e.setWebhookSecretHash(c.webhookSecretHash().map(WebhookSecretHash::value).orElse(null));
        e.setStatus(c.status().name());
        return e;
    }

    public static Consumer toDomain(ConsumerJpaEntity e) {
        return Consumer.reconstitute(
                ConsumerId.of(e.getId()),
                TenantId.of(e.getTenantId()),
                ConsumerCode.of(e.getConsumerCode()),
                e.getName(), e.getDescription(),
                ApiKeyHash.of(e.getApiKeyHash()),
                ApiKeyPrefix.of(e.getApiKeyPrefix()),
                e.getWebhookUrl() == null ? null : WebhookUrl.of(e.getWebhookUrl()),
                e.getWebhookSecretHash() == null ? null : WebhookSecretHash.of(e.getWebhookSecretHash()),
                ConsumerStatus.valueOf(e.getStatus())
        );
    }
}
