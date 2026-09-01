package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

public record TokenJti(String value) {
    public TokenJti { java.util.Objects.requireNonNull(value, "jti"); if (value.isBlank()) throw new IllegalArgumentException("jti must not be blank"); }
    public static TokenJti of(String value) { return new TokenJti(value); }
}
