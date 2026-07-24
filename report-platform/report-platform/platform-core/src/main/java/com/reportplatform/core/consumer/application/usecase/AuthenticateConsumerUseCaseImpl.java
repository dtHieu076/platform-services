package com.reportplatform.core.consumer.application.usecase;

import com.reportplatform.core.consumer.application.command.AuthenticateConsumerCommand;
import com.reportplatform.core.consumer.application.port.in.AuthenticateConsumerUseCase;
import com.reportplatform.core.consumer.application.port.out.ApiKeyHasher;
import com.reportplatform.core.consumer.application.port.out.ConsumerRepository;
import com.reportplatform.core.consumer.application.view.AuthenticatedConsumerView;
import com.reportplatform.core.consumer.domain.exception.InvalidConsumerApiKeyException;
import com.reportplatform.core.consumer.domain.model.Consumer;
import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;

import java.util.Objects;

public final class AuthenticateConsumerUseCaseImpl implements AuthenticateConsumerUseCase {

    private final ConsumerRepository repository;
    private final ApiKeyHasher hasher;

    public AuthenticateConsumerUseCaseImpl(ConsumerRepository r, ApiKeyHasher h) {
        this.repository = Objects.requireNonNull(r);
        this.hasher = Objects.requireNonNull(h);
    }

    @Override
    public AuthenticatedConsumerView execute(AuthenticateConsumerCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        String rawKey = cmd.rawApiKey();
        if (rawKey == null || rawKey.length() < 13) throw new InvalidConsumerApiKeyException();
        ApiKeyPrefix prefix;
        try { prefix = ApiKeyPrefix.fromRawKey(rawKey); }
        catch (RuntimeException e) { throw new InvalidConsumerApiKeyException(); }
        Consumer c = repository.findByApiKeyPrefix(prefix)
                .orElseThrow(InvalidConsumerApiKeyException::new);
        if (!c.status().canAuthenticate()) throw new InvalidConsumerApiKeyException();
        if (!hasher.matches(rawKey, c.apiKeyHash())) throw new InvalidConsumerApiKeyException();
        return new AuthenticatedConsumerView(c.id().value(), c.tenantId().value(),
                c.consumerCode().value());
    }
}
