package com.reportplatform.core.platformconfig.domain.event;

import com.reportplatform.core.platformconfig.domain.model.ConfigKey;
import com.reportplatform.core.platformconfig.domain.model.ConfigValue;
import com.reportplatform.core.shared.domain.DomainEvent;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record PlatformConfigChangedEvent(
        UUID eventId, Instant occurredAt,
        ConfigKey key, ConfigValue oldValue, ConfigValue newValue
) implements DomainEvent {
    public PlatformConfigChangedEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(key); Objects.requireNonNull(newValue);
        // oldValue nullable (khi tạo mới)
    }
    public static PlatformConfigChangedEvent of(ConfigKey key, ConfigValue oldVal, ConfigValue newVal) {
        return new PlatformConfigChangedEvent(UUID.randomUUID(), Instant.now(), key, oldVal, newVal);
    }
}
