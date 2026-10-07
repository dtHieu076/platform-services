package com.workflowplatform.core.jobgateway.application.port.out;

import java.util.Optional;
import java.util.UUID;

public interface ProcessInstanceLookupPort {

  /** Tra environment UUID của một process instance (Platform-side UUID). */
  Optional<UUID> findEnvironmentIdByProcessInstanceId(UUID processInstanceId);

  /** Tra ngược Platform UUID của process instance từ Zeebe process instance key. */
  Optional<UUID> findInstanceIdByZeebeProcessInstanceKey(long zeebeProcessInstanceKey);
}
