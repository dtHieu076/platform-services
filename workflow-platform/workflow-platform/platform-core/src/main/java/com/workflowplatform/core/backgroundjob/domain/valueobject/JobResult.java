package com.workflowplatform.core.backgroundjob.domain.valueobject;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record JobResult(Map<String,Object> value) {
    public JobResult { value = value == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(value)); }
    public static JobResult of(Map<String,Object> value) { return new JobResult(value); }
}
