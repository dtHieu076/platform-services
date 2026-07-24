package com.reportplatform.core.shared.domain.vo;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * VO cho reportCode. Unique trong phạm vi 1 tenant.
 * Ràng buộc: 3–64 ký tự, chỉ chữ/số/dấu gạch dưới/gạch ngang.
 */
public record ReportCode(String value) implements ValueObject {

    private static final Pattern PATTERN = Pattern.compile("^[A-Za-z0-9_-]{3,64}$");

    public ReportCode {
        Objects.requireNonNull(value, "ReportCode value must not be null");
        if (!PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "ReportCode invalid (must match [A-Za-z0-9_-]{3,64}): " + value);
        }
    }

    public static ReportCode of(String value) {
        return new ReportCode(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
