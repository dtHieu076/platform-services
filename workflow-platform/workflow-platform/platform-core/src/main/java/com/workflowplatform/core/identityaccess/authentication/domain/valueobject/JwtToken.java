package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

public record JwtToken(String value) {
    public JwtToken { java.util.Objects.requireNonNull(value, "jwtToken"); if (value.isBlank()) throw new IllegalArgumentException("jwtToken must not be blank"); }
    public static JwtToken of(String value) { return new JwtToken(value); }
}
