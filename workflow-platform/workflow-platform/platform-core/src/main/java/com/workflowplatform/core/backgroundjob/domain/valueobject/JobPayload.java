package com.workflowplatform.core.backgroundjob.domain.valueobject;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record JobPayload(Map<String,Object> value) {
    public JobPayload { value = value == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(value)); }
    public static JobPayload of(Map<String,Object> value) { return new JobPayload(value); }
}
