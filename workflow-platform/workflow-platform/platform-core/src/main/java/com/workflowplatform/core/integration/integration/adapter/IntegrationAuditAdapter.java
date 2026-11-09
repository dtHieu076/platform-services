package com.workflowplatform.core.integration.integration.adapter;

import com.workflowplatform.core.auditlog.dto.request.AppendAuditLogRequest;
import com.workflowplatform.core.auditlog.service.AuditLogWriter;
import com.workflowplatform.core.integration.integration.port.IntegrationAuditPort;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IntegrationAuditAdapter implements IntegrationAuditPort {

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

    auditLogWriter.write(
        AppendAuditLogRequest.forUserAction(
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

    auditLogWriter.write(
        AppendAuditLogRequest.forUserAction(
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
    auditLogWriter.write(
        AppendAuditLogRequest.forUserAction(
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
    auditLogWriter.write(
        AppendAuditLogRequest.forUserAction(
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
    auditLogWriter.write(
        AppendAuditLogRequest.forUserAction(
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
    auditLogWriter.write(
        AppendAuditLogRequest.forUserAction(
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

    auditLogWriter.write(
        AppendAuditLogRequest.forUserAction(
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

    auditLogWriter.write(
        AppendAuditLogRequest.forUserAction(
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
        AppendAuditLogRequest.forUserAction(
            actorId,
            "service.topic_permission_grant",
            "service_topic_permission",
            permissionId.toString(),
            topicName,
            null,
            Map.of(
                "environmentId", environmentId,
                "serviceId", serviceId,
                "topicId", topicId,
                "status", "active"),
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
        AppendAuditLogRequest.forUserAction(
            actorId,
            "service.topic_permission_revoke",
            "service_topic_permission",
            permissionId.toString(),
            topicName,
            Map.of("status", "active"),
            Map.of(
                "environmentId", environmentId,
                "serviceId", serviceId,
                "topicId", topicId,
                "status", "revoked"),
            "Topic permission revoked",
            null,
            null));
  }
}
