package com.workflowplatform.core.processdefinition.application.port.out;

import java.util.UUID;

/**
 * Outbound Port: Gửi yêu cầu can thiệp hàng loạt sang module Process Instance.
 */
public interface ProcessInstanceBulkActionPort {
    UUID requestArchiveTermination(UUID processDefinitionId, String reason, UUID actorId);
    UUID requestSuspendRunningInstances(UUID processDefinitionId, String reason, UUID actorId);
}