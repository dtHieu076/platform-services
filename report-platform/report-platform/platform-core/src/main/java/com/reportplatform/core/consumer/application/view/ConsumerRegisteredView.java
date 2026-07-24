package com.reportplatform.core.consumer.application.view;

/**
 * Trả về DUY NHẤT 1 LẦN khi register / rotate.
 * rawApiKey và rawWebhookSecret không lộ lại nữa.
 */
public record ConsumerRegisteredView(
        ConsumerView consumer,
        String rawApiKey,
        String rawWebhookSecret     // nullable — chỉ có nếu webhookUrl được set
) {}
