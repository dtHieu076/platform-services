package com.reportplatform.core.provider.application.usecase;

import com.reportplatform.core.provider.application.command.UpdateProviderCommand;
import com.reportplatform.core.provider.application.port.in.UpdateProviderUseCase;
import com.reportplatform.core.provider.application.port.out.ProviderEventPublisher;
import com.reportplatform.core.provider.application.port.out.ProviderRepository;
import com.reportplatform.core.provider.application.view.ProviderView;
import com.reportplatform.core.provider.domain.exception.ProviderNotFoundException;
import com.reportplatform.core.provider.domain.model.CallbackUrl;
import com.reportplatform.core.provider.domain.model.Provider;
import com.reportplatform.core.provider.domain.model.ProviderId;
import com.reportplatform.core.provider.domain.model.RetryPolicy;

import java.util.Objects;

/** US-11 S1: updateProfile phát ProviderProfileUpdatedEvent → audit PROVIDER_UPDATED. */
public final class UpdateProviderUseCaseImpl implements UpdateProviderUseCase {

    private final ProviderRepository repository;
    private final ProviderEventPublisher publisher;

    public UpdateProviderUseCaseImpl(ProviderRepository r, ProviderEventPublisher p) {
        this.repository = Objects.requireNonNull(r);
        this.publisher = Objects.requireNonNull(p);
    }

    @Override
    public ProviderView execute(UpdateProviderCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ProviderId id = ProviderId.of(cmd.providerId());
        Provider p = repository.findById(id).orElseThrow(() -> new ProviderNotFoundException(id));
        RetryPolicy policy = new RetryPolicy(cmd.retryStrategy(), cmd.retryMaxAttempts(),
                cmd.retryInitialDelayMs(), cmd.retryMaxDelayMs());
        CallbackUrl url = cmd.callbackUrl() == null ? null : CallbackUrl.of(cmd.callbackUrl());
        p.updateProfile(cmd.name(), cmd.description(), policy, url);
        Provider saved = repository.save(p);
        publisher.publishAll(saved.pullDomainEvents());   // audit PROVIDER_UPDATED
        return ProviderViewFactory.of(saved);
    }
}
