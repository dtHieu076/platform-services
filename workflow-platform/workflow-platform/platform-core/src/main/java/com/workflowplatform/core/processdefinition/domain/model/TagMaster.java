package com.workflowplatform.core.processdefinition.domain.model;

import com.workflowplatform.core.processdefinition.domain.valueobject.*;
import java.time.Instant;
import java.util.UUID;

public record TagMaster(TagMasterId id, TagName name, Instant createdAt) {
    public static TagMaster create(String name, Instant now) { return new TagMaster(TagMasterId.of(UUID.randomUUID()), TagName.of(name), now); }
}
