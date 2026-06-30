package com.workflow_platform.core.webhook.dto;

import lombok.Value;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

@Value
public class CreateWebhookRequest {
    @NotBlank(message = "Webhook name is required")
    String name;
    @NotBlank(message = "Target URL is required")
    String targetUrl;
    String secret;
    List<String> subscribedEvents;
    List<String> scopeProcessIds;
}
