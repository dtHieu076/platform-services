package com.workflowplatform.core.processdefinition.domain.valueobject;

public record BpmnProcessId(String value) {
    public BpmnProcessId { java.util.Objects.requireNonNull(value, "bpmnProcessId"); value=value.trim(); if(value.isBlank() || value.length()>255) throw new IllegalArgumentException("Invalid bpmnProcessId"); }
    public static BpmnProcessId of(String value) { return new BpmnProcessId(value); }
}
