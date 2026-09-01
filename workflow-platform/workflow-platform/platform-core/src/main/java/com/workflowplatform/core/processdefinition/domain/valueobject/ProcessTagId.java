package com.workflowplatform.core.processdefinition.domain.valueobject;

public record ProcessTagId(java.util.UUID value) {
    public ProcessTagId { java.util.Objects.requireNonNull(value, "processTagId"); }
    public static ProcessTagId of(java.util.UUID value) { return new ProcessTagId(value); }
}
