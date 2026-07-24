package com.reportplatform.core.provider.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Unique trong phạm vi 1 tenant.
 */
public record ProviderCode(String value) implements ValueObject {

    private static final Pattern PATTERN = Pattern.compile("^[a-z][a-z0-9_-]{2,63}$");

    public ProviderCode {
        Objects.requireNonNull(value, "ProviderCode value must not be null");
        if (!PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "ProviderCode invalid (must match [a-z][a-z0-9_-]{2,63}): " + value);
        }
    }
    public static ProviderCode of(String v) { return new ProviderCode(v); }
    @Override public String toString() { return value; }
}
