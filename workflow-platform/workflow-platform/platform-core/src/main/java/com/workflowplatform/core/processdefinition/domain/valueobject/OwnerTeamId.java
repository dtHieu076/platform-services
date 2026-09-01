package com.workflowplatform.core.processdefinition.domain.valueobject;

public record OwnerTeamId(java.util.UUID value) {
    public OwnerTeamId { java.util.Objects.requireNonNull(value, "ownerTeamId"); }
    public static OwnerTeamId of(java.util.UUID value) { return new OwnerTeamId(value); }
}
