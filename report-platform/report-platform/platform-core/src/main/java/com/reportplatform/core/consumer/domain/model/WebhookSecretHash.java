package com.reportplatform.core.consumer.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;

/**
 * Hash của webhook secret (dùng để HMAC-ký payload gửi webhook).
 * Domain KHÔNG giữ raw secret — infrastructure sinh, hash và trả raw đúng 1 lần.
 */
public record WebhookSecretHash(String value) implements ValueObject {
    public WebhookSecretHash {
        Objects.requireNonNull(value, "WebhookSecretHash value must not be null");
        if (value.isBlank() || value.length() > 255) {
            throw new IllegalArgumentException("WebhookSecretHash length must be 1..255");
        }
    }
    public static WebhookSecretHash of(String v) { return new WebhookSecretHash(v); }
    @Override public String toString() { return "<hash>"; }
}
