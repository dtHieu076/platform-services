package com.reportplatform.core.consumer.application.command;

import java.util.UUID;

public record RegisterConsumerCommand(
        UUID tenantId,
        String consumerCode,
        String name,
        String description,
        String webhookUrl        // nullable — nếu set → server sinh webhookSecret
) {}
