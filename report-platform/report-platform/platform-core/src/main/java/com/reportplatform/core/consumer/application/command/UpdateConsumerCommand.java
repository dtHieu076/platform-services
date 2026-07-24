package com.reportplatform.core.consumer.application.command;

import java.util.UUID;

public record UpdateConsumerCommand(
        UUID consumerId,
        String name,
        String description,
        String webhookUrl        // null = clear webhook (kèm secret bị xoá)
) {}
