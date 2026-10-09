package com.workflowplatform.core.processinstance.application.port.out;

import java.util.UUID;

public interface ScopeAuthorizationPort {
  boolean canRead(UUID processInstanceId);

  boolean canWrite(UUID processInstanceId);
}
