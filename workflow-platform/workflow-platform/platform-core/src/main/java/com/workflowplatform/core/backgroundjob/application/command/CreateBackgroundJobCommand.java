package com.workflowplatform.core.backgroundjob.application.command;

import com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobType;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record CreateBackgroundJobCommand(
        BackgroundJobType jobType,
        Map<String, Object> payload,
        UUID createdBy,
        Instant createdAt) {
    public CreateBackgroundJobCommand {
        Objects.requireNonNull(jobType, "jobType");
        Objects.requireNonNull(payload, "payload");
        Objects.requireNonNull(createdAt, "createdAt");
        payload = Collections.unmodifiableMap(new LinkedHashMap<>(payload));
    }
}
