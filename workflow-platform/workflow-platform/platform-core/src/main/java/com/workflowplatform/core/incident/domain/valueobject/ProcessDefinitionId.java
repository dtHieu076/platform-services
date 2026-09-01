package com.workflowplatform.core.incident.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record ProcessDefinitionId(UUID value) {
    public ProcessDefinitionId { Objects.requireNonNull(value, "ProcessDefinitionId"); }
    public static ProcessDefinitionId of(UUID value) { return new ProcessDefinitionId(value); }
}
