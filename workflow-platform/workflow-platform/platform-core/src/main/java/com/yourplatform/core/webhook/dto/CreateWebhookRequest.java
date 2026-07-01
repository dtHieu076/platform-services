package com.yourplatform.core.webhook.dto;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateWebhookRequest {
    private String targetUrl;
    private List<String> eventTypes;
    private String description;
}
