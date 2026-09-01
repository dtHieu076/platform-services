package com.workflowplatform.core.processdefinition.domain.valueobject;

public record EnvironmentId(java.util.UUID value) {
    public EnvironmentId { java.util.Objects.requireNonNull(value, "environmentId"); }
    public static EnvironmentId of(java.util.UUID value) { return new EnvironmentId(value); }
}
