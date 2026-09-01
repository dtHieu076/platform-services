package com.workflowplatform.core.dashboard.domain.valueobject;

import java.util.Locale;
import java.util.Set;

public record ExportFormat(String value) {
    private static final Set<String> ALLOWED = Set.of("csv", "excel");

    public ExportFormat {
        if (value == null || value.isBlank()) {
            value = "csv";
        }
        value = value.trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED.contains(value)) {
            throw new IllegalArgumentException("EXPORT_FORMAT_UNSUPPORTED");
        }
    }
    public static ExportFormat of(String value) { return new ExportFormat(value); }
}
