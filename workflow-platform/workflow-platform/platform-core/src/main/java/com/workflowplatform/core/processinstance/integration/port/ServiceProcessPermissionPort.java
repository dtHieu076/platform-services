package com.workflowplatform.core.processinstance.integration.port;

import java.util.UUID;

/** Cross-module lookup: kiểm tra service có quyền start process definition không. */
public interface ServiceProcessPermissionPort {

  boolean isGranted(UUID serviceId, UUID processDefinitionId);
}
