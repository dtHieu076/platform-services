package com.workflowplatform.core.identityaccess.user.domain.valueobject;

import java.util.Objects;

public record DisplayName(String value) {
    public DisplayName {
        Objects.requireNonNull(value, "displayName");
        value = value.trim();
        if (value.length() < 2 || value.length() > 120) throw new IllegalArgumentException("displayName must be 2-120 characters");
    }
    public static DisplayName of(String value) { return new DisplayName(value); }
}
