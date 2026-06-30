package com.workflow_platform.core.webhook.dto;

import lombok.Value;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Value
public class WebhookResponse {
    UUID id;
    String name;
    String targetUrl;
    List<String> subscribedEvents;
    boolean isEnabled;
    ZonedDateTime createdAt;
}
