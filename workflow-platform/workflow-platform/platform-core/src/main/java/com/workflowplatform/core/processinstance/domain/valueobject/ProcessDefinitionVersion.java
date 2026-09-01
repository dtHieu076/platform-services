package com.workflowplatform.core.processinstance.domain.valueobject;

public record ProcessDefinitionVersion(int value) {
    public ProcessDefinitionVersion { if (value < 1) throw new IllegalArgumentException("process definition version must be positive"); }
    public static ProcessDefinitionVersion of(int value) { return new ProcessDefinitionVersion(value); }
}
