package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

public record RedirectUri(String value) {
    public RedirectUri { java.util.Objects.requireNonNull(value, "redirectUri"); if (value.isBlank()) throw new IllegalArgumentException("redirectUri must not be blank"); }
    public static RedirectUri of(String value) { return new RedirectUri(value); }
}
