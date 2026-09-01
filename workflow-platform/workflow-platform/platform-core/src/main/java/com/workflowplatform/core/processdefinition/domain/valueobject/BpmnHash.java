package com.workflowplatform.core.processdefinition.domain.valueobject;

public record BpmnHash(String value) {
    public BpmnHash { java.util.Objects.requireNonNull(value, "bpmnHash"); if(!value.matches("^[a-fA-F0-9]{64}$")) throw new IllegalArgumentException("bpmnHash must be SHA-256 hex"); value=value.toLowerCase(java.util.Locale.ROOT); }
    public static BpmnHash of(String value) { return new BpmnHash(value); }
}
