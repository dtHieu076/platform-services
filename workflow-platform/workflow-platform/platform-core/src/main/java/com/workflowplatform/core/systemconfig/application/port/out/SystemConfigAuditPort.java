package com.workflowplatform.core.systemconfig.application.port.out;

import java.util.Map;
import java.util.UUID;

public interface SystemConfigAuditPort {
    void record(UUID environmentId, String action, String resourceId, Map<String, Object> beforeState, Map<String, Object> afterState, String reason);
}
