package com.workflowplatform.core.jobgateway.infrastructure.integration;

import com.workflowplatform.core.integration.application.port.out.ServiceTopicPermissionRepositoryPort;
import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;
import com.workflowplatform.core.jobgateway.application.port.out.ServiceWorkerAuthorizationPort;
import com.workflowplatform.core.jobgateway.domain.model.ServicePrincipal;
import com.workflowplatform.core.jobgateway.domain.model.WorkerTopicGrant;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicRejectionReason;
import com.workflowplatform.core.topic.application.port.out.TopicRepositoryPort;
import com.workflowplatform.core.topic.domain.model.Topic;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class IntegrationServiceWorkerAuthorizationAdapter
    implements ServiceWorkerAuthorizationPort {

  private static final String ACTIVE_STATUS = "active";

  private final ServiceTopicPermissionRepositoryPort permissions;
  private final TopicRepositoryPort topics;

  public IntegrationServiceWorkerAuthorizationAdapter(
      ServiceTopicPermissionRepositoryPort permissions, TopicRepositoryPort topics) {
    this.permissions = Objects.requireNonNull(permissions, "permissions");
    this.topics = Objects.requireNonNull(topics, "topics");
  }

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
        permissions.list(serviceId).stream()
            .filter(view -> view.revokedAt() == null)
            .map(ServiceTopicPermissionView::topicName)
            .filter(name -> name != null && !name.isBlank())
            .collect(Collectors.toUnmodifiableSet());

    return requestedTopics.stream()
        .map(topic -> evaluateOne(topic, environmentId, grantedTopicNames))
        .toList();
  }

  private WorkerTopicGrant evaluateOne(
      TopicName topicName, UUID environmentId, Set<String> grantedTopicNames) {

    Optional<Topic> maybeTopic = topics.findByName(environmentId, topicName.value());
    if (maybeTopic.isEmpty()) {
      return WorkerTopicGrant.rejected(topicName, TopicRejectionReason.TOPIC_NOT_FOUND);
    }
    Topic topic = maybeTopic.get();
    if (!ACTIVE_STATUS.equalsIgnoreCase(topic.status().value())) {
      return WorkerTopicGrant.rejected(topicName, TopicRejectionReason.TOPIC_INACTIVE);
    }
    if (!grantedTopicNames.contains(topicName.value())) {
      return WorkerTopicGrant.rejected(topicName, TopicRejectionReason.NO_PERMISSION);
    }
    return WorkerTopicGrant.granted(topicName);
  }
}
