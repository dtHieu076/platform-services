package com.workflowplatform.core.integration;

import com.workflowplatform.core.integration.dto.request.BulkGrantTopicPermissionsRequest;
import com.workflowplatform.core.integration.dto.request.ReplaceServiceProcessPermissionsRequest;
import com.workflowplatform.core.integration.dto.request.ReplaceServiceTopicPermissionsRequest;
import com.workflowplatform.core.integration.dto.response.BulkGrantTopicPermissionsResponse;
import com.workflowplatform.core.integration.dto.response.GroupedTopicPermissionsResponse;
import com.workflowplatform.core.integration.dto.response.ServiceProcessPermissionResponse;
import com.workflowplatform.core.integration.dto.response.ServiceTopicPermissionResponse;
import com.workflowplatform.core.integration.service.ServicePermissionService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/services/{serviceId}/permissions")
@RequiredArgsConstructor
public class ServicePermissionController {

  private final ServicePermissionService permissionService;
  private final EnvironmentResolver environmentResolver;
  private final ActorContextPort actorContext;

  // ============================================================
  // PROCESS PERMISSIONS
  // ============================================================

  @GetMapping("/processes")
  public ResponseEntity<ApiResponse<List<ServiceProcessPermissionResponse>>> listProcess(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID serviceId) {

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(permissionService.listProcessPermissions(environmentId, serviceId)));
  }

  @PutMapping("/processes")
  public ResponseEntity<ApiResponse<List<ServiceProcessPermissionResponse>>> replaceProcess(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID serviceId,
      @RequestBody ReplaceServiceProcessPermissionsRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    UUID actorId = requirePlatformAdmin();

    List<ServiceProcessPermissionResponse> result =
        permissionService.replaceProcessPermissions(environmentId, serviceId, request, actorId);

    return ResponseEntity.ok(ApiResponse.success(result));
  }

  // ============================================================
  // TOPIC PERMISSIONS
  // ============================================================

  @GetMapping("/topics")
  public ResponseEntity<List<ServiceTopicPermissionResponse>> listTopic(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID serviceId) {

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(permissionService.listTopicPermissions(environmentId, serviceId));
  }

  @PutMapping("/topics")
  public ResponseEntity<ApiResponse<List<ServiceTopicPermissionResponse>>> replaceTopic(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID serviceId,
      @RequestBody ReplaceServiceTopicPermissionsRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    UUID actorId = requirePlatformAdmin();

    List<ServiceTopicPermissionResponse> result =
        permissionService.replaceTopicPermissions(environmentId, serviceId, request, actorId);

    return ResponseEntity.ok(ApiResponse.success(result));
  }

  @PostMapping("/topics")
  public ResponseEntity<ServiceTopicPermissionResponse> grantTopic(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID serviceId,
      @RequestBody GrantTopicPermissionBody body) {

    UUID environmentId = environmentResolver.resolve(environment);
    UUID actorId = requirePlatformAdmin();

    return ResponseEntity.ok(
        permissionService.grantTopicPermission(environmentId, serviceId, body.topicId(), actorId));
  }

  @DeleteMapping("/topics/{permissionId}")
  public ResponseEntity<Void> revokeTopic(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID serviceId,
      @PathVariable UUID permissionId) {

    UUID environmentId = environmentResolver.resolve(environment);
    UUID actorId = requirePlatformAdmin();

    permissionService.revokeTopicPermission(environmentId, serviceId, permissionId, actorId);
    return ResponseEntity.noContent().build();
  }

  // ============================================================
  // TOPIC PERMISSIONS — BULK GRANT
  // ============================================================

  @PostMapping("/topics/bulk")
  public ResponseEntity<ApiResponse<BulkGrantTopicPermissionsResponse>> bulkGrantTopics(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID serviceId,
      @Valid @RequestBody BulkGrantTopicPermissionsRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    UUID actorId = requirePlatformAdmin();

    BulkGrantTopicPermissionsResponse response =
        permissionService.bulkGrantTopicPermissions(
            environmentId, serviceId, request.topicIds(), actorId);

    return ResponseEntity.ok(ApiResponse.success(response));
  }

  // ============================================================
  // TOPIC PERMISSIONS — GROUPED VIEW
  // ============================================================

  @GetMapping("/topics/grouped")
  public ResponseEntity<ApiResponse<GroupedTopicPermissionsResponse>> groupedTopics(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID serviceId,
      @RequestParam(required = false) String search) {

    UUID environmentId = environmentResolver.resolve(environment);

    GroupedTopicPermissionsResponse response =
        permissionService.getGroupedTopicPermissions(environmentId, serviceId, search);

    return ResponseEntity.ok(ApiResponse.success(response));
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private UUID requirePlatformAdmin() {
    ActorPrincipal actor = actorContext.requireCurrentActor();
    if (!actor.isPlatformAdmin()) {
      throw BusinessException.of(
          ErrorCode.ACCESS_DENIED, "Only Platform Admin can manage service permissions");
    }
    return actor.id();
  }

  public record GrantTopicPermissionBody(@NotNull UUID topicId) {}
}
