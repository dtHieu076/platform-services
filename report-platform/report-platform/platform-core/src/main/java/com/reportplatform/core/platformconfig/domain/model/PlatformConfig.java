package com.reportplatform.core.platformconfig.domain.model;

import com.reportplatform.core.platformconfig.domain.event.PlatformConfigChangedEvent;
import com.reportplatform.core.shared.domain.AggregateRoot;

import java.util.Objects;
import java.util.UUID;

/**
 * Aggregate Root — 1 config entry key-value.
 * Rất đơn giản: mọi update là set-value (không có state machine).
 */
public final class PlatformConfig extends AggregateRoot {

    private final UUID id;
    private final ConfigKey key;
    private ConfigValue value;
    private String description;

    private PlatformConfig(UUID id, ConfigKey key, ConfigValue value, String description) {
        this.id = Objects.requireNonNull(id, "id");
        this.key = Objects.requireNonNull(key, "key");
        this.value = Objects.requireNonNull(value, "value");
        this.description = description;
    }

    public static PlatformConfig create(ConfigKey key, ConfigValue value, String description) {
        PlatformConfig c = new PlatformConfig(UUID.randomUUID(), key, value, description);
        c.registerEvent(PlatformConfigChangedEvent.of(key, null, value));
        return c;
    }

    public static PlatformConfig reconstitute(UUID id, ConfigKey key, ConfigValue value, String description) {
        return new PlatformConfig(id, key, value, description);
    }

    public void changeValue(ConfigValue newValue) {
        Objects.requireNonNull(newValue, "newValue");
        ConfigValue old = this.value;
        this.value = newValue;
        registerEvent(PlatformConfigChangedEvent.of(this.key, old, newValue));
    }

    public void updateDescription(String newDescription) {
        this.description = newDescription;
    }

    public UUID id() { return id; }
    public ConfigKey key() { return key; }
    public ConfigValue value() { return value; }
    public String description() { return description; }
}
