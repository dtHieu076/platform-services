package com.workflowplatform.core.outboundwebhook.controller;

import com.workflowplatform.core.outboundwebhook.dto.OutboundWebhookDeliveryDto;
import com.workflowplatform.core.outboundwebhook.dto.OutboundWebhookEndpointDto;
import com.workflowplatform.core.outboundwebhook.dto.OutboundWebhookSubscriptionDto;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookDeliveryService;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookEndpointService;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookQueryService;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookSubscriptionService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/outbound-webhooks")
public class OutboundWebhookController {
  private final OutboundWebhookEndpointService endpoints;
  private final OutboundWebhookSubscriptionService subscriptions;
  private final OutboundWebhookDeliveryService deliveries;
  private final OutboundWebhookQueryService queries;
  private final EnvironmentResolver environmentResolver;
  private final ActorContextPort actorContext;

  private ActorPrincipal currentActor() {
    return actorContext
        .findCurrentActor()
        .orElseThrow(() ->
            BusinessException.of(
                ErrorCode.UNAUTHENTICATED, "Yêu cầu đăng nhập để thực hiện thao tác"));
  }

  // ============================================================
  // OVERVIEW & CATALOG
  // ============================================================
  @GetMapping("/overview")
  public ResponseEntity<ApiResponse<OutboundWebhookDeliveryDto.Overview>> getOverview(
      @RequestHeader("X-Environment") String environment) {
    UUID envId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(ApiResponse.success(queries.overview(envId, currentActor())));
  }

  @GetMapping("/event-types")
  public ResponseEntity<ApiResponse<List<OutboundWebhookSubscriptionDto.EventTypeResponse>>>
      getEventTypes() {
    return ResponseEntity.ok(ApiResponse.success(queries.listEventTypes()));
  }

  // ============================================================
  // ENDPOINTS
  // ============================================================
  @GetMapping("/endpoints")
  public ResponseEntity<ApiResponse<OutboundWebhookEndpointDto.PageResponse>> listEndpoints(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(required = false) String search,
      @RequestParam(required = false) String status) {
    UUID envId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(
            queries.listEndpoints(envId, page, size, search, status, currentActor())));
  }

  @PostMapping("/endpoints")
  public ResponseEntity<ApiResponse<OutboundWebhookEndpointDto.CreatedResponse>> createEndpoint(
      @RequestHeader("X-Environment") String environment,
      @Valid @RequestBody OutboundWebhookEndpointDto.CreateRequest request) {
    UUID envId = environmentResolver.resolve(environment);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success(endpoints.create(envId, request, currentActor())));
  }

  @GetMapping("/endpoints/{id}")
  public ResponseEntity<ApiResponse<OutboundWebhookEndpointDto.Response>> endpoint(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    UUID envId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(ApiResponse.success(queries.getEndpoint(envId, id, currentActor())));
  }

  @PutMapping("/endpoints/{id}")
  public ResponseEntity<ApiResponse<OutboundWebhookEndpointDto.Response>> updateEndpoint(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @Valid @RequestBody OutboundWebhookEndpointDto.UpdateRequest request) {
    UUID envId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(endpoints.update(envId, id, request, currentActor())));
  }

  @PostMapping("/endpoints/{id}/pause")
  public ResponseEntity<Void> pauseEndpoint(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    UUID envId = environmentResolver.resolve(environment);
    endpoints.pause(envId, id, currentActor());
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/endpoints/{id}/activate")
  public ResponseEntity<Void> activateEndpoint(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    UUID envId = environmentResolver.resolve(environment);
    endpoints.activate(envId, id, currentActor());
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/endpoints/{id}")
  public ResponseEntity<Void> deleteEndpoint(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    UUID envId = environmentResolver.resolve(environment);
    endpoints.delete(envId, id, currentActor());
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/endpoints/{id}/rotate-secret")
  public ResponseEntity<ApiResponse<OutboundWebhookEndpointDto.CreatedResponse>> rotate(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestBody OutboundWebhookEndpointDto.RotateSecretRequest request) {
    UUID envId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(endpoints.rotateSecret(envId, id, request, currentActor())));
  }

  @PostMapping("/endpoints/{id}/test")
  public ResponseEntity<ApiResponse<OutboundWebhookEndpointDto.TestResponse>> test(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestBody OutboundWebhookEndpointDto.TestRequest request) {
    UUID envId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(endpoints.test(envId, id, request, currentActor())));
  }

  // ============================================================
  // SUBSCRIPTIONS
  // ============================================================
  @GetMapping("/subscriptions")
  public ResponseEntity<ApiResponse<OutboundWebhookSubscriptionDto.PageResponse>> listSubscriptions(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(required = false) UUID endpointId,
      @RequestParam(required = false) String status) {
    UUID envId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(
            queries.listSubscriptions(envId, page, size, endpointId, status, currentActor())));
  }

  @PostMapping("/subscriptions")
  public ResponseEntity<ApiResponse<OutboundWebhookSubscriptionDto.Response>> createSubscription(
      @RequestHeader("X-Environment") String environment,
      @Valid @RequestBody OutboundWebhookSubscriptionDto.CreateRequest request) {
    UUID envId = environmentResolver.resolve(environment);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success(subscriptions.create(envId, request, currentActor())));
  }

  @GetMapping("/subscriptions/{id}")
  public ResponseEntity<ApiResponse<OutboundWebhookSubscriptionDto.Response>> subscription(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    UUID envId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(queries.getSubscription(envId, id, currentActor())));
  }

  @PutMapping("/subscriptions/{id}")
  public ResponseEntity<ApiResponse<OutboundWebhookSubscriptionDto.Response>> updateSubscription(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @Valid @RequestBody OutboundWebhookSubscriptionDto.UpdateRequest request) {
    UUID envId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(subscriptions.update(envId, id, request, currentActor())));
  }

  @PostMapping("/subscriptions/{id}/pause")
  public ResponseEntity<Void> pauseSubscription(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    UUID envId = environmentResolver.resolve(environment);
    subscriptions.pause(envId, id, currentActor());
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/subscriptions/{id}/activate")
  public ResponseEntity<Void> activateSubscription(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    UUID envId = environmentResolver.resolve(environment);
    subscriptions.activate(envId, id, currentActor());
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/subscriptions/{id}")
  public ResponseEntity<Void> deleteSubscription(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    UUID envId = environmentResolver.resolve(environment);
    subscriptions.delete(envId, id, currentActor());
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/subscriptions/{id}/test-match")
  public ResponseEntity<ApiResponse<OutboundWebhookSubscriptionDto.TestMatchResponse>> match(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestBody OutboundWebhookSubscriptionDto.TestMatchRequest request) {
    UUID envId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(subscriptions.testMatch(envId, id, request, currentActor())));
  }

  // ============================================================
  // ATTEMPTS & DEAD-LETTERS
  // ============================================================
  @GetMapping("/endpoints/{id}/attempts")
  public ResponseEntity<
          ApiResponse<
              OutboundWebhookDeliveryDto.PageResponse<OutboundWebhookDeliveryDto.AttemptResponse>>>
      attempts(
          @RequestHeader("X-Environment") String environment,
          @PathVariable UUID id,
          @RequestParam(defaultValue = "0") int page,
          @RequestParam(defaultValue = "50") int size,
          @RequestParam(required = false) Instant from,
          @RequestParam(required = false) Instant to) {
    UUID envId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(queries.listAttempts(envId, id, page, size, from, to, currentActor())));
  }

  @GetMapping("/endpoints/{id}/dead-letters")
  public ResponseEntity<
          ApiResponse<
              OutboundWebhookDeliveryDto.PageResponse<
                  OutboundWebhookDeliveryDto.DeadLetterResponse>>>
      deadLetters(
          @RequestHeader("X-Environment") String environment,
          @PathVariable UUID id,
          @RequestParam(defaultValue = "0") int page,
          @RequestParam(defaultValue = "20") int size) {
    UUID envId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(queries.listDeadLetters(envId, id, page, size, currentActor())));
  }

  @GetMapping("/endpoints/{id}/metrics")
  public ResponseEntity<ApiResponse<OutboundWebhookDeliveryDto.Metrics>> metrics(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    UUID envId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(ApiResponse.success(queries.metrics(envId, id, currentActor())));
  }

  @PostMapping("/events/{eventId}/replay")
  public ResponseEntity<ApiResponse<OutboundWebhookDeliveryDto.ReplayResult>> replay(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID eventId,
      @RequestBody OutboundWebhookDeliveryDto.ReplayRequest request) {
    UUID envId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(deliveries.replay(envId, eventId, request, currentActor())));
  }
}
