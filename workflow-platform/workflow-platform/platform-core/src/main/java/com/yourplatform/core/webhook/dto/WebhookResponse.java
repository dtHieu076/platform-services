package com.yourplatform.core.webhook.dto;

import lombok.*;
import java.time.OffsetDateTime;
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
    private OffsetDateTime createdAt;
}
