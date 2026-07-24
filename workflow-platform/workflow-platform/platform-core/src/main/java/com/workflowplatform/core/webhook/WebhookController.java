package com.workflowplatform.core.webhook;

import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.webhook.dto.CreateWebhookRequest;
import com.workflowplatform.core.webhook.dto.WebhookResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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

import java.util.UUID;

/**
 * REST controller for Webhook subscription management (UC-68).
 * Actual delivery is performed by the background WebhookDispatcher, not by this
 * controller.
 */
@RestController
@RequestMapping("/api/v1/webhooks")
@RequiredArgsConstructor
@Tag(name = "Webhook", description = "APIs for external systems to subscribe to platform domain events")
public class WebhookController {

    private final WebhookService webhookService;

    @Operation(summary = "Create a webhook subscription", description = "UC-68: register a URL to receive push notifications for selected event types")
    @PostMapping
    public ResponseEntity<ApiResponse<WebhookResponse>> create(
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody CreateWebhookRequest request) {
        WebhookResponse response = webhookService.create(environment, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @Operation(summary = "List webhook subscriptions", description = "UC-68: list registered webhook subscriptions")
    @GetMapping
    public ResponseEntity<PageResponse<WebhookResponse>> list(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize) {
        PageResponse<WebhookResponse> response = webhookService.list(environment, page, pageSize);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Delete a webhook subscription", description = "UC-68: unsubscribe a webhook")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id) {
        webhookService.delete(environment, id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}