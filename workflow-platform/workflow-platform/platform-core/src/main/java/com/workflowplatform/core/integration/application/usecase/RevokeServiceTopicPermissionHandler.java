package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.command.RevokeServiceTopicPermissionCommand;
import com.workflowplatform.core.integration.application.port.in.RevokeServiceTopicPermissionUseCase;
import com.workflowplatform.core.integration.application.port.out.*;
import com.workflowplatform.core.shared.application.error.*;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class RevokeServiceTopicPermissionHandler implements RevokeServiceTopicPermissionUseCase {

  private final ServiceRepositoryPort services;
  private final EnvironmentResolverPort environments;
  private final ServiceTopicPermissionRepositoryPort permissions;
  private final IntegrationAuditPort audit;

  public void execute(RevokeServiceTopicPermissionCommand c) {
    Objects.requireNonNull(c, "command");
    var env = environments.resolve(c.environment());
    services
        .findByIdAndEnvironment(c.serviceId(), env)
        .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
    var permission =
        permissions
            .findActiveById(c.serviceId(), c.permissionId())
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.SERVICE_TOPIC_PERMISSION_NOT_FOUND,
                        "Active topic permission not found"));
    permissions.revoke(c.serviceId(), c.permissionId(), c.actorId());
    audit.topicPermissionRevoked(
        c.actorId(),
        env,
        c.serviceId(),
        permission.id(),
        permission.topicId(),
        permission.topicName());
  }
}
