package com.reportplatform.core.shared.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * Marker interface cho mọi Domain Event.
 *
 * <p>Ràng buộc §6 R13: payload của DomainEvent BẮT BUỘC là VO/primitive.
 * CẤM chứa Aggregate, Entity, JpaEntity, DTO.
 */
public interface DomainEvent {

    /** ID duy nhất của event, dùng cho idempotency ở tầng consumer. */
    UUID eventId();

    /** Thời điểm event phát sinh (UTC). */
    Instant occurredAt();
}
