package com.workflowplatform.core.processdefinition.domain.valueobject;

public record ProcessDefinitionId(java.util.UUID value) {
    public ProcessDefinitionId { java.util.Objects.requireNonNull(value, "processDefinitionId"); }
    public static ProcessDefinitionId of(java.util.UUID value) { return new ProcessDefinitionId(value); }
}
