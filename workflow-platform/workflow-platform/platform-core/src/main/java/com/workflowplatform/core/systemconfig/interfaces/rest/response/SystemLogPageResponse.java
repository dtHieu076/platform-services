package com.workflowplatform.core.systemconfig.interfaces.rest.response;

import java.util.List;
import java.util.Map;

public record SystemLogPageResponse(List<Map<String, Object>> items, long totalItems, int page, int pageSize) {
}
