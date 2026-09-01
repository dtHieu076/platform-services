package com.workflowplatform.core.processdefinition.domain.model;

import com.workflowplatform.core.processdefinition.domain.valueobject.*;
import java.time.Instant;
import java.util.UUID;

public record ProcessTag(ProcessTagId id, ProcessDefinitionId processDefinitionId, TagMasterId tagMasterId, Instant createdAt) {
    public static ProcessTag create(UUID processDefinitionId, UUID tagMasterId, Instant now) { return new ProcessTag(ProcessTagId.of(UUID.randomUUID()), ProcessDefinitionId.of(processDefinitionId), TagMasterId.of(tagMasterId), now); }
}
