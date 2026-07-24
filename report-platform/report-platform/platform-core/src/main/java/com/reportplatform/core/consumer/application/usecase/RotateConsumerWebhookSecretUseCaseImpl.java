package com.reportplatform.core.consumer.application.usecase;

import com.reportplatform.core.consumer.application.command.RotateConsumerWebhookSecretCommand;
import com.reportplatform.core.consumer.application.port.in.RotateConsumerWebhookSecretUseCase;
import com.reportplatform.core.consumer.application.port.out.ConsumerEventPublisher;
import com.reportplatform.core.consumer.application.port.out.ConsumerRepository;
import com.reportplatform.core.consumer.application.port.out.WebhookSecretGenerator;
import com.reportplatform.core.consumer.application.view.WebhookSecretRotatedView;
import com.reportplatform.core.consumer.domain.exception.ConsumerNotFoundException;
import com.reportplatform.core.consumer.domain.model.Consumer;
import com.reportplatform.core.consumer.domain.model.ConsumerId;

import java.util.Objects;

public final class RotateConsumerWebhookSecretUseCaseImpl implements RotateConsumerWebhookSecretUseCase {

    private final ConsumerRepository repository;
    private final ConsumerEventPublisher publisher;
    private final WebhookSecretGenerator secretGenerator;

    public RotateConsumerWebhookSecretUseCaseImpl(ConsumerRepository r, ConsumerEventPublisher p,
                                                  WebhookSecretGenerator sg) {
        this.repository = Objects.requireNonNull(r);
        this.publisher = Objects.requireNonNull(p);
        this.secretGenerator = Objects.requireNonNull(sg);
    }

    @Override
    public WebhookSecretRotatedView execute(RotateConsumerWebhookSecretCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ConsumerId id = ConsumerId.of(cmd.consumerId());
        Consumer c = repository.findById(id).orElseThrow(() -> new ConsumerNotFoundException(id));
        WebhookSecretGenerator.GeneratedSecret gs = secretGenerator.generate();
        c.rotateWebhookSecret(gs.hash());
        Consumer saved = repository.save(c);
        publisher.publishAll(saved.pullDomainEvents());
        return new WebhookSecretRotatedView(ConsumerViewFactory.of(saved), gs.rawSecret());
    }
}
