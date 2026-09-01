package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

public record ClientSecret(String value) {
    public ClientSecret { java.util.Objects.requireNonNull(value, "clientSecret"); if (value.isBlank()) throw new IllegalArgumentException("clientSecret must not be blank"); }
    public static ClientSecret of(String value) { return new ClientSecret(value); }
}
