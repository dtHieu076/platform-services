package com.reportplatform.core.template.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * SHA-256 checksum của nội dung JRXML — 64 hex chars.
 * Dùng để dedup và verify integrity khi download từ storage.
 */
public record JrxmlChecksum(String value) implements ValueObject {
    private static final Pattern PATTERN = Pattern.compile("^[0-9a-f]{64}$");
    public JrxmlChecksum {
        Objects.requireNonNull(value, "JrxmlChecksum value must not be null");
        if (!PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException("JrxmlChecksum must be 64 hex chars");
        }
    }
    public static JrxmlChecksum of(String v) { return new JrxmlChecksum(v); }
    @Override public String toString() { return value; }
}
