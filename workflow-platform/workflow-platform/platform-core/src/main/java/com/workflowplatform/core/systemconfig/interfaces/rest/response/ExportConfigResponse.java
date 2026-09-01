package com.workflowplatform.core.systemconfig.interfaces.rest.response;

import java.time.Instant;
import java.util.Map;

public record ExportConfigResponse(Map<String, Object> config, Instant exportedAt) {
}
