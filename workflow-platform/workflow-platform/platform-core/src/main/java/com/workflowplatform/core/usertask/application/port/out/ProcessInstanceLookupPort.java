package com.workflowplatform.core.usertask.application.port.out;

import java.util.Optional;
import java.util.UUID;

public interface ProcessInstanceLookupPort {
    Optional<ProcessInstanceInfo> findById(UUID environmentId, UUID processInstanceId);

    record ProcessInstanceInfo(UUID id, UUID processDefinitionId, String processKey, String businessKey) {
    }
}
