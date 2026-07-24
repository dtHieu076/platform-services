package com.reportplatform.core.provider.interfaces.rest.mapper;

import com.reportplatform.core.provider.application.command.RegisterProviderCommand;
import com.reportplatform.core.provider.application.command.UpdateProviderCommand;
import com.reportplatform.core.provider.application.view.ProviderRegisteredView;
import com.reportplatform.core.provider.application.view.ProviderSummaryView;
import com.reportplatform.core.provider.application.view.ProviderView;
import com.reportplatform.core.provider.interfaces.rest.dto.request.RegisterProviderRequest;
import com.reportplatform.core.provider.interfaces.rest.dto.request.UpdateProviderRequest;
import com.reportplatform.core.provider.interfaces.rest.dto.response.ProviderRegisteredResponse;
import com.reportplatform.core.provider.interfaces.rest.dto.response.ProviderResponse;
import com.reportplatform.core.provider.interfaces.rest.dto.response.ProviderSummaryResponse;

import java.util.UUID;

public final class ProviderRestMapper {
    private ProviderRestMapper() {}

    public static RegisterProviderCommand toCommand(RegisterProviderRequest r) {
        return new RegisterProviderCommand(
                r.tenantId(), r.providerCode(), r.name(), r.description(),
                r.retryStrategy(), r.retryMaxAttempts(), r.retryInitialDelayMs(), r.retryMaxDelayMs(),
                r.callbackUrl()
        );
    }

    public static UpdateProviderCommand toCommand(UUID providerId, UpdateProviderRequest r) {
        return new UpdateProviderCommand(
                providerId, r.name(), r.description(),
                r.retryStrategy(), r.retryMaxAttempts(), r.retryInitialDelayMs(), r.retryMaxDelayMs(),
                r.callbackUrl()
        );
    }

    public static ProviderResponse toResponse(ProviderView v) {
        return new ProviderResponse(
                v.id(), v.tenantId(), v.providerCode(), v.name(), v.description(),
                v.apiKeyPrefix(),
                v.retryStrategy(), v.retryMaxAttempts(),
                v.retryInitialDelayMs(), v.retryMaxDelayMs(),
                v.callbackUrl(), v.status(),
                v.createdAt(), v.updatedAt()
        );
    }

    public static ProviderSummaryResponse toResponse(ProviderSummaryView v) {
        return new ProviderSummaryResponse(v.id(), v.tenantId(), v.providerCode(), v.name(),
                v.apiKeyPrefix(), v.status(), v.createdAt());
    }

    public static ProviderRegisteredResponse toResponse(ProviderRegisteredView v) {
        return new ProviderRegisteredResponse(toResponse(v.provider()), v.rawApiKey());
    }
}
