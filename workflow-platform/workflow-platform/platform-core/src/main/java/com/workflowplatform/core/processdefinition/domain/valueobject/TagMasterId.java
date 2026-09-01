package com.workflowplatform.core.processdefinition.domain.valueobject;

public record TagMasterId(java.util.UUID value) {
    public TagMasterId { java.util.Objects.requireNonNull(value, "tagMasterId"); }
    public static TagMasterId of(java.util.UUID value) { return new TagMasterId(value); }
}
