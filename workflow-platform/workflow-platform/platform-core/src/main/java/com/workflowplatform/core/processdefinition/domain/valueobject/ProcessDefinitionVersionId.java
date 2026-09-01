package com.workflowplatform.core.processdefinition.domain.valueobject;

public record ProcessDefinitionVersionId(java.util.UUID value) {
    public ProcessDefinitionVersionId { java.util.Objects.requireNonNull(value, "processDefinitionVersionId"); }
    public static ProcessDefinitionVersionId of(java.util.UUID value) { return new ProcessDefinitionVersionId(value); }
}
