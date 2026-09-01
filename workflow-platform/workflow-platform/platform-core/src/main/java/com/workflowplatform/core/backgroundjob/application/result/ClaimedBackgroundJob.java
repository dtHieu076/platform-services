package com.workflowplatform.core.backgroundjob.application.result;

import com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobType;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public record ClaimedBackgroundJob(
        UUID id,
        BackgroundJobType type,
        Map<String, Object> payload,
        UUID createdBy) {
    public ClaimedBackgroundJob {
        payload = Collections.unmodifiableMap(new LinkedHashMap<>(payload));
    }
}
