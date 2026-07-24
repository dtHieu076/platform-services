package com.reportplatform.core.admin.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.regex.Pattern;

public record Username(String value) implements ValueObject {

    private static final Pattern PATTERN = Pattern.compile("^[a-z0-9._-]{3,32}$");

    public Username {
        Objects.requireNonNull(value, "Username value must not be null");
        if (!PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "Username invalid (must match [a-z0-9._-]{3,32}): " + value);
        }
    }

    public static Username of(String value) {
        return new Username(value);
    }

    @Override
    public String toString() { return value; }
}
