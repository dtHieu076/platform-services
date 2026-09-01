package com.workflowplatform.core.systemconfig.application.port.out;

import java.util.Map;
import java.util.UUID;

public interface SystemConfigBackgroundJobPort {
    UUID enqueueRestore(UUID environmentId, Map<String, Object> config, String reason, UUID actorId);
}
