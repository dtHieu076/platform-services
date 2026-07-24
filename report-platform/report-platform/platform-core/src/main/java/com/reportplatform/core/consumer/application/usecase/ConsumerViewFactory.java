package com.reportplatform.core.consumer.application.usecase;

import com.reportplatform.core.consumer.application.view.ConsumerView;
import com.reportplatform.core.consumer.domain.model.Consumer;
import com.reportplatform.core.consumer.domain.model.WebhookUrl;

final class ConsumerViewFactory {
    private ConsumerViewFactory() {}

    static ConsumerView of(Consumer c) {
        return new ConsumerView(
                c.id().value(), c.tenantId().value(), c.consumerCode().value(),
                c.name(), c.description(),
                c.apiKeyPrefix().value(),
                c.webhookUrl().map(WebhookUrl::value).orElse(null),
                c.webhookSecretHash().isPresent(),
                c.status(),
                null, null
        );
    }
}
