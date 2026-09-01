package com.workflowplatform.core.systemconfig.interfaces.rest.response;

import com.workflowplatform.core.systemconfig.application.result.SystemConfigUpdateResult.ConnectionTestResult;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SystemConfigResponse(List<String> updatedKeys, ConnectionTestResult connectionTestResult, UUID updatedBy, Instant updatedAt) {
}
