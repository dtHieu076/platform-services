package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

public record ClientId(String value) {
    public ClientId { java.util.Objects.requireNonNull(value, "clientId"); if (value.isBlank()) throw new IllegalArgumentException("clientId must not be blank"); }
    public static ClientId of(String value) { return new ClientId(value); }
}
