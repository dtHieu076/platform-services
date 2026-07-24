package com.reportplatform.core.consumer.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;

/** URL webhook platform sẽ POST notification khi job completed. */
public record WebhookUrl(String value) implements ValueObject {
    public WebhookUrl {
        Objects.requireNonNull(value, "WebhookUrl value must not be null");
        String v = value.trim();
        if (v.isEmpty() || v.length() > 500) {
            throw new IllegalArgumentException("WebhookUrl length must be 1..500");
        }
        if (!v.startsWith("http://") && !v.startsWith("https://")) {
            throw new IllegalArgumentException("WebhookUrl must start with http:// or https://");
        }
    }
    public static WebhookUrl of(String v) { return new WebhookUrl(v); }
    @Override public String toString() { return value; }
}
