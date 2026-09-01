package com.workflowplatform.core.systemconfig.application.result;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record SystemConfigExportResult(
        Map<String, Object> config,
        Instant exportedAt) {
    public SystemConfigExportResult {
        config = Collections.unmodifiableMap(new LinkedHashMap<>(config));
    }
}
