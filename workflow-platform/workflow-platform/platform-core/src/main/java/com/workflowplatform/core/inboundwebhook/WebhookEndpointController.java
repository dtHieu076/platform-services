package com.workflowplatform.core.inboundwebhook;

import com.workflowplatform.core.inboundwebhook.dto.request.CreateWebhookEndpointRequest;
import com.workflowplatform.core.inboundwebhook.dto.request.ListWebhookEndpointsRequest;
import com.workflowplatform.core.inboundwebhook.dto.request.ListWebhookEventsRequest;
import com.workflowplatform.core.inboundwebhook.dto.request.RotateWebhookSecretRequest;
import com.workflowplatform.core.inboundwebhook.dto.request.UpdateWebhookEndpointRequest;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEndpointCreatedResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEndpointPageResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEndpointResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEventDetailResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEventPageResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookStatsResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookTestResultResponse;
import com.workflowplatform.core.inboundwebhook.service.WebhookEndpointCommandService;
import com.workflowplatform.core.inboundwebhook.service.WebhookEndpointQueryService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
@RequiredArgsConstructor
@RequestMapping("/api/v1/inbound-webhooks/endpoints")
public class WebhookEndpointController {

  private final WebhookEndpointCommandService commandService;
  private final WebhookEndpointQueryService queryService;
  private final EnvironmentResolver environmentResolver;
  private final ActorContextPort actorContext;

  // ============================================================
  // CREATE
  // ============================================================

  @PostMapping
  public ResponseEntity<ApiResponse<WebhookEndpointCreatedResponse>> create(
      @RequestHeader("X-Environment") String environment,
      @Valid @RequestBody CreateWebhookEndpointRequest request) {

    ActorPrincipal actor = requirePlatformAdmin();
    UUID environmentId = environmentResolver.resolve(environment);

    WebhookEndpointCreatedResponse view = commandService.create(environmentId, request, actor.id());

    return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(view));
  }

  // ============================================================
  // LIST
  // ============================================================

  @GetMapping
  public ResponseEntity<ApiResponse<WebhookEndpointPageResponse>> list(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize,
      @RequestParam(required = false) String search,
      @RequestParam(required = false) String provider,
      @RequestParam(required = false) Boolean enabled,
      @RequestParam(defaultValue = "createdAt") String sortBy,
      @RequestParam(defaultValue = "desc") String sortDir) {

    UUID environmentId = environmentResolver.resolve(environment);
    requirePlatformAdmin();

    WebhookEndpointPageResponse view =
        queryService.list(
            environmentId,
            new ListWebhookEndpointsRequest(
                page, pageSize, search, provider, enabled, sortBy, sortDir));

    return ResponseEntity.ok(ApiResponse.success(view));
  }

  // ============================================================
  // DETAIL
  // ============================================================

  @GetMapping("/{id}")
  public ResponseEntity<ApiResponse<WebhookEndpointResponse>> detail(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    requirePlatformAdmin();
    return ResponseEntity.ok(ApiResponse.success(queryService.detail(environmentId, id)));
  }

  // ============================================================
  // UPDATE
  // ============================================================

  @PutMapping("/{id}")
  public ResponseEntity<ApiResponse<WebhookEndpointResponse>> update(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @Valid @RequestBody UpdateWebhookEndpointRequest request) {

    ActorPrincipal actor = requirePlatformAdmin();
    UUID environmentId = environmentResolver.resolve(environment);

    return ResponseEntity.ok(
        ApiResponse.success(commandService.update(environmentId, id, request, actor.id())));
  }

  // ============================================================
  // ROTATE SECRET
  // ============================================================

  @PostMapping("/{id}/rotate-secret")
  public ResponseEntity<ApiResponse<WebhookEndpointCreatedResponse>> rotateSecret(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestBody(required = false) RotateWebhookSecretRequest request) {

    ActorPrincipal actor = requirePlatformAdmin();
    UUID environmentId = environmentResolver.resolve(environment);

    RotateWebhookSecretRequest safeRequest =
        request == null ? new RotateWebhookSecretRequest(null) : request;

    return ResponseEntity.ok(
        ApiResponse.success(
            commandService.rotateSecret(environmentId, id, safeRequest, actor.id())));
  }

  // ============================================================
  // ENABLE / DISABLE / DELETE
  // ============================================================

  @PostMapping("/{id}/enable")
  public ResponseEntity<Void> enable(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    ActorPrincipal actor = requirePlatformAdmin();
    UUID environmentId = environmentResolver.resolve(environment);
    commandService.enable(environmentId, id, actor.id());
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/{id}/disable")
  public ResponseEntity<Void> disable(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    ActorPrincipal actor = requirePlatformAdmin();
    UUID environmentId = environmentResolver.resolve(environment);
    commandService.disable(environmentId, id, actor.id());
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    ActorPrincipal actor = requirePlatformAdmin();
    UUID environmentId = environmentResolver.resolve(environment);
    commandService.delete(environmentId, id, actor.id());
    return ResponseEntity.noContent().build();
  }

  // ============================================================
  // TEST
  // ============================================================

  @PostMapping("/{id}/test")
  public ResponseEntity<ApiResponse<WebhookTestResultResponse>> test(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    ActorPrincipal actor = requirePlatformAdmin();
    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(commandService.test(environmentId, id, actor.id())));
  }

  // ============================================================
  // EVENTS
  // ============================================================

  @GetMapping("/{id}/events")
  public ResponseEntity<ApiResponse<WebhookEventPageResponse>> listEvents(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) Instant receivedAfter,
      @RequestParam(required = false) Instant receivedBefore) {

    UUID environmentId = environmentResolver.resolve(environment);
    requirePlatformAdmin();

    WebhookEventPageResponse view =
        queryService.listEvents(
            environmentId,
            id,
            new ListWebhookEventsRequest(page, pageSize, status, receivedAfter, receivedBefore));

    return ResponseEntity.ok(ApiResponse.success(view));
  }

  @GetMapping("/{id}/events/{eventId}")
  public ResponseEntity<ApiResponse<WebhookEventDetailResponse>> eventDetail(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @PathVariable UUID eventId) {

    UUID environmentId = environmentResolver.resolve(environment);
    requirePlatformAdmin();
    return ResponseEntity.ok(
        ApiResponse.success(queryService.eventDetail(environmentId, id, eventId)));
  }

  // ============================================================
  // STATS
  // ============================================================

  @GetMapping("/{id}/stats")
  public ResponseEntity<ApiResponse<WebhookStatsResponse>> stats(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    requirePlatformAdmin();
    return ResponseEntity.ok(ApiResponse.success(queryService.stats(environmentId, id)));
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private ActorPrincipal requirePlatformAdmin() {
    ActorPrincipal actor =
        actorContext
            .findCurrentActor()
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.UNAUTHENTICATED, "Yêu cầu đăng nhập để thực hiện thao tác"));

    if (!actor.isPlatformAdmin()) {
      throw BusinessException.of(
          ErrorCode.ACCESS_DENIED, "Chỉ Platform Admin quản lý được inbound webhook");
    }
    return actor;
  }
}
