package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

public record AuthenticationAccountId(java.util.UUID value) {
    public AuthenticationAccountId { java.util.Objects.requireNonNull(value, "accountId"); }
    public static AuthenticationAccountId of(java.util.UUID value) { return new AuthenticationAccountId(value); }
}
