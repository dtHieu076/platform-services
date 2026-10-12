package com.workflowplatform.core.jobgateway.integration.adapter;

import com.workflowplatform.core.integration.entity.ServiceTopicPermissionEntity;
import com.workflowplatform.core.integration.repository.ServiceTopicPermissionRepository;
import com.workflowplatform.core.jobgateway.domain.model.ServicePrincipal;
import com.workflowplatform.core.jobgateway.domain.model.WorkerTopicGrant;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicRejectionReason;
import com.workflowplatform.core.jobgateway.integration.ServiceWorkerAuthorizationPort;
import com.workflowplatform.core.topic.entity.TopicEntity;
import com.workflowplatform.core.topic.repository.TopicRepository;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class IntegrationServiceWorkerAuthorizationAdapter
    implements ServiceWorkerAuthorizationPort {

  private static final String ACTIVE_STATUS = "active";

  private final ServiceTopicPermissionRepository permissions;
  private final TopicRepository topics;

  @Override
  public List<WorkerTopicGrant> evaluateTopicGrants(
      ServicePrincipal principal, List<TopicName> requestedTopics) {

    Objects.requireNonNull(principal, "principal must not be null");
    if (requestedTopics == null || requestedTopics.isEmpty()) {
      return List.of();
    }

    UUID serviceId = principal.serviceId().value();
    UUID environmentId = principal.environmentId();

    Set<String> grantedTopicNames =
        permissions.findByServiceIdAndRevokedAtIsNull(serviceId).stream()
            .map(ServiceTopicPermissionEntity::getTopicName)
            .filter(name -> name != null && !name.isBlank())
            .collect(Collectors.toUnmodifiableSet());

    return requestedTopics.stream()
        .map(topic -> evaluateOne(topic, environmentId, grantedTopicNames))
        .toList();
  }

  private WorkerTopicGrant evaluateOne(
      TopicName topicName, UUID environmentId, Set<String> grantedTopicNames) {

    Optional<TopicEntity> maybeTopic =
        topics.findByEnvironmentIdAndName(environmentId, topicName.value());
    if (maybeTopic.isEmpty()) {
      return WorkerTopicGrant.rejected(topicName, TopicRejectionReason.TOPIC_NOT_FOUND);
    }
    TopicEntity topic = maybeTopic.get();
    if (!ACTIVE_STATUS.equalsIgnoreCase(topic.getStatus())) {
      return WorkerTopicGrant.rejected(topicName, TopicRejectionReason.TOPIC_INACTIVE);
    }
    if (!grantedTopicNames.contains(topicName.value())) {
      return WorkerTopicGrant.rejected(topicName, TopicRejectionReason.NO_PERMISSION);
    }
    return WorkerTopicGrant.granted(topicName);
  }
}
