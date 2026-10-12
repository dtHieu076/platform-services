package com.workflowplatform.core.integration.service;

import com.workflowplatform.core.integration.dto.request.ReplaceServiceProcessPermissionsRequest;
import com.workflowplatform.core.integration.dto.request.ReplaceServiceTopicPermissionsRequest;
import com.workflowplatform.core.integration.dto.response.BulkGrantTopicPermissionsResponse;
import com.workflowplatform.core.integration.dto.response.GroupedTopicPermissionsResponse;
import com.workflowplatform.core.integration.dto.response.ServiceProcessPermissionResponse;
import com.workflowplatform.core.integration.dto.response.ServiceTopicPermissionResponse;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface ServicePermissionService {

  // ============================================================
  // PROCESS PERMISSIONS
  // ============================================================

  List<ServiceProcessPermissionResponse> listProcessPermissions(UUID environmentId, UUID serviceId);

  List<ServiceProcessPermissionResponse> replaceProcessPermissions(
      UUID environmentId,
      UUID serviceId,
      ReplaceServiceProcessPermissionsRequest request,
      UUID actorId);

  // ============================================================
  // TOPIC PERMISSIONS
  // ============================================================

  List<ServiceTopicPermissionResponse> listTopicPermissions(UUID environmentId, UUID serviceId);

  List<ServiceTopicPermissionResponse> replaceTopicPermissions(
      UUID environmentId,
      UUID serviceId,
      ReplaceServiceTopicPermissionsRequest request,
      UUID actorId);

  ServiceTopicPermissionResponse grantTopicPermission(
      UUID environmentId, UUID serviceId, UUID topicId, UUID actorId);

  BulkGrantTopicPermissionsResponse bulkGrantTopicPermissions(
      UUID environmentId, UUID serviceId, Set<UUID> topicIds, UUID actorId);

  GroupedTopicPermissionsResponse getGroupedTopicPermissions(
      UUID environmentId, UUID serviceId, String search);

  void revokeTopicPermission(UUID environmentId, UUID serviceId, UUID permissionId, UUID actorId);
}
