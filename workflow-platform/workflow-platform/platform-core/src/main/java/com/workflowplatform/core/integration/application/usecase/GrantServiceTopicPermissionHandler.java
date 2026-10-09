package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.command.GrantServiceTopicPermissionCommand;
import com.workflowplatform.core.integration.application.port.in.GrantServiceTopicPermissionUseCase;
import com.workflowplatform.core.integration.application.port.out.*;
import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;
import com.workflowplatform.core.shared.application.error.*;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class GrantServiceTopicPermissionHandler implements GrantServiceTopicPermissionUseCase {

  private final ServiceRepositoryPort services;
  private final EnvironmentResolverPort environments;
  private final IntegrationTopicCatalogPort topics;
  private final ServiceTopicPermissionRepositoryPort permissions;
  private final IntegrationAuditPort audit;

  public ServiceTopicPermissionView execute(GrantServiceTopicPermissionCommand c) {
    Objects.requireNonNull(c, "command");
    var env = environments.resolve(c.environment());
    services
        .findByIdAndEnvironment(c.serviceId(), env)
        .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
    var topic =
        topics
            .findById(env, c.topicId())
            .orElseThrow(() -> BusinessException.of(ErrorCode.TOPIC_NOT_FOUND, "Topic not found"));
    if (!"active".equals(topic.status()))
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Only active topics can be granted");
    permissions.grant(c.serviceId(), topic.id(), topic.name(), c.actorId());
    var result =
        permissions.list(c.serviceId()).stream()
            .filter(x -> x.topicId().equals(topic.id()))
            .findFirst()
            .orElseThrow();
    audit.topicPermissionGranted(
        c.actorId(), env, c.serviceId(), result.id(), topic.id(), topic.name());
    return result;
  }
}
