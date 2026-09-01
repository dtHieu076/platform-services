package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

public record HashedPassword(String value) {
    public HashedPassword { java.util.Objects.requireNonNull(value, "passwordHash"); if (value.isBlank()) throw new IllegalArgumentException("passwordHash must not be blank"); }
    public static HashedPassword of(String value) { return new HashedPassword(value); }
}
