package com.workflowplatform.core.processdefinition.infrastructure.integration;

import com.workflowplatform.core.processdefinition.application.port.out.ProcessInstanceBulkActionPort;
import java.util.UUID;

/**
 * Adapter thực thi giao tiếp lỏng lẻo sang phân hệ Process Instance.
 */
public final class ProcessInstanceBulkActionAdapter implements ProcessInstanceBulkActionPort {

    @Override
    public UUID requestArchiveTermination(UUID processDefinitionId, String reason, UUID actorId) {
        return UUID.randomUUID();
    }

    @Override
    public UUID requestSuspendRunningInstances(UUID processDefinitionId, String reason, UUID actorId) {
        return UUID.randomUUID();
    }
}