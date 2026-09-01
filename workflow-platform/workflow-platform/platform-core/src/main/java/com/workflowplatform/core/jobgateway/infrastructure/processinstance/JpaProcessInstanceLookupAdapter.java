package com.workflowplatform.core.jobgateway.infrastructure.processinstance;

import com.workflowplatform.core.jobgateway.application.port.out.ProcessInstanceLookupPort;
import java.util.Optional;
import java.util.UUID;

public final class JpaProcessInstanceLookupAdapter implements ProcessInstanceLookupPort {
    @Override
    public Optional<UUID> findEnvironmentIdByProcessInstanceId(UUID processInstanceId) {
        return Optional.empty();
    }
}
