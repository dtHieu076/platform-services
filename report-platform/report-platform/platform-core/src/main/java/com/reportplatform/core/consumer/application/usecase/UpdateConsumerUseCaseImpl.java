package com.reportplatform.core.consumer.application.usecase;

import com.reportplatform.core.consumer.application.command.UpdateConsumerCommand;
import com.reportplatform.core.consumer.application.port.in.UpdateConsumerUseCase;
import com.reportplatform.core.consumer.application.port.out.ConsumerEventPublisher;
import com.reportplatform.core.consumer.application.port.out.ConsumerRepository;
import com.reportplatform.core.consumer.application.port.out.WebhookSecretGenerator;
import com.reportplatform.core.consumer.application.view.ConsumerView;
import com.reportplatform.core.consumer.domain.exception.ConsumerNotFoundException;
import com.reportplatform.core.consumer.domain.model.Consumer;
import com.reportplatform.core.consumer.domain.model.ConsumerId;
import com.reportplatform.core.consumer.domain.model.WebhookSecretHash;
import com.reportplatform.core.consumer.domain.model.WebhookUrl;

import java.util.Objects;

/**
 * US-08 S1. updateProfile phát ConsumerProfileUpdatedEvent → audit CONSUMER_UPDATED.
 * Version này KHÔNG trả rawSecret khi update — client gọi rotate riêng nếu cần.
 */
public final class UpdateConsumerUseCaseImpl implements UpdateConsumerUseCase {

    private final ConsumerRepository repository;
    private final WebhookSecretGenerator secretGenerator;
    private final ConsumerEventPublisher publisher;

    public UpdateConsumerUseCaseImpl(ConsumerRepository r, WebhookSecretGenerator sg,
                                     ConsumerEventPublisher p) {
        this.repository = Objects.requireNonNull(r);
        this.secretGenerator = Objects.requireNonNull(sg);
        this.publisher = Objects.requireNonNull(p);
    }

    @Override
    public ConsumerView execute(UpdateConsumerCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ConsumerId id = ConsumerId.of(cmd.consumerId());
        Consumer c = repository.findById(id).orElseThrow(() -> new ConsumerNotFoundException(id));

        WebhookUrl newUrl = cmd.webhookUrl() == null ? null : WebhookUrl.of(cmd.webhookUrl());
        WebhookSecretHash newHash = null;
        if (newUrl != null && c.webhookUrl().isEmpty()) {
            newHash = secretGenerator.generate().hash();
        } else if (newUrl != null && c.webhookUrl().isPresent()) {
            newHash = c.webhookSecretHash().orElse(null);
        }
        c.updateProfile(cmd.name(), cmd.description(), newUrl, newHash);
        Consumer saved = repository.save(c);
        publisher.publishAll(saved.pullDomainEvents());   // audit CONSUMER_UPDATED (S1)
        return ConsumerViewFactory.of(saved);
    }
}
