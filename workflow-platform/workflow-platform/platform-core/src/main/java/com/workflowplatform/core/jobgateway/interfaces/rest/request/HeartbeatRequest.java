package com.workflowplatform.core.jobgateway.interfaces.rest.request;

import java.util.List;
import java.util.Map;

public record HeartbeatRequest(String workerId, List<Long> activeJobKeys, Map<String, Object> metadata) {
}
