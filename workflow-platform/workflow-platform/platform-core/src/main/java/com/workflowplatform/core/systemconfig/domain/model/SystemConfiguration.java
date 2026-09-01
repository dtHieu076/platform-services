package com.workflowplatform.core.systemconfig.domain.model;

import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigGroup;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigKey;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigValue;
import com.workflowplatform.core.systemconfig.domain.valueobject.VersionedConfigValue;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class SystemConfiguration {
    private final UUID id;
    private final UUID environmentId;
    private final ConfigGroup group;
    private final ConfigKey key;
    private final VersionedConfigValue versionedValue;
    private final UUID updatedBy;
    private final Instant createdAt;
    private final Instant updatedAt;

    private SystemConfiguration(
            UUID id,
            UUID environmentId,
            ConfigGroup group,
            ConfigKey key,
            VersionedConfigValue versionedValue,
            UUID updatedBy,
            Instant createdAt,
            Instant updatedAt) {
        this.id = id;
        this.environmentId = environmentId;
        this.group = Objects.requireNonNull(group, "group");
        this.key = Objects.requireNonNull(key, "key");
        this.versionedValue = Objects.requireNonNull(versionedValue, "versionedValue");
        this.updatedBy = updatedBy;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static SystemConfiguration createEmpty(
            UUID environmentId,
            ConfigGroup group,
            ConfigKey key) {
        return new SystemConfiguration(
                null, environmentId, group, key,
                VersionedConfigValue.empty(), null, null, null);
    }

    public static SystemConfiguration reconstitute(
            UUID id,
            UUID environmentId,
            ConfigGroup group,
            ConfigKey key,
            VersionedConfigValue versionedValue,
            UUID updatedBy,
            Instant createdAt,
            Instant updatedAt) {
        return new SystemConfiguration(
                id, environmentId, group, key, versionedValue,
                updatedBy, createdAt, updatedAt);
    }

    public SystemConfiguration changeValue(
            ConfigValue nextValue,
            boolean secret,
            UUID actorId,
            Instant changedAt) {
        return new SystemConfiguration(
                id, environmentId, group, key,
                versionedValue.changeTo(nextValue, secret),
                actorId, createdAt, changedAt);
    }

    public UUID id() { return id; }
    public UUID environmentId() { return environmentId; }
    public ConfigGroup group() { return group; }
    public ConfigKey key() { return key; }
    public VersionedConfigValue versionedValue() { return versionedValue; }
    public UUID updatedBy() { return updatedBy; }
    public Instant createdAt() { return createdAt; }
    public Instant updatedAt() { return updatedAt; }
}
