package com.reportplatform.core.consumer.application.port.out;

import com.reportplatform.core.consumer.domain.model.WebhookSecretHash;

/**
 * Sinh raw webhook secret + hash để lưu.
 * Impl dùng SecureRandom (32 bytes base64url) + SHA-256.
 */
public interface WebhookSecretGenerator {
    GeneratedSecret generate();
    record GeneratedSecret(String rawSecret, WebhookSecretHash hash) {}
}
