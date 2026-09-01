package com.workflowplatform.core.job.domain.valueobject;

import java.util.UUID;

public record ProcessDefinitionId(UUID value) {
    public static ProcessDefinitionId of(UUID value) {
        return new ProcessDefinitionId(value);
    }
}
