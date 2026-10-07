package com.workflowplatform.core.integration.application.port.out;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Outbound Port ghi nhận nhật ký kiểm toán cho Module Integration (tương tự TeamAuditPort /
 * UserAuditPort).
 */
public interface IntegrationAuditPort {

  void serviceRegistered(
      UUID actorId,
      UUID serviceId,
      String name,
      String displayName,
      Map<String, Object> details,
      String ipAddress,
      String userAgent);

  void serviceUpdated(
      UUID actorId,
      UUID serviceId,
      String displayName,
      Map<String, Object> beforeState,
      Map<String, Object> afterState,
      String ipAddress,
      String userAgent);

  void serviceActivated(UUID actorId, UUID serviceId, String displayName, String reason);

  void serviceDeactivated(UUID actorId, UUID serviceId, String displayName, String reason);

  void serviceDeleted(UUID actorId, UUID serviceId, String name, String reason);

  void credentialGenerated(UUID actorId, UUID serviceId, String label, String prefix);

  void processPermissionsReplaced(
      UUID actorId, UUID serviceId, Set<UUID> processDefinitionIds, String reason);

  void topicPermissionsReplaced(
      UUID actorId, UUID serviceId, Set<String> topicNames, String reason);

  void topicPermissionGranted(
      UUID actorId,
      UUID environmentId,
      UUID serviceId,
      UUID permissionId,
      UUID topicId,
      String topicName);

  void topicPermissionRevoked(
      UUID actorId,
      UUID environmentId,
      UUID serviceId,
      UUID permissionId,
      UUID topicId,
      String topicName);
}
