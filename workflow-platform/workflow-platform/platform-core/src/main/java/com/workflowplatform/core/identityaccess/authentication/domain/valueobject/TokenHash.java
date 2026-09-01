package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

public record TokenHash(String value) {
    public TokenHash { java.util.Objects.requireNonNull(value, "tokenHash"); if (value.isBlank()) throw new IllegalArgumentException("tokenHash must not be blank"); }
    public static TokenHash of(String value) { return new TokenHash(value); }
}
