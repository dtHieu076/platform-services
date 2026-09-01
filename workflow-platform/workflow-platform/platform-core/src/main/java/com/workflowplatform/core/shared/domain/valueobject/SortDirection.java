package com.workflowplatform.core.shared.domain.valueobject;

import java.util.Locale;

public enum SortDirection {
    ASC,
    DESC;

    public static SortDirection from(String value) {
        if (value == null || value.isBlank()) {
            return DESC;
        }
        return SortDirection.valueOf(value.trim().toUpperCase(Locale.ROOT));
    }
}
