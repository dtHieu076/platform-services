package com.reportplatform.core.consumer.application.view;

public record WebhookSecretRotatedView(ConsumerView consumer, String rawWebhookSecret) {}
