package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

public record IdToken(String value) {
    public IdToken { java.util.Objects.requireNonNull(value, "idToken"); if (value.isBlank()) throw new IllegalArgumentException("idToken must not be blank"); }
    public static IdToken of(String value) { return new IdToken(value); }
}
