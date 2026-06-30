package com.workflow_platform.core.webhook;

import com.workflow_platform.core.webhook.dto.CreateWebhookRequest;
import com.workflow_platform.core.webhook.dto.WebhookResponse;
import com.workflow_platform.core.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/webhooks")
@RequiredArgsConstructor
@Validated
@Tag(name = "Webhooks", description = "Endpoints for subscribing external system callbacks to platform engine events")
public class WebhookController {

    private final WebhookService webhookService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register Webhook Subscription", description = "Registers a callback target url for instances completion, cancellation or incident events.")
    public ApiResponse<WebhookResponse> createWebhook(@RequestBody @Valid CreateWebhookRequest request) {
        return ApiResponse.success(webhookService.createWebhook(request));
    }

    @GetMapping
    @Operation(summary = "List Webhook Subscriptions", description = "Retrieves all configured webhooks subscriptions.")
    public ApiResponse<List<WebhookResponse>> listWebhooks() {
        return ApiResponse.success(webhookService.listWebhooks());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Unsubscribe Webhook", description = "Deletes a webhook subscription and ceases callback notifications.")
    public ApiResponse<Void> deleteWebhook(@PathVariable UUID id) {
        webhookService.deleteWebhook(id);
        return ApiResponse.success(null);
    }
}