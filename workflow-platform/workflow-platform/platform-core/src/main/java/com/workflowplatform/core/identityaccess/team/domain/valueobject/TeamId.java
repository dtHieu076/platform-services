package com.workflowplatform.core.identityaccess.team.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record TeamId(UUID value) {
    public TeamId {
        Objects.requireNonNull(value, "teamId must not be null");
    }

    public static TeamId of(UUID value) {
        return new TeamId(value);
    }

    public static TeamId generate() {
        return new TeamId(UUID.randomUUID());
    }
}
