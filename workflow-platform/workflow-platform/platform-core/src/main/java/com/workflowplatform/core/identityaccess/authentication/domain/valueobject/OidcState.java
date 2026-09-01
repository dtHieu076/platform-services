package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

public record OidcState(String value) {
    public OidcState { java.util.Objects.requireNonNull(value, "state"); if (value.isBlank()) throw new IllegalArgumentException("state must not be blank"); }
    public static OidcState of(String value) { return new OidcState(value); }
}
