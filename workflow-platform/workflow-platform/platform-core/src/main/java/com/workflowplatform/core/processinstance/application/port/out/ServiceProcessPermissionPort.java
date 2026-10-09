package com.workflowplatform.core.processinstance.application.port.out;

import java.util.UUID;

public interface ServiceProcessPermissionPort {

  boolean isGranted(UUID serviceId, UUID processDefinitionId);
}
