package com.workflowplatform.core.notification.dto.response;

import java.time.Instant;
import java.util.UUID;

public record NotificationChannelResponse(UUID id, String name, String type, Instant createdAt) {}
