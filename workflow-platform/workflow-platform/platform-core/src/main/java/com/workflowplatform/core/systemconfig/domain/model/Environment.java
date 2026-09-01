package com.workflowplatform.core.systemconfig.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class Environment {

    private final UUID id;
    private final String name;
    private final String displayName;
    private final String description;
    private final boolean production;
    private final Instant createdAt;
    private final Instant updatedAt;

    private Environment(
            UUID id,
            String name,
            String displayName,
            String description,
            boolean production,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.name = Objects.requireNonNull(name);
        this.displayName = Objects.requireNonNull(displayName);
        this.description = description;
        this.production = production;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Environment create(String name, String displayName, String description, boolean production) {
        return new Environment(null, name, displayName, description, production, null, null);
    }

    public static Environment reconstitute(
            UUID id,
            String name,
            String displayName,
            String description,
            boolean production,
            Instant createdAt,
            Instant updatedAt
    ) {
        return new Environment(id, name, displayName, description, production, createdAt, updatedAt);
    }

    public UUID id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String displayName() {
        return displayName;
    }

    public String description() {
        return description;
    }

    public boolean production() {
        return production;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}