package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

public record PkceChallenge(String value) {
    public PkceChallenge { java.util.Objects.requireNonNull(value, "pkceChallenge"); if (value.isBlank()) throw new IllegalArgumentException("pkceChallenge must not be blank"); }
    public static PkceChallenge of(String value) { return new PkceChallenge(value); }
}
