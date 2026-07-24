package com.workflowplatform.core.webhook.dto;

import lombok.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebhookResponse {
    private UUID id;
    private String targetUrl;
    private List<String> eventTypes;
    private Boolean active;
    private Instant createdAt;
}
