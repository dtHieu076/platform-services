package com.reportplatform.core.consumer.application.usecase;

import com.reportplatform.core.consumer.application.command.RotateConsumerApiKeyCommand;
import com.reportplatform.core.consumer.application.port.in.RotateConsumerApiKeyUseCase;
import com.reportplatform.core.consumer.application.port.out.ApiKeyGenerator;
import com.reportplatform.core.consumer.application.port.out.ApiKeyHasher;
import com.reportplatform.core.consumer.application.port.out.ConsumerEventPublisher;
import com.reportplatform.core.consumer.application.port.out.ConsumerRepository;
import com.reportplatform.core.consumer.application.view.ConsumerRegisteredView;
import com.reportplatform.core.consumer.domain.exception.ConsumerNotFoundException;
import com.reportplatform.core.consumer.domain.model.Consumer;
import com.reportplatform.core.consumer.domain.model.ConsumerId;
import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;

import java.util.Objects;

public final class RotateConsumerApiKeyUseCaseImpl implements RotateConsumerApiKeyUseCase {

    private final ConsumerRepository repository;
    private final ConsumerEventPublisher publisher;
    private final ApiKeyGenerator keyGenerator;
    private final ApiKeyHasher keyHasher;

    public RotateConsumerApiKeyUseCaseImpl(ConsumerRepository r, ConsumerEventPublisher p,
                                           ApiKeyGenerator kg, ApiKeyHasher kh) {
        this.repository = Objects.requireNonNull(r);
        this.publisher = Objects.requireNonNull(p);
        this.keyGenerator = Objects.requireNonNull(kg);
        this.keyHasher = Objects.requireNonNull(kh);
    }

    @Override
    public ConsumerRegisteredView execute(RotateConsumerApiKeyCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ConsumerId id = ConsumerId.of(cmd.consumerId());
        Consumer c = repository.findById(id).orElseThrow(() -> new ConsumerNotFoundException(id));
        ApiKeyGenerator.GeneratedApiKey g = keyGenerator.generate();
        c.rotateApiKey(keyHasher.hash(g.rawKey()), ApiKeyPrefix.of(g.prefix()));
        Consumer saved = repository.save(c);
        publisher.publishAll(saved.pullDomainEvents());
        // rotate api key KHÔNG kèm rawWebhookSecret
        return new ConsumerRegisteredView(ConsumerViewFactory.of(saved), g.rawKey(), null);
    }
}
