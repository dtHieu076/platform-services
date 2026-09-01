package com.workflowplatform.core.systemconfig.application.result;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record SystemConfigRestoreResult(Map<String, Object> values) {
    public SystemConfigRestoreResult {
        values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }
}
