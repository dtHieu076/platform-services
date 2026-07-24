package com.reportplatform.core.consumer.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ConsumerRegisteredResponse(
        ConsumerResponse consumer,
        String rawApiKey,
        String rawWebhookSecret     // null nếu không có webhookUrl
) {}
