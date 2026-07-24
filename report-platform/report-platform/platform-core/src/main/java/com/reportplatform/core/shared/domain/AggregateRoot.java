package com.reportplatform.core.shared.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base class cho mọi Aggregate Root trong domain.
 *
 * <p>Chứa cơ chế thu thập DomainEvent phát sinh trong 1 transaction, để
 * application service publish sau khi save aggregate thành công.
 *
 * <p>Nguyên tắc POLICY: class này KHÔNG import Spring/JPA/Jackson.
 */
public abstract class AggregateRoot {

    private final List<DomainEvent> domainEvents = new ArrayList<>();

    protected void registerEvent(DomainEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("DomainEvent must not be null");
        }
        this.domainEvents.add(event);
    }

    /**
     * Trả về snapshot events và clear buffer. Application service gọi sau
     * khi repository.save() thành công để publish qua EventPublisher port.
     */
    public List<DomainEvent> pullDomainEvents() {
        List<DomainEvent> snapshot = List.copyOf(this.domainEvents);
        this.domainEvents.clear();
        return snapshot;
    }

    public List<DomainEvent> peekDomainEvents() {
        return Collections.unmodifiableList(this.domainEvents);
    }
}
