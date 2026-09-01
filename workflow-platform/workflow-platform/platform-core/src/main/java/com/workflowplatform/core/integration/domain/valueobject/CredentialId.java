package com.workflowplatform.core.integration.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record CredentialId(UUID value) {
    public CredentialId {
        Objects.requireNonNull(value, "credentialId");
    }

    public static CredentialId of(UUID value) {
        return new CredentialId(value);
    }
}
