package com.workflowplatform.core.systemconfig.infrastructure.logging;

import java.util.List;
import java.util.Map;

public record SystemLogHttpResponse(List<Map<String, Object>> items, long totalItems) {
}
