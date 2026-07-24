package com.reportplatform.core.tenant.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * VO cho tên S3 bucket riêng của tenant.
 * Ràng buộc AWS S3 bucket naming: 3–63 ký tự, chữ thường/số/dấu chấm/gạch ngang.
 */
public record S3Bucket(String value) implements ValueObject {

    private static final Pattern PATTERN = Pattern.compile("^[a-z0-9][a-z0-9.-]{1,61}[a-z0-9]$");

    public S3Bucket {
        Objects.requireNonNull(value, "S3Bucket value must not be null");
        if (!PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "S3Bucket invalid per AWS naming rules: " + value);
        }
    }

    public static S3Bucket of(String value) {
        return new S3Bucket(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
