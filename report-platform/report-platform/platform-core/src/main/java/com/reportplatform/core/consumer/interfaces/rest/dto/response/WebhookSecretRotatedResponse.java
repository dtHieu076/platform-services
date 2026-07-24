package com.reportplatform.core.consumer.interfaces.rest.dto.response;

public record WebhookSecretRotatedResponse(ConsumerResponse consumer, String rawWebhookSecret) {}
