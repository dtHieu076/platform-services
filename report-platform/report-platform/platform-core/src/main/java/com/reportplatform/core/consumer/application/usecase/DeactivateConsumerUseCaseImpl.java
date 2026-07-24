package com.reportplatform.core.consumer.application.usecase;

import com.reportplatform.core.consumer.application.command.DeactivateConsumerCommand;
import com.reportplatform.core.consumer.application.port.in.DeactivateConsumerUseCase;
import com.reportplatform.core.consumer.application.port.out.ConsumerEventPublisher;
import com.reportplatform.core.consumer.application.port.out.ConsumerRepository;
import com.reportplatform.core.consumer.application.view.ConsumerView;
import com.reportplatform.core.consumer.domain.exception.ConsumerNotFoundException;
import com.reportplatform.core.consumer.domain.model.Consumer;
import com.reportplatform.core.consumer.domain.model.ConsumerId;

import java.util.Objects;

public final class DeactivateConsumerUseCaseImpl implements DeactivateConsumerUseCase {

    private final ConsumerRepository repository;
    private final ConsumerEventPublisher publisher;

    public DeactivateConsumerUseCaseImpl(ConsumerRepository r, ConsumerEventPublisher p) {
        this.repository = Objects.requireNonNull(r);
        this.publisher = Objects.requireNonNull(p);
    }

    @Override
    public ConsumerView execute(DeactivateConsumerCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ConsumerId id = ConsumerId.of(cmd.consumerId());
        Consumer c = repository.findById(id).orElseThrow(() -> new ConsumerNotFoundException(id));
        c.deactivate();
        Consumer saved = repository.save(c);
        publisher.publishAll(saved.pullDomainEvents());
        return ConsumerViewFactory.of(saved);
    }
}
