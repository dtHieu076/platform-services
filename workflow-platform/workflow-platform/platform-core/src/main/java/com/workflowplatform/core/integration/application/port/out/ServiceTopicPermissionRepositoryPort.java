package com.workflowplatform.core.integration.application.port.out;
import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
public interface ServiceTopicPermissionRepositoryPort {
    void replace(UUID serviceId, Set<String> topicNames, UUID actorId);
    void grant(UUID serviceId, UUID topicId, String topicName, UUID actorId);
    Optional<ServiceTopicPermissionView> findActiveById(UUID serviceId, UUID permissionId);
    void revoke(UUID serviceId, UUID permissionId, UUID actorId);
    List<ServiceTopicPermissionView> list(UUID serviceId);
}
