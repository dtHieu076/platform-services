package com.workflowplatform.core.identityaccess.user.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record TeamId(UUID value) {
    public TeamId { Objects.requireNonNull(value, "teamId"); }
    public static TeamId of(UUID value) { return new TeamId(value); }
}
