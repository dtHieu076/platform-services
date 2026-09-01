package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

public record RawPassword(String value) {
    public RawPassword { java.util.Objects.requireNonNull(value, "password"); if (value.isBlank()) throw new IllegalArgumentException("password must not be blank"); }
    public static RawPassword of(String value) { return new RawPassword(value); }
}
