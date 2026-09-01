package com.workflowplatform.core.processdefinition.domain.valueobject;

public record ProcessDefinitionName(String value) {
    public ProcessDefinitionName { java.util.Objects.requireNonNull(value, "name"); value=value.trim(); if(value.length()<2 || value.length()>255) throw new IllegalArgumentException("Invalid process definition name"); }
    public static ProcessDefinitionName of(String value) { return new ProcessDefinitionName(value); }
}
