package com.workflowplatform.core.integration.infrastructure.audit;

import com.workflowplatform.core.auditlog.application.command.AppendAuditLogCommand;
import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.integration.application.port.out.IntegrationAuditPort;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class IntegrationAuditAdapter implements IntegrationAuditPort {

  private static final Logger log = LoggerFactory.getLogger(IntegrationAuditAdapter.class);

  private final AuditLogWriter auditLogWriter;

  @Override
  public void serviceRegistered(
      UUID actorId,
      UUID serviceId,
      String name,
      String displayName,
      Map<String, Object> details,
      String ipAddress,
      String userAgent) {
    log.info(
        "audit_action=service.register actorId={} serviceId={} name={}", actorId, serviceId, name);

    auditLogWriter.write(
        AppendAuditLogCommand.forUserAction(
            actorId,
            "service.register",
            "service",
            serviceId.toString(),
            displayName,
            null,
            details,
            "Satellite service registered successfully in inactive status",
            ipAddress,
            userAgent));
  }

  @Override
  public void serviceUpdated(
      UUID actorId,
      UUID serviceId,
      String displayName,
      Map<String, Object> beforeState,
      Map<String, Object> afterState,
      String ipAddress,
      String userAgent) {
    log.info(
        "audit_action=service.update actorId={} serviceId={} displayName={}",
        actorId,
        serviceId,
        displayName);

    auditLogWriter.write(
        AppendAuditLogCommand.forUserAction(
            actorId,
            "service.update",
            "service",
            serviceId.toString(),
            displayName,
            beforeState,
            afterState,
            "Service details updated",
            ipAddress,
            userAgent));
  }

  @Override
  public void serviceActivated(UUID actorId, UUID serviceId, String displayName, String reason) {
    log.info(
        "audit_action=service.activate actorId={} serviceId={} reason={}",
        actorId,
        serviceId,
        reason);

    auditLogWriter.write(
        AppendAuditLogCommand.forUserAction(
            actorId,
            "service.activate",
            "service",
            serviceId.toString(),
            displayName,
            Map.of("status", "inactive"),
            Map.of("status", "active"),
            reason,
            null,
            null));
  }

  @Override
  public void serviceDeactivated(UUID actorId, UUID serviceId, String displayName, String reason) {
    log.info(
        "audit_action=service.deactivate actorId={} serviceId={} reason={}",
        actorId,
        serviceId,
        reason);

    auditLogWriter.write(
        AppendAuditLogCommand.forUserAction(
            actorId,
            "service.deactivate",
            "service",
            serviceId.toString(),
            displayName,
            Map.of("status", "active"),
            Map.of("status", "inactive"),
            reason,
            null,
            null));
  }

  @Override
  public void serviceDeleted(UUID actorId, UUID serviceId, String name, String reason) {
    log.info(
        "audit_action=service.delete actorId={} serviceId={} name={} reason={}",
        actorId,
        serviceId,
        name,
        reason);

    auditLogWriter.write(
        AppendAuditLogCommand.forUserAction(
            actorId,
            "service.delete",
            "service",
            serviceId.toString(),
            name,
            Map.of("deleted", false),
            Map.of("deleted", true, "status", "deleted"),
            reason,
            null,
            null));
  }

  @Override
  public void credentialGenerated(UUID actorId, UUID serviceId, String label, String prefix) {
    log.info(
        "audit_action=service.credential_generate actorId={} serviceId={} prefix={}",
        actorId,
        serviceId,
        prefix);

    auditLogWriter.write(
        AppendAuditLogCommand.forUserAction(
            actorId,
            "service.credential_generate",
            "service_credential",
            serviceId.toString(),
            label,
            null,
            Map.of("serviceId", serviceId.toString(), "apiKeyPrefix", prefix, "status", "active"),
            "New API Key generated for service",
            null,
            null));
  }

  @Override
  public void processPermissionsReplaced(
      UUID actorId, UUID serviceId, Set<UUID> processDefinitionIds, String reason) {
    log.info(
        "audit_action=service.process_permission_grant actorId={} serviceId={} count={}",
        actorId,
        serviceId,
        processDefinitionIds.size());

    auditLogWriter.write(
        AppendAuditLogCommand.forUserAction(
            actorId,
            "service.process_permission_grant",
            "service",
            serviceId.toString(),
            serviceId.toString(),
            null,
            Map.of("processDefinitionIds", processDefinitionIds),
            reason,
            null,
            null));
  }

  @Override
  public void topicPermissionsReplaced(
      UUID actorId, UUID serviceId, Set<String> topicNames, String reason) {
    log.info(
        "audit_action=service.topic_permission_grant actorId={} serviceId={} count={}",
        actorId,
        serviceId,
        topicNames.size());

    auditLogWriter.write(
        AppendAuditLogCommand.forUserAction(
            actorId,
            "service.topic_permission_grant",
            "service",
            serviceId.toString(),
            serviceId.toString(),
            null,
            Map.of("topicNames", topicNames),
            reason,
            null,
            null));
  }

  @Override
  public void topicPermissionGranted(
      UUID actorId,
      UUID environmentId,
      UUID serviceId,
      UUID permissionId,
      UUID topicId,
      String topicName) {
    auditLogWriter.write(
        AppendAuditLogCommand.forUserAction(
            actorId,
            "service.topic_permission_grant",
            "service_topic_permission",
            permissionId.toString(),
            topicName,
            null,
            Map.of(
                "environmentId",
                environmentId,
                "serviceId",
                serviceId,
                "topicId",
                topicId,
                "status",
                "active"),
            "Topic permission granted",
            null,
            null));
  }

  @Override
  public void topicPermissionRevoked(
      UUID actorId,
      UUID environmentId,
      UUID serviceId,
      UUID permissionId,
      UUID topicId,
      String topicName) {
    auditLogWriter.write(
        AppendAuditLogCommand.forUserAction(
            actorId,
            "service.topic_permission_revoke",
            "service_topic_permission",
            permissionId.toString(),
            topicName,
            Map.of("status", "active"),
            Map.of(
                "environmentId",
                environmentId,
                "serviceId",
                serviceId,
                "topicId",
                topicId,
                "status",
                "revoked"),
            "Topic permission revoked",
            null,
            null));
  }
}
