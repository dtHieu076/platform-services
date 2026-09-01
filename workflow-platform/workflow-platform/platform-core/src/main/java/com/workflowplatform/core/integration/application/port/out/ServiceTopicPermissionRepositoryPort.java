package com.workflowplatform.core.integration.application.port.out;

import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface ServiceTopicPermissionRepositoryPort {
    void replace(UUID serviceId, Set<String> topicNames, UUID actorId);
    List<ServiceTopicPermissionView> list(UUID serviceId);
}
