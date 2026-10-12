package com.workflowplatform.core.notification;

import com.workflowplatform.core.notification.dto.request.CreateWebhookSubscriptionRequest;
import com.workflowplatform.core.notification.dto.request.ListRequest;
import com.workflowplatform.core.notification.dto.response.WebhookDeliveryLogPageResponse;
import com.workflowplatform.core.notification.dto.response.WebhookSubscriptionPageResponse;
import com.workflowplatform.core.notification.dto.response.WebhookSubscriptionResponse;
import com.workflowplatform.core.notification.service.WebhookService;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/webhooks")
@RequiredArgsConstructor
public class WebhookController {

  private final WebhookService service;
  private final EnvironmentResolver environmentResolver;
  private final ActorContextPort actorContext;

  // ============================================================
  // SUBSCRIPTION
  // ============================================================

  @PostMapping
  public ResponseEntity<WebhookSubscriptionResponse> create(
      @RequestHeader("X-Environment") String environment,
      @Valid @RequestBody CreateWebhookSubscriptionRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    return ResponseEntity.ok(service.createSubscription(environmentId, request, actor));
  }

  @GetMapping
  public ResponseEntity<WebhookSubscriptionPageResponse> list(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize) {

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        service.listSubscriptions(environmentId, new ListRequest(page, pageSize)));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    service.deleteSubscription(environmentId, id);
    return ResponseEntity.noContent().build();
  }

  // ============================================================
  // DELIVERY LOGS
  // ============================================================

  @GetMapping("/{id}/delivery-logs")
  public ResponseEntity<WebhookDeliveryLogPageResponse> deliveryLogs(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize) {

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        service.listDeliveryLogs(environmentId, id, new ListRequest(page, pageSize)));
  }
}
