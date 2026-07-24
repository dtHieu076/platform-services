package com.reportplatform.core.provider.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;

/**
 * URL callback provider expose để platform PULL data (HTTP GET).
 * Phải là https trong prod (không enforce ở đây; chấp nhận http cho local).
 */
public record CallbackUrl(String value) implements ValueObject {
    public CallbackUrl {
        Objects.requireNonNull(value, "CallbackUrl value must not be null");
        String v = value.trim();
        if (v.isEmpty() || v.length() > 500) {
            throw new IllegalArgumentException("CallbackUrl length must be 1..500");
        }
        if (!v.startsWith("http://") && !v.startsWith("https://")) {
            throw new IllegalArgumentException("CallbackUrl must start with http:// or https://");
        }
    }
    public static CallbackUrl of(String v) { return new CallbackUrl(v); }
    @Override public String toString() { return value; }
}
