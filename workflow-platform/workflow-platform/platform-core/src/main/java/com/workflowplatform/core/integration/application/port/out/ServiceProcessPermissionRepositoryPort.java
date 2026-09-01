package com.workflowplatform.core.integration.application.port.out;

import com.workflowplatform.core.integration.application.view.ServiceProcessPermissionView;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface ServiceProcessPermissionRepositoryPort {
    void replace(UUID serviceId, Set<UUID> processDefinitionIds, UUID actorId);
    List<ServiceProcessPermissionView> list(UUID serviceId);
}
