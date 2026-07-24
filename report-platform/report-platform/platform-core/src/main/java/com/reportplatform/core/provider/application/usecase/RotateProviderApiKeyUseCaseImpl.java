package com.reportplatform.core.provider.application.usecase;

import com.reportplatform.core.provider.application.command.RotateProviderApiKeyCommand;
import com.reportplatform.core.provider.application.port.in.RotateProviderApiKeyUseCase;
import com.reportplatform.core.provider.application.port.out.ApiKeyGenerator;
import com.reportplatform.core.provider.application.port.out.ApiKeyHasher;
import com.reportplatform.core.provider.application.port.out.ProviderEventPublisher;
import com.reportplatform.core.provider.application.port.out.ProviderRepository;
import com.reportplatform.core.provider.application.view.ProviderRegisteredView;
import com.reportplatform.core.provider.domain.exception.ProviderNotFoundException;
import com.reportplatform.core.provider.domain.model.ApiKeyHash;
import com.reportplatform.core.provider.domain.model.Provider;
import com.reportplatform.core.provider.domain.model.ProviderId;
import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;

import java.util.Objects;

public final class RotateProviderApiKeyUseCaseImpl implements RotateProviderApiKeyUseCase {

    private final ProviderRepository repository;
    private final ProviderEventPublisher publisher;
    private final ApiKeyGenerator keyGenerator;
    private final ApiKeyHasher keyHasher;

    public RotateProviderApiKeyUseCaseImpl(ProviderRepository r, ProviderEventPublisher p,
                                           ApiKeyGenerator g, ApiKeyHasher h) {
        this.repository = Objects.requireNonNull(r);
        this.publisher = Objects.requireNonNull(p);
        this.keyGenerator = Objects.requireNonNull(g);
        this.keyHasher = Objects.requireNonNull(h);
    }

    @Override
    public ProviderRegisteredView execute(RotateProviderApiKeyCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ProviderId id = ProviderId.of(cmd.providerId());
        Provider p = repository.findById(id).orElseThrow(() -> new ProviderNotFoundException(id));

        ApiKeyGenerator.GeneratedApiKey g = keyGenerator.generate();
        p.rotateApiKey(ApiKeyHash.of(keyHasher.hash(g.rawKey()).value()), ApiKeyPrefix.of(g.prefix()));
        Provider saved = repository.save(p);
        publisher.publishAll(saved.pullDomainEvents());

        return new ProviderRegisteredView(ProviderViewFactory.of(saved), g.rawKey());
    }
}
