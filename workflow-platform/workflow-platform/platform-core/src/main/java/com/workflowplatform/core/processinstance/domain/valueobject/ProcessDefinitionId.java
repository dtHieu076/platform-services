package com.workflowplatform.core.processinstance.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record ProcessDefinitionId(UUID value) {
    public ProcessDefinitionId { Objects.requireNonNull(value, "processDefinitionId"); }
    public static ProcessDefinitionId of(UUID value) { return new ProcessDefinitionId(value); }
}
