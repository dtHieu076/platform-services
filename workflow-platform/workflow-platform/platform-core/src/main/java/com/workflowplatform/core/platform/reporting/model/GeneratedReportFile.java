package com.workflowplatform.core.platform.reporting.model;

import java.util.Arrays;
import java.util.Objects;

/** Immutable generated report artifact. */
public record GeneratedReportFile(String fileName, String contentType, byte[] content) {
    public GeneratedReportFile {
        fileName = requireFileName(fileName);
        contentType = requireText(contentType, "contentType");
        content = Arrays.copyOf(Objects.requireNonNull(content, "content"), content.length);
    }

    @Override
    public byte[] content() {
        return Arrays.copyOf(content, content.length);
    }

    private static String requireFileName(String value) {
        String normalized = requireText(value, "fileName");
        if (normalized.contains("/") || normalized.contains("\\") || normalized.contains("\r") || normalized.contains("\n")) {
            throw new IllegalArgumentException("REPORT_FILE_NAME_INVALID");
        }
        return normalized;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }
}
