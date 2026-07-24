package com.reportplatform.core.platformconfig.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;

public record ConfigValue(String raw, ConfigValueType type) implements ValueObject {

    public ConfigValue {
        Objects.requireNonNull(raw, "raw");
        Objects.requireNonNull(type, "type");
        if (raw.length() > 4000) {
            throw new IllegalArgumentException("ConfigValue raw length <= 4000");
        }
        // Sanity check theo type — best-effort, không throw parse exception phức tạp.
        switch (type) {
            case INTEGER -> Integer.parseInt(raw);
            case LONG    -> Long.parseLong(raw);
            case DECIMAL -> Double.parseDouble(raw);
            case BOOLEAN -> {
                if (!"true".equalsIgnoreCase(raw) && !"false".equalsIgnoreCase(raw)) {
                    throw new IllegalArgumentException("BOOLEAN value must be true/false, got: " + raw);
                }
            }
            case STRING, JSON -> { /* accept any */ }
        }
    }

    public static ConfigValue of(String raw, ConfigValueType type) { return new ConfigValue(raw, type); }
}
