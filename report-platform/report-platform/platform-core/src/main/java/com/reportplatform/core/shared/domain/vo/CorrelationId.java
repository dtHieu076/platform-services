package com.reportplatform.core.shared.domain.vo;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;

/**
 * VO cho correlationId — do Provider/Consumer cung cấp khi push data,
 * dùng để liên kết incoming_data ↔ report_job.
 */
public record CorrelationId(String value) implements ValueObject {

    public CorrelationId {
        Objects.requireNonNull(value, "CorrelationId value must not be null");
        String trimmed = value.trim();
        if (trimmed.isEmpty() || trimmed.length() > 128) {
            throw new IllegalArgumentException(
                    "CorrelationId must be 1..128 chars, got: " + value.length());
        }
    }

    public static CorrelationId of(String value) {
        return new CorrelationId(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
