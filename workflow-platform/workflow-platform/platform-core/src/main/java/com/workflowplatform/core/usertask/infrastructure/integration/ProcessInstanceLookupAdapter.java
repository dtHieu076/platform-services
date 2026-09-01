package com.workflowplatform.core.usertask.infrastructure.integration;

import com.workflowplatform.core.usertask.application.port.out.ProcessInstanceLookupPort;
import java.util.Optional;
import java.util.UUID;

public final class ProcessInstanceLookupAdapter implements ProcessInstanceLookupPort {
    @Override
    public Optional<ProcessInstanceInfo> findById(UUID environmentId, UUID processInstanceId) {
        return Optional.empty();
    }
}
