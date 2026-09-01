package com.workflowplatform.core.platform.eventing.outbox.adapter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.eventing.outbox.entity.OutboxEventJpaEntity;
import com.workflowplatform.core.platform.eventing.outbox.repository.OutboxEventSpringDataRepository;
import com.workflowplatform.core.shared.application.port.out.OutboxPort;
import com.workflowplatform.core.shared.domain.event.DomainEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class JpaOutboxAdapter implements OutboxPort {
    private final OutboxEventSpringDataRepository repository;
    private final ObjectMapper objectMapper;

    public JpaOutboxAdapter(OutboxEventSpringDataRepository repository, ObjectMapper objectMapper) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    }

    @Override
    public void append(DomainEvent event) {
        repository.save(toEntity(Objects.requireNonNull(event, "event")));
    }

    @Override
    public void appendAll(List<? extends DomainEvent> events) {
        Objects.requireNonNull(events, "events");
        List<OutboxEventJpaEntity> rows = new ArrayList<>(events.size());
        for (DomainEvent event : events) {
            rows.add(toEntity(Objects.requireNonNull(event, "event")));
        }
        repository.saveAll(rows);
    }

    private OutboxEventJpaEntity toEntity(DomainEvent event) {
        try {
            return new OutboxEventJpaEntity(
                    event.eventId().value(),
                    event.getClass().getName(),
                    event.metadata().sourceModule(),
                    event.occurredAt(),
                    objectMapper.writeValueAsString(event),
                    event.occurredAt());
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Cannot serialize domain event " + event.getClass().getName(), exception);
        }
    }
}
