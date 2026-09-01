package com.workflowplatform.core.dashboard.domain.valueobject;

import java.util.Locale;
import java.util.Set;

public record ExportScope(String value) {
    private static final Set<String> ALLOWED = Set.of("instances", "incidents", "jobs");

    public ExportScope {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("EXPORT_SCOPE_REQUIRED");
        }
        value = value.trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED.contains(value)) {
            throw new IllegalArgumentException("EXPORT_SCOPE_UNSUPPORTED");
        }
    }
    public static ExportScope of(String value) { return new ExportScope(value); }
}
