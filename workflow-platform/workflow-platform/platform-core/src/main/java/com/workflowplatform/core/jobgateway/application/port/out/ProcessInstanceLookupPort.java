package com.workflowplatform.core.jobgateway.application.port.out;

import java.util.Optional;
import java.util.UUID;

public interface ProcessInstanceLookupPort {
    Optional<UUID> findEnvironmentIdByProcessInstanceId(UUID processInstanceId);
}
