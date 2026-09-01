package com.workflowplatform.core.processinstance.domain.valueobject;

import java.util.Objects;

public record ProcessKey(String value) {
    public ProcessKey {
        Objects.requireNonNull(value, "processKey");
        if (value != null) {
            value = value.trim();
            if (value.length() < 1 || value.length() > 255) throw new IllegalArgumentException("invalid processKey");
        }
    }
    public static ProcessKey of(String value) { return new ProcessKey(value); }
}
