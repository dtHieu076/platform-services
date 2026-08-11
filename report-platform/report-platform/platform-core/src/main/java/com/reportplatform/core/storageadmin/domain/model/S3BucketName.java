package com.reportplatform.core.storageadmin.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;
import com.reportplatform.core.storageadmin.domain.exception.InvalidS3BucketNameException;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Value Object for S3 bucket names.
 *
 * Rules follow the practical constraint already used by the current tenant S3Bucket model:
 * - 3 to 63 characters
 * - lowercase letters, digits, dots, and hyphens
 * - starts and ends with lowercase letter or digit
 */
public record S3BucketName(String value) implements ValueObject {

    private static final Pattern PATTERN =
            Pattern.compile("^[a-z0-9][a-z0-9.-]{1,61}[a-z0-9]$");

    public S3BucketName {
        Objects.requireNonNull(value, "S3 bucket name must not be null");

        if (!PATTERN.matcher(value).matches()) {
            throw new InvalidS3BucketNameException(value);
        }
    }

    public static S3BucketName of(String value) {
        return new S3BucketName(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
