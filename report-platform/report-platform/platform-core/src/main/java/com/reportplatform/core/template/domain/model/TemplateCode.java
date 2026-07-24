package com.reportplatform.core.template.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.regex.Pattern;

/** Unique trong phạm vi 1 tenant. */
public record TemplateCode(String value) implements ValueObject {
    private static final Pattern PATTERN = Pattern.compile("^[a-z][a-z0-9_-]{2,63}$");
    public TemplateCode {
        Objects.requireNonNull(value, "TemplateCode value must not be null");
        if (!PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "TemplateCode invalid (must match [a-z][a-z0-9_-]{2,63}): " + value);
        }
    }
    public static TemplateCode of(String v) { return new TemplateCode(v); }
    @Override public String toString() { return value; }
}
