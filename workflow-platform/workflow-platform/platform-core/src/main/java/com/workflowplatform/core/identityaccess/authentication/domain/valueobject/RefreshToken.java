package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

public record RefreshToken(String value) {
    public RefreshToken { java.util.Objects.requireNonNull(value, "refreshToken"); if (value.isBlank()) throw new IllegalArgumentException("refreshToken must not be blank"); }
    public static RefreshToken of(String value) { return new RefreshToken(value); }
}
