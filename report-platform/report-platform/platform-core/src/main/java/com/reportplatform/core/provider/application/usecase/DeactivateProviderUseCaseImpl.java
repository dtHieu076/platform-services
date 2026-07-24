package com.reportplatform.core.provider.application.usecase;

import com.reportplatform.core.provider.application.command.DeactivateProviderCommand;
import com.reportplatform.core.provider.application.port.in.DeactivateProviderUseCase;
import com.reportplatform.core.provider.application.port.out.ProviderEventPublisher;
import com.reportplatform.core.provider.application.port.out.ProviderRepository;
import com.reportplatform.core.provider.application.view.ProviderView;
import com.reportplatform.core.provider.domain.exception.ProviderNotFoundException;
import com.reportplatform.core.provider.domain.model.Provider;
import com.reportplatform.core.provider.domain.model.ProviderId;

import java.util.Objects;

public final class DeactivateProviderUseCaseImpl implements DeactivateProviderUseCase {

    private final ProviderRepository repository;
    private final ProviderEventPublisher publisher;

    public DeactivateProviderUseCaseImpl(ProviderRepository r, ProviderEventPublisher p) {
        this.repository = Objects.requireNonNull(r);
        this.publisher = Objects.requireNonNull(p);
    }

    @Override
    public ProviderView execute(DeactivateProviderCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ProviderId id = ProviderId.of(cmd.providerId());
        Provider p = repository.findById(id).orElseThrow(() -> new ProviderNotFoundException(id));
        p.deactivate();
        Provider saved = repository.save(p);
        publisher.publishAll(saved.pullDomainEvents());
        return ProviderViewFactory.of(saved);
    }
}
