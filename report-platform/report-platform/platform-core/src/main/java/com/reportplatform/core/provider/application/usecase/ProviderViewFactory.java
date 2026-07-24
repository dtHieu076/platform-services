package com.reportplatform.core.provider.application.usecase;

import com.reportplatform.core.provider.application.view.ProviderView;
import com.reportplatform.core.provider.domain.model.CallbackUrl;
import com.reportplatform.core.provider.domain.model.Provider;
import com.reportplatform.core.provider.domain.model.RetryPolicy;

final class ProviderViewFactory {
    private ProviderViewFactory() {}

    static ProviderView of(Provider p) {
        RetryPolicy rp = p.retryPolicy();
        return new ProviderView(
                p.id().value(), p.tenantId().value(), p.providerCode().value(),
                p.name(), p.description(), p.apiKeyPrefix().value(),
                rp.strategy(), rp.maxAttempts(), rp.initialDelayMs(), rp.maxDelayMs(),
                p.callbackUrl().map(CallbackUrl::value).orElse(null),
                p.status(),
                null, null
        );
    }
}
