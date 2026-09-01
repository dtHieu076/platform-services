package com.workflowplatform.core.platform.eventing.outbox.relay;

import com.workflowplatform.core.platform.eventing.outbox.entity.OutboxStatus;
import com.workflowplatform.core.platform.eventing.outbox.repository.OutboxEventSpringDataRepository;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import com.workflowplatform.core.shared.application.port.out.EventPublisher;
import com.workflowplatform.core.shared.application.port.out.UnitOfWorkPort;

import java.util.Objects;
import org.springframework.data.domain.PageRequest;

/** Relays pending outbox rows with at-least-once delivery semantics. */
public final class OutboxRelay {
    private final OutboxEventSpringDataRepository repository;
    private final OutboxEventDeserializer deserializer;
    private final EventPublisher publisher;
    private final UnitOfWorkPort unitOfWork;
    private final ClockPort clock;
    private final int batchSize;
    private final int maxAttempts;

    public OutboxRelay(
            OutboxEventSpringDataRepository repository,
            OutboxEventDeserializer deserializer,
            EventPublisher publisher,
            UnitOfWorkPort unitOfWork,
            ClockPort clock,
            int batchSize,
            int maxAttempts) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.deserializer = Objects.requireNonNull(deserializer, "deserializer");
        this.publisher = Objects.requireNonNull(publisher, "publisher");
        this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
        this.clock = Objects.requireNonNull(clock, "clock");
        if (batchSize < 1) {
            throw new IllegalArgumentException("batchSize must be positive");
        }
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be positive");
        }
        this.batchSize = batchSize;
        this.maxAttempts = maxAttempts;
    }

    public int relayPending() {
        return unitOfWork.execute(() -> {
            var batch = repository.findByStatusOrderByOccurredAtAscEventIdAsc(
                    OutboxStatus.PENDING,
                    PageRequest.of(0, batchSize));
            int published = 0;
            for (var row : batch) {
                try {
                    publisher.publish(deserializer.deserialize(row.getEventType(), row.getPayload()));
                    row.markPublished(clock.now());
                    published++;
                } catch (RuntimeException exception) {
                    row.markFailed(message(exception), maxAttempts);
                }
            }
            repository.saveAll(batch);
            return published;
        });
    }

    private String message(RuntimeException exception) {
        String value = exception.getMessage();
        return value == null ? exception.getClass().getName() : value;
    }
}
