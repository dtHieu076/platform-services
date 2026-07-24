package com.workflowplatform.core.webhook.dto;

import lombok.*;
import java.util.List;
import java.util.UUID;

/**
 * Request payload for creating a new webhook subscription.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateWebhookRequest {
    private String targetUrl;
    private List<String> eventTypes;
    private String description;
    private UUID scopeProcessDefinitionId;
}