package com.reportplatform.core.platformconfig.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Convention: {@code namespace.sub_key} — chỉ chữ thường, số, dấu chấm, underscore.
 * VD: {@code incoming_data.ttl_seconds}, {@code job.auto_channel.threshold_bytes}.
 */
public record ConfigKey(String value) implements ValueObject {

    private static final Pattern PATTERN = Pattern.compile("^[a-z][a-z0-9_.]{2,127}$");

    public ConfigKey {
        Objects.requireNonNull(value, "ConfigKey value");
        if (!PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "ConfigKey invalid (must match [a-z][a-z0-9_.]{2,127}): " + value);
        }
    }

    public static ConfigKey of(String v) { return new ConfigKey(v); }
    @Override public String toString() { return value; }
}
