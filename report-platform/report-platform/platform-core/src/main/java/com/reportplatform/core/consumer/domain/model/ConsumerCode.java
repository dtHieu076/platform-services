package com.reportplatform.core.consumer.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.regex.Pattern;

/** Unique trong phạm vi 1 tenant. */
public record ConsumerCode(String value) implements ValueObject {
    private static final Pattern PATTERN = Pattern.compile("^[a-z][a-z0-9_-]{2,63}$");
    public ConsumerCode {
        Objects.requireNonNull(value, "ConsumerCode value must not be null");
        if (!PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "ConsumerCode invalid (must match [a-z][a-z0-9_-]{2,63}): " + value);
        }
    }
    public static ConsumerCode of(String v) { return new ConsumerCode(v); }
    @Override public String toString() { return value; }
}
