package com.workflowplatform.core.systemconfig.domain.valueobject;

import java.util.Objects;
import java.util.regex.Pattern;

public record EnvironmentName(String value) {
    private static final Pattern PATTERN = Pattern.compile("^[a-z][a-z0-9-]{1,99}$");
    public EnvironmentName {
        Objects.requireNonNull(value, "environmentName");
        value = value.trim().toLowerCase();
        if (!PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid environment name");
        }
    }
}
