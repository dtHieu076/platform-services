package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

public record PkceVerifier(String value) {
    public PkceVerifier { java.util.Objects.requireNonNull(value, "pkceVerifier"); if (value.length() < 32) throw new IllegalArgumentException("pkceVerifier too short"); }
    public static PkceVerifier of(String value) { return new PkceVerifier(value); }
}
