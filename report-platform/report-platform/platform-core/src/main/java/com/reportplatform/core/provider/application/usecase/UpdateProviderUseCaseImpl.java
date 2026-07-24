package com.reportplatform.core.provider.application.usecase;

import com.reportplatform.core.provider.application.command.UpdateProviderCommand;
import com.reportplatform.core.provider.application.port.in.UpdateProviderUseCase;
import com.reportplatform.core.provider.application.port.out.ProviderRepository;
import com.reportplatform.core.provider.application.view.ProviderView;
import com.reportplatform.core.provider.domain.exception.ProviderNotFoundException;
import com.reportplatform.core.provider.domain.model.CallbackUrl;
import com.reportplatform.core.provider.domain.model.Provider;
import com.reportplatform.core.provider.domain.model.ProviderId;
import com.reportplatform.core.provider.domain.model.RetryPolicy;

import java.util.Objects;

public final class UpdateProviderUseCaseImpl implements UpdateProviderUseCase {

    private final ProviderRepository repository;

    public UpdateProviderUseCaseImpl(ProviderRepository r) { this.repository = Objects.requireNonNull(r); }

    @Override
    public ProviderView execute(UpdateProviderCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ProviderId id = ProviderId.of(cmd.providerId());
        Provider p = repository.findById(id).orElseThrow(() -> new ProviderNotFoundException(id));
        RetryPolicy policy = new RetryPolicy(cmd.retryStrategy(), cmd.retryMaxAttempts(),
                cmd.retryInitialDelayMs(), cmd.retryMaxDelayMs());
        CallbackUrl url = cmd.callbackUrl() == null ? null : CallbackUrl.of(cmd.callbackUrl());
        p.updateProfile(cmd.name(), cmd.description(), policy, url);
        return ProviderViewFactory.of(repository.save(p));
    }
}
