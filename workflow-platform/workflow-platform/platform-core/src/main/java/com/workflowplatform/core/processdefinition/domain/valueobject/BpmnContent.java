package com.workflowplatform.core.processdefinition.domain.valueobject;

public record BpmnContent(String value) {
    public BpmnContent { java.util.Objects.requireNonNull(value, "bpmnContent"); if(value.isBlank()) throw new IllegalArgumentException("bpmnContent must not be blank"); }
    public static BpmnContent of(String value) { return new BpmnContent(value); }
}
